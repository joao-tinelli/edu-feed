---
name: revisar-entrega
description: Checklist de revisão antes de marcar uma spec da EduFeed como concluída (testes, segurança, regras de negócio, migrações, textos). Use ao terminar qualquer spec ou antes de abrir um pull request.
---

# Revisar a entrega

Percorra a lista e corrija o que falhar antes de marcar a spec como concluída.

**Escopo**
- [ ] Todos os critérios de aceitação da spec têm teste automatizado (cite o ID do critério no nome ou comentário do teste).
- [ ] Nada fora de `plataforma/` foi alterado (`git status` e `git diff --stat`).
- [ ] Nenhuma funcionalidade de outra spec foi adiantada sem pedido.

**Verificações**
- [ ] `cd backend && ./mvnw verify` passa (inclui JaCoCo ≥ 70%).
- [ ] `cd frontend && npm run lint && npm run test && npm run build` passa (se o front mudou).
- [ ] `docker compose up --build` sobe do zero e as migrações aplicam num banco vazio.

**Regras de negócio (AGENTS.md, seção 6)**
- [ ] Publicação continua impossível sem revisão; aluno só vê os próprios dados; professor só vê as próprias turmas (há testes de acesso negado para os endpoints novos).
- [ ] Toda chamada ao VLM nova é registrada em `vlm_call`.
- [ ] Testes golden de prompt continuam passando; prompts e fixtures não foram editados.

**Segurança e qualidade**
- [ ] Nenhum segredo em código, configuração versionada ou log; `.env.example` atualizado se surgiu variável nova.
- [ ] Entradas validadas; erros em `ProblemDetail` com texto em português.
- [ ] Nenhuma migração antiga foi editada.
- [ ] Textos de tela em português; estados de carregamento, erro e vazio tratados.

**Fechamento**
- [ ] Status da spec atualizado em `specs/90-plano.md`; "Notas de implementação" e "Dúvidas abertas" preenchidas na spec, se houver.
- [ ] Commits no formato `tipo(escopo): descrição [spec N, RFxx]`.
