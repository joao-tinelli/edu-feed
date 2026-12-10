# AGENTS.md — Plataforma EduFeed

Leia este arquivo inteiro antes de qualquer tarefa. Ele vale para tudo dentro de `plataforma/`. Regras do repositório inteiro estão em `../AGENTS.md` (resumo: **não altere nada fora de `plataforma/`**).

## 1. O que é o projeto

A EduFeed é uma plataforma web de um TCC de Ciência da Computação (UTFPR). O professor envia fotos de folhas de respostas (gabaritos) preenchidas; um modelo de visão e linguagem (VLM, via Gemini API) lê o RA do aluno e a marcação de cada questão; o sistema calcula a nota, gera feedback pedagógico, o professor revisa tudo e publica; o aluno consulta resultado e feedback. A leitura já foi avaliada cientificamente por scripts Python na raiz do repositório (o "experimento"); a plataforma reaproveita **os mesmos prompts, o mesmo layout de folha e as mesmas regras**.

Fonte de verdade, nesta ordem:
1. `specs/` (especificação da plataforma; comece por `specs/00-visao-geral.md` e `specs/90-plano.md`);
2. `specs/fixtures/` (prompts, esquemas JSON, folha em branco, imagens de teste e valores esperados);
3. este arquivo (stack, convenções e regras).

Se a spec e o código divergirem, a spec vence. Se a spec estiver ambígua ou contraditória, **pare e pergunte** em vez de inventar; registre a dúvida no fim da spec, na seção "Dúvidas abertas".

## 2. Stack

| Camada | Tecnologia |
| --- | --- |
| Back-end | Java 21, Spring Boot 3 (versão estável mais recente da linha 3.x, fixada no `pom.xml`), Maven Wrapper (`./mvnw`) |
| Persistência | PostgreSQL 16, Spring Data JPA, Flyway (migrações em `backend/src/main/resources/db/migration`) |
| Segurança | Spring Security, JWT (Bearer), BCrypt |
| Validação de JSON | biblioteca JSON Schema para Java (por exemplo `com.networknt:json-schema-validator`) com os esquemas de `specs/fixtures/` |
| Documentação da API | springdoc-openapi (`/swagger-ui.html`) |
| Testes do back-end | JUnit 5, Mockito, Spring Boot Test, Testcontainers (PostgreSQL); cobertura com JaCoCo (meta ≥ 70%) |
| Front-end | React + TypeScript + Vite, MUI (Material UI), React Router, TanStack Query, react-hook-form + zod |
| Testes do front-end | Vitest + Testing Library; Playwright para os fluxos ponta a ponta (opcional, ver `specs/90-plano.md`) |
| Infra | Docker Compose: `db` (PostgreSQL), `backend`, `frontend` (build estático servido por nginx), volume `imagens` |

Não acrescente frameworks ou serviços fora desta lista (filas externas, Redis, Kafka, ORMs alternativos, bibliotecas de estado globais) sem pedir. A fila de processamento é implementada no próprio PostgreSQL (ver `specs/01-arquitetura.md`).

## 3. Estrutura

```
plataforma/
  AGENTS.md  CLAUDE.md  docker-compose.yml  .env.example  README.md
  .claude/skills/              skills do agente (como trabalhar)
  specs/                       especificação (o quê construir)
    fixtures/                  arquivos de referência (não editar)
  backend/
    pom.xml  mvnw
    src/main/java/br/edu/utfpr/edufeed/
      auth/  classroom/  assessment/  sheet/  reading/  feedback/  review/  dashboard/  experiment/  vlm/  storage/  common/
    src/main/resources/
      application.yml  db/migration/  prompts/  schemas/
    src/test/java/...  src/test/resources/fixtures/
  frontend/
    package.json  vite.config.ts
    src/{api,components,features,pages,routes,theme,utils}/
```

Pacotes do back-end são organizados **por funcionalidade** (cada pasta com `domain`, `repository`, `service`, `web` quando necessário), não por camada global.

## 4. Comandos

```bash
# tudo junto (a partir de plataforma/)
cp .env.example .env            # preencher GEMINI_API_KEY, JWT_SECRET, ADMIN_EMAIL, ADMIN_PASSWORD
docker compose up --build

# back-end
cd backend && ./mvnw verify                 # compila, testes unitários e de integração, JaCoCo
cd backend && ./mvnw spring-boot:run        # requer PostgreSQL (docker compose up db)

# front-end
cd frontend && npm ci && npm run dev        # http://localhost:5173
cd frontend && npm run lint && npm run test && npm run build
```

