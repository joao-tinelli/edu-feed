# Spec 03 — API REST (visão geral)

Prefixo `/api`; JSON; autenticação `Authorization: Bearer <jwt>` (exceto onde indicado); erros em `application/problem+json`. A documentação detalhada é gerada pelo springdoc (`/swagger-ui.html`) e deve corresponder a esta tabela. Cada spec de funcionalidade detalha os campos.

| Método e rota | Papel | Spec | Descrição |
| --- | --- | --- | --- |
| `POST /api/auth/login` | público | 10 | e-mail + senha → `{token, user}` |
| `POST /api/auth/register` | público | 10 | código do convite + nome + e-mail + senha → cria a conta |
| `GET /api/auth/invites/{code}` | público | 10 | valida um código e mostra o papel e, para aluno, nome e turma |
| `GET /api/me` | autenticado | 10 | usuário atual |
| `POST /api/admin/invites` | ADMIN | 10 | cria convite de professor |
| `GET /api/admin/invites` | ADMIN | 10 | lista convites de professor |
| `GET /api/admin/vlm-calls` | ADMIN | 13 | registro de chamadas ao VLM (filtros por período, finalidade, modelo) |
| `GET/POST /api/classrooms` | TEACHER | 11 | listar e criar turmas do professor |
| `GET/PUT/DELETE /api/classrooms/{id}` | TEACHER | 11 | detalhe, edição, exclusão (só sem avaliações) |
| `GET/POST /api/classrooms/{id}/students` | TEACHER | 11 | listar e cadastrar alunos (nome, RA) |
| `POST /api/classrooms/{id}/students/import` | TEACHER | 11 | importar alunos por CSV (`nome;ra`) |
| `PUT/DELETE /api/students/{id}` | TEACHER | 11 | editar e excluir aluno |
| `POST /api/students/{id}/invite` | TEACHER | 11 | gera (ou regenera) o convite do aluno |
| `GET/POST /api/classrooms/{id}/assessments` | TEACHER | 12 | listar e criar avaliações |
| `GET/PUT /api/assessments/{id}` | TEACHER | 12 | detalhe e edição (questões, alternativas, justificativas, gabarito) |
| `POST /api/assessments/{id}/questions/{n}/draft-justifications` | TEACHER | 12 | pede rascunho das justificativas ao LLM |
| `POST /api/assessments/{id}/questions/{n}/approve-justifications` | TEACHER | 12 | aprova as justificativas da questão |
| `POST /api/assessments/{id}/ready` | TEACHER | 12 | marca como pronta (valida completude) |
| `GET /api/answer-sheet-template.pdf` | autenticado | 12 | folha de respostas em branco (layout 1.2) |
| `POST /api/assessments/{id}/uploads` | TEACHER | 13 | envio em lote (multipart, vários arquivos) |
| `GET /api/assessments/{id}/sheets` | TEACHER | 13, 16 | lista de folhas com status, aluno, nota e sinais (filtros) |
| `GET /api/sheets/{id}` | TEACHER | 16 | detalhe: leitura, respostas vigentes, sinais, feedback, bloco determinístico |
| `GET /api/sheets/{id}/image` | TEACHER (dono) ou STUDENT (dono, spec 23) | 16, 23 | imagem da folha |
| `POST /api/sheets/{id}/reprocess` | TEACHER | 13 | reprocessa folha `FAILED` ou pedida pelo professor |
| `PUT /api/sheets/{id}/answers` | TEACHER | 16 | corrige RA (aluno) e marcações |
| `PUT /api/sheets/{id}/feedback/{n}` | TEACHER | 16 | edita o parágrafo de uma questão |
| `POST /api/sheets/{id}/feedback/regenerate` | TEACHER | 16 | regenera os parágrafos (marcações atuais) |
| `POST /api/sheets/{id}/review` | TEACHER | 16 | marca como revisada |
| `POST /api/assessments/{id}/publish` | TEACHER | 16 | publica as folhas revisadas |
| `POST /api/sheets/{id}/unpublish` | TEACHER | 16 | despublica uma folha (volta para revisão) |
| `GET /api/assessments/{id}/dashboard` | TEACHER | 17 | distribuição de notas e erros por questão |
| `GET /api/classrooms/{id}/dashboard` | TEACHER | 17 | distribuição por turma |
| `GET /api/student/results` | STUDENT | 18 | avaliações publicadas do aluno |
| `GET /api/student/results/{sheetId}` | STUDENT | 18 | resultado detalhado com feedback |
| `POST /api/experiments/import` | TEACHER | 19 | importa resultados do experimento (arquivos gerados pelos scripts) |
| `GET /api/experiments`, `GET /api/experiments/{id}` | TEACHER | 19, 20 | lista e detalhe (métricas, matrizes, comparações, disponibilidade) |
| `GET /api/experiments/{id}/export.csv` | TEACHER | 20 | exportação |
| `GET /api/assessments/{id}/report.csv` / `.pdf` | TEACHER | 21 | relatórios |
| `GET /api/student/history` | STUDENT | 21 | histórico e evolução |
