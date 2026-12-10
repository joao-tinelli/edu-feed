# Spec 01 — Arquitetura

## Componentes

```
[ Navegador (React) ] --HTTPS/JSON--> [ Back-end Spring Boot ] --JDBC--> [ PostgreSQL ]
                                         |   \--arquivos--> [ volume de imagens ]
                                         \--HTTPS--> [ Gemini API ]
```

- **Front-end:** SPA React servida por nginx no Docker; em desenvolvimento, Vite com proxy de `/api` para o back-end.
- **Back-end:** API REST stateless (JWT), workers de processamento no mesmo processo (agendados), acesso ao VLM pelo pacote `vlm`.
- **Banco:** PostgreSQL 16, esquema versionado com Flyway.
- **Imagens:** armazenadas em disco num volume Docker, atrás da interface `ImageStorage` (`save`, `load`, `delete`), com chave = SHA-256 do arquivo. Nada de imagem dentro do banco.

## Fila de processamento (RF04, RNF02, RNF03)

Implementada no PostgreSQL, sem serviço externo:

- Cada `AnswerSheet` tem `status` e `next_attempt_at`.
- Um agendador (`@Scheduled`, a cada 5 s) busca até N folhas com `status IN ('QUEUED','UNAVAILABLE') AND next_attempt_at <= now()` usando `SELECT ... FOR UPDATE SKIP LOCKED`, marca `PROCESSING` e processa em um pool de threads limitado (padrão 2 trabalhadores por modelo).
- Ao terminar: `AWAITING_REVIEW` (leitura feita, com ou sem sinais), `UNAVAILABLE` (503/rede; `next_attempt_at` = agora + espera crescente 30 s, 90 s, 240 s e depois 10 min), `FAILED` (erro de configuração ou 3 falhas não transitórias; reprocessamento manual).
- Na subida da aplicação, folhas presas em `PROCESSING` há mais de 10 minutos voltam para `QUEUED`.
- O limitador de cota (RPM, TPM, RPD com margem de 10%) é consultado antes de cada chamada; sem cota, a folha volta para a fila com `next_attempt_at` ajustado (cota diária: meia-noite do Pacífico).

### Estados de uma folha

```
QUEUED -> PROCESSING -> AWAITING_REVIEW -> REVIEWED -> PUBLISHED
              |   \-> UNAVAILABLE -> (volta à fila)
              \-> FAILED -> (reprocessar manualmente) -> QUEUED
```

`REVIEWED` volta para `AWAITING_REVIEW` se o professor editar de novo antes de publicar; `PUBLISHED` só volta para revisão por ação explícita "despublicar" (spec 16).

## Processamento de uma folha

1. Chamada de leitura ao VLM (prompt `leitura_v2` + imagem) → `VlmCall` + `Reading` + `ReadingAnswer` (10 itens).
2. Associação do aluno pelo RA lido na turma da avaliação (`Student.ra`).
3. Cópia das marcações para `SheetAnswer` (fonte `VLM`) e cálculo da nota (RF11).
4. Geração dos sinais de revisão (`ReviewFlag`, RF13).
5. Geração do feedback (RF12): bloco determinístico (calculado na hora de exibir, a partir das justificativas) + chamada ao LLM para os 10 parágrafos (`feedback_v1`), gravados em `QuestionFeedback`. Se a geração do feedback ficar indisponível, a folha vai para revisão mesmo assim, com o sinal `FEEDBACK_PENDING`, e o feedback é gerado em segundo plano.
6. Status `AWAITING_REVIEW`.

Quando o professor altera uma marcação na revisão, a nota é recalculada na hora e o parágrafo daquela questão é marcado como desatualizado; o professor pode regenerar o feedback da folha (nova chamada) ou editar o texto manualmente.

## Configuração (variáveis de ambiente → `application.yml`)

| Variável | Padrão | Uso |
| --- | --- | --- |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Compose | PostgreSQL |
| `JWT_SECRET` | (obrigatória) | assinatura do JWT (≥ 32 bytes) |
| `JWT_EXPIRATION` | `PT8H` | validade do token |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | (obrigatórias) | administrador inicial |
| `GEMINI_API_KEY` | vazio | se vazio, só o provedor simulado funciona |
| `VLM_PROVIDER` | `gemini` | `gemini` ou `simulated` |
| `VLM_READER_MODEL` | `gemma-4-31b-it` | leitura das folhas |
| `VLM_FEEDBACK_MODEL` | `gemma-4-31b-it` | parágrafos de feedback |
| `VLM_DRAFT_MODEL` | `gemma-4-31b-it` | rascunho de justificativas (RF08) |
| `IMAGE_DIR` | `/data/imagens` | volume de imagens |
| `UPLOAD_MAX_MB` | `15` | tamanho máximo por foto |
| `REVIEW_CONFIDENCE_THRESHOLD` | `0.70` | limiar de confiança (RF13) |

As cotas por modelo (RPM, TPM, RPD) e os parâmetros (`thinking_level`, `media_resolution`) ficam em `application.yml`, com os valores de `fixtures/layout_1.2.json`.

## Segurança (RNF05)

HTTPS no ambiente de produção (fora do escopo do Compose local); JWT Bearer; BCrypt; papéis + posse; CORS só para a origem do front; limite de tamanho de upload; validação de tipo por assinatura de arquivo (JPEG/PNG), não só pela extensão.

## Observabilidade

Logs estruturados (nível INFO) com o ID da folha e da chamada ao VLM; endpoint `/actuator/health`. Nada de dado sensível em log.
