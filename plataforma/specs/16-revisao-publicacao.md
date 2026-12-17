# Spec 16 — Revisão e publicação

**Requisitos:** RF14, RF15, RNF06. **Depende de:** specs 14 e 15.

## Objetivo
O professor revisa cada folha vendo a foto ao lado da leitura, corrige RA (aluno), marcações e feedback, marca como revisada e publica. Nada chega ao aluno sem revisão.

## Regras
- **Toda folha precisa de revisão** (`REVIEWED`) antes de ser publicada, com ou sem sinais.
- Não é possível marcar como revisada uma folha: sem aluno associado; com sinais de RA não resolvidos (`RA_INVALID`, `RA_NOT_FOUND`, `RA_DUPLICATE`); com parágrafo de feedback desatualizado (`stale`) ou ausente; ou com `FEEDBACK_PENDING` não resolvido. O professor resolve regenerando, editando ou confirmando o parágrafo. Os demais sinais são resolvidos ao revisar (o professor confirma ou corrige).
- Corrigir marcações grava `SheetAnswer` com `source=TEACHER`, recalcula a nota e marca o parágrafo como desatualizado (spec 15). A `Reading` original nunca é alterada (fica para auditoria).
- Corrigir o aluno: escolher um `Student` da turma (busca por nome ou RA).
- Editar parágrafo: grava `source=TEACHER`, `stale=false`.
- Publicar (`POST /api/assessments/{id}/publish`): publica todas as folhas `REVIEWED` da avaliação (ou uma seleção) e retorna quantas foram publicadas e quantas ficaram de fora (e por quê). Folha em qualquer outro status nunca é publicada (409 se pedida individualmente).
- Despublicar uma folha a devolve para `AWAITING_REVIEW` e a esconde do aluno.

## Telas
- **Fila de revisão** da avaliação: lista ordenada por prioridade (sinais de RA, depois `JSON_INVALID`, depois nº de sinais, depois confiança mínima), com filtros por status e por tipo de sinal, e contadores.
- **Revisão de uma folha:** à esquerda, a foto com zoom e arraste; à direita, RA lido e aluno associado (com troca), as 10 questões com a marcação vigente editável (botões A–E, em branco, múltipla, ilegível), confiança, sinais destacados, nota atualizada em tempo real, e o feedback (bloco determinístico recolhível + parágrafo editável, com aviso quando desatualizado e botão "Regenerar"). Botões "Marcar como revisada e ir para a próxima" e "Anterior/Próxima". Em telas estreitas, foto e leitura em abas.
- **Publicação:** resumo (revisadas, pendentes, publicadas) e botão "Publicar revisadas".

## Critérios de aceitação
- **CA-16.1** Publicar uma folha `AWAITING_REVIEW` é impossível pela API (409), mesmo chamando o endpoint diretamente.
- **CA-16.2** Folha sem aluno associado, ou com parágrafo desatualizado, não pode ser marcada como revisada (409 com mensagem que diz o que falta).
- **CA-16.3** Corrigir a marcação da questão 5 de B para E (correta E) aumenta a nota em 1 e marca o parágrafo 5 como desatualizado; a `Reading` original continua com B.
- **CA-16.4** Após publicar, o aluno vê a folha (spec 18); após despublicar, não vê mais.
- **CA-16.5** A tela de revisão mostra foto e leitura lado a lado em 1280 px e em abas em 360 px.
- **CA-16.6** Professor de outra turma recebe 404 em todos os endpoints desta spec.

## Dúvidas abertas
(nenhuma)

## Notas de implementação
- `ReviewQueuePriorityComparator` ordena `GET /api/assessments/{id}/sheets` por sinais de RA não resolvidos (`RA_INVALID`, `RA_NOT_FOUND`, `RA_DUPLICATE`) → `JSON_INVALID` → número de sinais decrescente → confiança mínima crescente, com suporte a filtros combinados `status` e `flagType`.
- `SheetReviewService` + `SheetReviewController` expõem `GET /api/sheets/{id}`, `GET /api/sheets/{id}/image`, `PUT /api/sheets/{id}/answers`, `PUT /api/sheets/{id}/feedback/{n}`, `POST /api/sheets/{id}/feedback/regenerate`, `POST /api/sheets/{id}/review`, `POST /api/assessments/{id}/publish` e `POST /api/sheets/{id}/unpublish`, retornando `404` para professor que não seja dono da turma em todos os endpoints (`CA-16.6`).
- `markReviewed` bloqueia com `409 SHEET_REVIEW_INCOMPLETE` (`missingItems` detalhado em português) folhas sem aluno associado, com sinais de RA ou `FEEDBACK_PENDING` não resolvidos ou com parágrafo de feedback ausente/`stale` (`CA-16.2`); ao concluir a revisão, grava `ra_final` e resolve os demais sinais (`MULTIPLE`, `ILLEGIBLE`, `LOW_CONFIDENCE`, `JSON_INVALID`).
- `updateAnswers` grava `SheetAnswer` com `source=TEACHER` preservando `Reading` inalterada para auditoria, recalcula a nota em tempo real e marca `QuestionFeedback.stale = true` quando a marcação muda (`CA-16.3`); edições sobre uma folha `REVIEWED` retornam-na automaticamente a `AWAITING_REVIEW`.
- `publishReviewedSheets` bloqueia com `409` qualquer tentativa de publicar folhas não revisadas (`CA-16.1`), publica apenas folhas `REVIEWED` retornando as ignoradas com motivo, e `unpublishSheet` devolve a folha publicada para `AWAITING_REVIEW`, ocultando-a da consulta de folhas publicadas do aluno (`findPublishedByStudentUserId`, `CA-16.4`).
- No front-end, `AssessmentSheetsPage` acrescenta o painel de resumo e ação de publicação, filtro por tipo de sinal e despublicação; `SheetReviewPage` (`/professor/folhas/:sheetId/revisao`) exibe visualizador da foto com zoom e arraste, associação de aluno, edição das 10 questões com bloco determinístico recolhível e regeneração/edição de parágrafos, alternando entre layout lado a lado em `≥ 900 px` (`1280 px`) e abas em `< 900 px` (`360 px`, `CA-16.5`).
