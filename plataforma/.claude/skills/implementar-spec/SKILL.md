---
name: implementar-spec
description: Fluxo para implementar uma spec da plataforma EduFeed (pasta specs/), do planejamento aos testes e à atualização do plano. Use sempre que for começar ou continuar a implementação de uma funcionalidade.
---

# Implementar uma spec

1. **Escolha a spec.** Abra `specs/90-plano.md` e pegue a primeira spec com status "pendente" cujo marco anterior esteja concluído. Se o autor pediu uma spec específica, use essa.
2. **Leia o contexto mínimo:** a spec escolhida inteira; as seções de `specs/02-modelo-de-dados.md` e `specs/03-api.md` que ela cita; `specs/01-arquitetura.md` se ela envolver fila, VLM ou armazenamento. Não leia tudo de uma vez sem necessidade.
3. **Planeje antes de codar.** Escreva (na resposta, não em arquivo) uma lista curta: migrações, entidades, serviços, endpoints, telas e testes que vai criar ou alterar, e quais critérios de aceitação cada teste cobre. Se algo estiver ambíguo, pare e pergunte; registre a dúvida na seção "Dúvidas abertas" da spec.
4. **Implemente em fatias verticais pequenas** (migração → domínio → serviço → endpoint → tela), com commit a cada fatia que compila e passa nos testes.
5. **Testes primeiro para as regras de negócio.** Cada critério de aceitação da spec vira pelo menos um teste (unitário para regra pura; integração com Testcontainers para persistência e endpoints; Vitest para lógica de tela). Nomeie o teste com o ID do critério quando houver (ex.: `CA-13.4`).
6. **Rode as verificações** (`./mvnw verify`; `npm run lint && npm run test && npm run build`) e corrija tudo.
7. **Feche a spec:** use a skill `revisar-entrega`; marque o status como "concluída" em `specs/90-plano.md` com a data; anote no fim da spec qualquer decisão tomada durante a implementação ("Notas de implementação").

Não implemente funcionalidades de specs futuras "de passagem". Não altere fixtures nem arquivos fora de `plataforma/`.
