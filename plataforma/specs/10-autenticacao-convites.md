# Spec 10 — Autenticação e convites

**Requisitos:** RF01, RF02, RNF05. **Depende de:** esqueleto do projeto (marco M0).

## Objetivo
Login com e-mail e senha, sessão por JWT, três perfis, e cadastro **somente por convite**: o administrador convida professores; o professor convida alunos (spec 11).

## Regras
- O administrador inicial é criado na subida a partir de `ADMIN_EMAIL`/`ADMIN_PASSWORD`, se ainda não existir nenhum `ADMIN`.
- Convite: código de 12 caracteres (alfabeto sem `0 O 1 I L`), uso único, validade padrão de 30 dias, papel fixo. Convite de aluno aponta para um `student` já cadastrado (RA definido pelo professor).
- Cadastro (`/api/auth/register`): código válido, não usado e não expirado + nome + e-mail (único) + senha (mínimo 8 caracteres, com letra e número). Para aluno, o usuário criado é vinculado ao `student` do convite. O aluno **não informa o RA**.
- Login: resposta genérica para e-mail ou senha errados ("E-mail ou senha incorretos"); após 5 falhas seguidas no mesmo e-mail, bloquear por 5 minutos.
- JWT com `sub` = id do usuário e `role`; expiração `JWT_EXPIRATION`. Usuário inativo não autentica.

## Telas
- **Login.** **Cadastro por convite:** campo do código → mostra o papel (e, para aluno, nome e turma) → nome, e-mail, senha.
- **Administração (ADMIN):** lista de convites de professor com status (pendente, usado, expirado) e botão "Gerar convite" que mostra o código para copiar.
- Menu e rotas por papel; rota sem permissão leva a uma página "Acesso negado".

## Critérios de aceitação
- **CA-10.1** Com banco vazio e variáveis definidas, a aplicação sobe com um único administrador; reiniciar não cria outro.
- **CA-10.2** Admin gera convite de professor; o código funciona uma única vez; um segundo uso retorna 409 com mensagem em português.
- **CA-10.3** Convite expirado retorna 410 (ou 409) e não cria conta.
- **CA-10.4** Aluno cadastrado por convite fica vinculado ao `student` correto e `GET /api/me` mostra nome e turma; não existe campo ou endpoint para o aluno alterar o RA.
- **CA-10.5** Endpoints de professor retornam 403 para aluno e para admin; endpoints de admin retornam 403 para professor.
- **CA-10.6** Senhas armazenadas com BCrypt; nenhum log contém senha ou token.
- **CA-10.7** 5 senhas erradas seguidas bloqueiam o login daquele e-mail por 5 minutos.

## Fora do escopo
Recuperação de senha por e-mail; login social; múltiplos administradores pela interface.

## Dúvidas abertas
(nenhuma)

## Notas de implementação
- Migração `V1__users_classrooms_students_invites.sql` criou `app_user`, `classroom`, `student` e `invite` com `CHECK` explícitos de papel, alfabeto do código (`^[2-9A-HJ-KM-NP-Z]{12}$`), formato de RA (`^[0-9]{7}$`) e consistência entre `role` e `student_id`, além da coluna `revoked_at` pronta para a invalidação de convites regenerados na Spec 11.
- Códigos expirados ou revogados retornam `410 Gone` (`INVITE_EXPIRED`); códigos já utilizados retornam `409 Conflict` (`INVITE_ALREADY_USED`), com bloqueio pessimista (`SELECT ... FOR UPDATE`) no consumo do convite.
- Bloqueio de 5 minutos após 5 falhas seguidas por e-mail implementado em `LoginAttemptService` (`429 Too Many Requests`, `LOGIN_LOCKED`) com `Clock` injetável para testes determinísticos.
- `jacoco.haltOnFailure` passou a `true` no `pom.xml` (meta ≥ 70%).
