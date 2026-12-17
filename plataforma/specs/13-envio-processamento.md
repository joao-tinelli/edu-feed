# Spec 13 — Envio de fotos, fila e cliente VLM

**Requisitos:** RF03, RF04, RF05, RF09, RNF02, RNF03, RNF10. **Depende de:** specs 11 e 12. Siga a skill `integracao-vlm`.

## Objetivo
O professor envia várias fotos de uma vez para uma avaliação pronta; cada foto vira uma `AnswerSheet` na fila; os trabalhadores processam a fila chamando o VLM, com tolerância a indisponibilidade e registro de toda chamada.

## Parte A — Cliente VLM (pacote `vlm`)
- Interface `VlmProvider`, `GeminiApiProvider`, `SimulatedVlmProvider`, limitador de cota por modelo, renderização de prompts e validação de JSON, exatamente como na skill `integracao-vlm`.
- `SimulatedVlmProvider` para leitura: se a imagem tiver SHA-256 igual a uma das imagens de `fixtures/imagens/`, devolve a leitura correspondente a `gabarito_real.json` (convertida para o JSON de saída do prompt); para outras imagens, devolve uma leitura determinística derivada do hash. Permite também forçar JSON inválido, 503 e 429 por configuração de teste.
- Registro `VlmCall` para cada tentativa (RF05), com `cost_equivalent_usd` calculado quando houver preço configurado (`edufeed.vlm.prices.<modelo>.input/output` por milhão de tokens; tokens de raciocínio contam como saída).

## Parte B — Envio
- `POST /api/assessments/{id}/uploads` (multipart, campo `files`, até 60 arquivos por envio). Aceita JPEG e PNG verificando a assinatura do arquivo; até `UPLOAD_MAX_MB` por arquivo. Arquivo inválido é rejeitado individualmente, com o motivo; os válidos seguem.
- A imagem é gravada no `ImageStorage` com chave = SHA-256. A mesma imagem enviada duas vezes para a mesma avaliação é rejeitada como duplicada (o professor vê o aviso).
- Cada arquivo aceito cria `AnswerSheet` `QUEUED`. Avaliação que não está `READY` recusa o envio (409).

## Parte C — Fila e processamento
Conforme `01-arquitetura.md` (fila no PostgreSQL, estados, esperas, recuperação na subida). O processamento da folha executa leitura → associação do aluno → nota → sinais → feedback (os três últimos são detalhados nas specs 14 e 15; nesta spec, deixe os pontos de extensão e cubra a leitura e o tratamento de erros).

## Telas
- Na avaliação: área de arrastar e soltar fotos (vários arquivos), com orientação ao fotografar ("folha inteira no quadro, reta, sem sombra; evite inclinar mais que alguns graus"), barra de progresso do envio e lista de rejeitados com motivo.
- Lista de folhas da avaliação com status em tempo quase real (polling a cada 5 s enquanto houver `QUEUED`, `PROCESSING` ou `UNAVAILABLE`), contadores por status e ação "Reprocessar" para `FAILED`.
- Administração: tabela de `VlmCall` (data, finalidade, modelo, versão, status HTTP, resultado, latência, tokens), com filtros.

## Critérios de aceitação
- **CA-13.1** Enviar 3 imagens de `fixtures/imagens/` com o provedor simulado leva as 3 folhas a `AWAITING_REVIEW` e grava a leitura igual a `gabarito_real.json`.
- **CA-13.2** Arquivo `.jpg` que na verdade é texto é rejeitado; arquivo acima do limite é rejeitado; os demais do mesmo envio são aceitos.
- **CA-13.3** Mesma imagem enviada de novo para a mesma avaliação é rejeitada como duplicada.
- **CA-13.4** Simulado devolvendo 503: a folha vai para `UNAVAILABLE` com `next_attempt_at` futuro, não conta como falha e é processada quando o simulado volta a responder; cada tentativa gera uma `VlmCall` com `outcome=UNAVAILABLE`.
- **CA-13.5** 429 com `PerDay`: o modelo fica pausado até a meia-noite do Pacífico (teste com relógio injetado).
- **CA-13.6** Erro 400 da API: folha `FAILED` com `last_error` legível; "Reprocessar" a coloca de volta em `QUEUED`.
- **CA-13.7** Folha presa em `PROCESSING` há mais de 10 min volta para `QUEUED` na subida.
- **CA-13.8** Teste golden: prompt de leitura renderizado idêntico ao fixture; corpo enviado ao `MockWebServer` com a imagem antes do texto, sem `temperature`, com `thinkingLevel=minimal`.
- **CA-13.9** Dois trabalhadores concorrentes nunca processam a mesma folha (`SKIP LOCKED`; teste de concorrência).

## Fora do escopo
Pré-processamento de imagem (recorte, endireitamento); câmera ao vivo; fila externa.

## Dúvidas abertas
(nenhuma)

## Notas de implementação
- Migração `V3__uploads_answer_sheets_and_readings.sql` cria `upload_batch`, `answer_sheet`, `reading` e `reading_answer`, adiciona `fk_vlm_call_answer_sheet` e índices para a fila (`status, next_attempt_at, id`).
- `SimulatedVlmProvider` reconhece as 3 imagens de `fixtures/imagens/` pelo SHA-256 e devolve a leitura correspondente a `gabarito_real.json`, ou deriva leitura determinística do hash para outras imagens (`CA-13.1`), além de permitir injetar saídas/erros 503, 429 e 400 nos testes (`CA-13.4`, `CA-13.5`, `CA-13.6`).
- `GeminiApiProvider` envia a imagem em base64 **antes** do texto, sem `temperature`, com `thinkingConfig.thinkingLevel = minimal` e `media_resolution` somente nos modelos Gemini (`CA-13.8`); `VlmQuotaLimiter` aplica margem de 10% sobre RPM/TPM/RPD e pausa o modelo até a meia-noite de `America/Los_Angeles` em `429 PerDay` (`CA-13.5`); `VlmCostCalculator` calcula `cost_equivalent_usd` somando tokens de saída e de raciocínio quando preços estão configurados.
- `SheetUploadService` + `ImageSignatureValidator` + `FileSystemImageStorage` validam assinatura real JPEG/PNG, tamanho (`UPLOAD_MAX_MB`), limite de 60 arquivos por lote e duplicidade por SHA-256 na avaliação (`CA-13.2`, `CA-13.3`), bloqueando avaliações fora de `READY` com `409`.
- `SheetClaimService` reserva lotes com `SELECT ... FOR UPDATE SKIP LOCKED` (`CA-13.9`), `SheetProcessingService` aplica espera crescente (30 s, 90 s, 240 s, 10 min) em `UNAVAILABLE` e expõe `SheetPostReadingHook` para as Specs 14 e 15, e `StuckSheetRecoveryRunner` recoloca folhas presas em `PROCESSING` há mais de 10 min de volta em `QUEUED` na subida (`CA-13.7`).
- Front-end adiciona `/professor/avaliacoes/:assessmentId/folhas` (`AssessmentSheetsPage`) com dropzone, orientação de foto, resumo de rejeitados, contadores/filtro por status, polling automático a cada 5 s e botão "Reprocessar", além de `/admin/chamadas-vlm` (`AdminVlmCallsPage`) com filtros e paginação.
