# Spec 90 — Plano de implementação

Implemente **na ordem dos marcos**. Ao concluir uma spec, mude o status para `concluída (dd/mm/aaaa)` e registre notas na própria spec. Não comece um marco antes de o anterior estar concluído, a menos que o autor peça.

## M0 — Esqueleto do projeto

Sem spec própria; critérios aqui:

- `backend/`: Spring Boot 3 (Java 21, Maven Wrapper) com Web, Security, Data JPA, Validation, Actuator, Flyway, PostgreSQL, springdoc; `GET /actuator/health` público; `ProblemDetail` global; JaCoCo configurado (meta 70%, inicialmente sem falhar até haver código); Testcontainers funcionando com um teste de contexto.
- `frontend/`: Vite + React + TypeScript (estrito) + MUI + React Router + TanStack Query + react-hook-form + zod; ESLint; Vitest; página inicial com o tema; proxy `/api` para `localhost:8080`.
- `docker-compose.yml` com `db`, `backend`, `frontend` e volume `imagens`; `.env.example` com todas as variáveis de `01-arquitetura.md`; `README.md` da plataforma com os comandos.
- Cópia de `specs/fixtures/` necessária para `backend/src/test/resources/fixtures/` e dos templates/esquemas para `backend/src/main/resources/` + **teste que verifica que as cópias são idênticas às de `specs/fixtures/`**.
- CI: `.github/workflows/plataforma.yml` na raiz do repositório (única exceção permitida fora de `plataforma/`, ver `../AGENTS.md`) rodando `./mvnw verify` e `npm ci && npm run lint && npm run test && npm run build` quando algo em `plataforma/` mudar.
- **Pronto quando:** `docker compose up --build` sobe os três serviços; health responde; CI verde.

## Marcos e status

| Marco | Spec | Requisitos | Prioridade | Status |
| --- | --- | --- | --- | --- |
| M0 | Esqueleto (acima) | RNF07, RNF08 | M | concluída (10/12/2026) |
| M1 | 10 — Autenticação e convites | RF01, RF02, RNF05 | M | concluída (10/12/2026) |
| M1 | 11 — Turmas e alunos | RF06 | M | concluída (10/12/2026) |
| M2 | 12 — Avaliações, questões e justificativas | RF07, RF08, RNF09 | M | concluída (16/12/2026) |
| M3 | 13 — Envio, fila e cliente VLM | RF03, RF04, RF05, RF09, RNF02, RNF03, RNF10 | M | concluída (17/12/2026) |
| M3 | 14 — Leitura, nota e sinais | RF10, RF11, RF13, RNF01 | M | concluída (17/12/2026) |
| M4 | 15 — Feedback | RF12 | M | concluída (17/12/2026) |
| M4 | 16 — Revisão e publicação | RF14, RF15, RNF06 | M | concluída (17/12/2026) |
| M5 | 17 — Painel do professor | RF16, RF17 | M | pendente |
| M5 | 18 — Resultados do aluno | RF26 | M | pendente |
| M6 | 19 — Experimento na plataforma | RF21–RF24 | M | pendente |
| M7 | 20 — Comparação e exportação | RF25 | S | pendente |
| M7 | 21 — Históricos (RF18, RF27) | RF18, RF27 | S | pendente |
| M8 | 21 — Relatórios CSV/PDF (RF19) | RF19 | C | pendente |
| M8 | 22 — Tom do feedback | RF20 | C | pendente |
| M8 | 23 — Foto para o aluno | RF28 | C | pendente |

## Marco de demonstração (fim do M5)

Com o perfil `seed` e o provedor simulado, deve ser possível, do zero: admin convida professor → professor cria turma e importa alunos (os RAs de `fixtures/imagens/gabarito_real.json`) → usa a avaliação fictícia → envia as 3 imagens de teste → revisa e publica → aluno entra com convite e vê nota e feedback. Se o autor quiser, um teste Playwright cobre esse roteiro (opcional).

## Ligação com o modelo real

Até o M5, desenvolva e teste com `VLM_PROVIDER=simulated`. Para o primeiro teste com a API real (feito pelo autor, com a chave dele): perfil `gemini`, as 3 imagens de `fixtures/imagens/` e conferência manual do resultado. Nunca coloque a chave em arquivo versionado.