Antes de declarar uma tarefa concluída, rode `./mvnw verify` e/ou `npm run lint && npm run test && npm run build`, conforme o que mudou, e corrija tudo o que falhar.

## 5. Convenções

- **Idioma:** código (classes, métodos, variáveis, tabelas, endpoints) em **inglês**; textos para o usuário (telas, mensagens de erro, e-mails) em **português do Brasil**; specs, commits e comentários explicativos em português.
- **Glossário** (use sempre estes nomes):

| Domínio (pt-BR) | Código |
| --- | --- |
| Professor / Aluno / Administrador | `TEACHER` / `STUDENT` / `ADMIN` (enum `Role`) |
| Convite | `Invite` |
| Turma | `Classroom` |
| Aluno da turma (com RA) | `Student` |
| Avaliação | `Assessment` |
| Questão / Alternativa | `Question` / `Option` |
| Gabarito oficial (alternativa correta) | `Question.correctOption` |
| Justificativa | `Option.justification` |
| Lote de envio | `UploadBatch` |
| Folha de respostas enviada (foto) | `AnswerSheet` |
| Leitura do VLM | `Reading` / `ReadingAnswer` |
| Marcação (A–E, em branco, múltipla, ilegível) | `Mark` (enum: `A,B,C,D,E,BLANK,MULTIPLE,ILLEGIBLE`) |
| Resposta final (após revisão) | `SheetAnswer` |
| Sinal da fila de revisão | `ReviewFlag` |
| Feedback (parágrafo por questão) | `QuestionFeedback` |
| Chamada ao VLM | `VlmCall` |
| Execução experimental | `ExperimentRun` |

- **Mapeamento das classes do experimento:** `BRANCO` ↔ `BLANK`, `MULTIPLA` ↔ `MULTIPLE`, `ILEGIVEL` ↔ `ILLEGIBLE`. Os prompts e o JSON trocado com o modelo usam os nomes em português (como no experimento); a conversão acontece só na fronteira (`vlm/`).
- **API REST:** prefixo `/api`, JSON, erros no formato `application/problem+json` (RFC 7807) com mensagem em português; paginação `?page=&size=`; datas em ISO 8601 (UTC).
- **Banco:** nomes em `snake_case`; toda mudança de esquema é uma nova migração Flyway (`V<n>__descricao.sql`); **nunca edite uma migração já aplicada**.
- **Commits:** pequenos e frequentes, no formato `tipo(escopo): descrição` (`feat`, `fix`, `test`, `refactor`, `docs`, `chore`), citando a spec e os requisitos (ex.: `feat(sheet): fila de processamento [spec 13, RF04]`).

## 6. Regras de negócio que nunca podem ser quebradas

1. **Nada é publicado ao aluno sem revisão do professor** (RF15). A publicação é bloqueada na camada de serviço, não só na tela.
2. **O aluno só vê os próprios dados** (RNF05); toda consulta de aluno filtra pelo `Student` vinculado ao usuário autenticado. Professor só vê turmas que são dele.
3. **O vínculo aluno↔RA só acontece por convite** gerado pelo professor (RF01). Não existe endpoint em que o aluno digite o próprio RA.
4. **O bloco determinístico do feedback rotula como "Correta" somente a alternativa do gabarito oficial** (RF12); há teste para isso.
5. **Toda chamada ao VLM é registrada** em `vlm_call`, com os campos do RF05, inclusive as que falham.
6. **Os prompts e esquemas são os do experimento.** A renderização do prompt de leitura deve produzir, byte a byte, `specs/fixtures/prompt_leitura_v2_layout_1.2.rendered.txt` (teste de "golden file"). Não "melhore" o texto dos prompts.
7. **Chaves e segredos só por variável de ambiente.** Nada de segredo em código, `application.yml` versionado, logs ou mensagens de erro.
8. **Testes nunca chamam a API real do Gemini.** Use o provedor simulado ou um servidor HTTP falso (por exemplo `MockWebServer`).

## 7. Como trabalhar

1. Pegue a próxima spec pendente em `specs/90-plano.md` (siga a ordem; não pule marcos).
2. Use a skill `implementar-spec` (`.claude/skills/implementar-spec/SKILL.md`). Para código, siga também `backend-spring`, `frontend-react` e, se envolver o modelo, `integracao-vlm`.
3. Ao terminar, use a skill `revisar-entrega` e marque a spec como concluída em `specs/90-plano.md`.

**Definição de pronto:** critérios de aceitação da spec cobertos por testes automatizados; `./mvnw verify` e os comandos do front-end passando; migrações novas aplicando do zero; nenhuma regra da seção 6 violada; spec atualizada (status e dúvidas abertas).
