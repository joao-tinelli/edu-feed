# Spec 14 — Leitura, nota e sinais de revisão

**Requisitos:** RF10, RF11, RF13, RNF01. **Depende de:** spec 13.

## Objetivo
Transformar a resposta do VLM em leitura estruturada, associar o aluno pelo RA, calcular a nota e gerar os sinais que priorizam a revisão.

## Regras
- **Leitura (RF10):** JSON validado por `esquema_leitura.json`; questões exatamente 1..10. Mapeamento `BRANCO→BLANK`, `MULTIPLA→MULTIPLE`, `ILEGIVEL→ILLEGIBLE`. Confiança por questão e do RA gravadas como vieram (0–1).
- **JSON inválido:** grava `Reading` com `json_valid=false`, nenhuma `ReadingAnswer`; as 10 `SheetAnswer` ficam `ILLEGIBLE` (fonte `VLM`), nota 0, sinal `JSON_INVALID`. A folha vai para revisão (o professor corrige à mão).
- **RA:** se `ra_read` tem exatamente 7 dígitos (`^[0-9]{7}$`), procura `Student` com esse RA **na turma da avaliação**. Sinais: `RA_INVALID` (formato errado ou com `?`), `RA_NOT_FOUND` (formato ok, mas não existe na turma), `RA_DUPLICATE` (outra folha da mesma avaliação já associada ao mesmo aluno; as duas recebem o sinal).
- **Nota (RF11):** número de questões cuja `SheetAnswer.mark` é igual a `question.correct_option`; `BLANK`, `MULTIPLE` e `ILLEGIBLE` valem zero. Escala 0–10, inteira. Recalculada sempre que uma `SheetAnswer` muda.
- **Sinais por questão (RF13):** `MULTIPLE` e `ILLEGIBLE` quando a marcação lida é dessas classes; `LOW_CONFIDENCE` quando a confiança da questão < `REVIEW_CONFIDENCE_THRESHOLD` (0,70). Sinal de folha `LOW_CONFIDENCE` quando a confiança do RA < limiar.
- Os sinais **priorizam** a revisão (ordenação e destaque), mas **todas** as folhas exigem revisão antes da publicação (decisão baseada na bateria: os sinais deixaram passar 20% a 30% das folhas com erro na foto boa).

## Critérios de aceitação
- **CA-14.1** Leitura válida com RA existente: aluno associado, 10 `SheetAnswer` (fonte `VLM`) e nota correta para o gabarito da avaliação (teste com a avaliação fictícia: marcações iguais ao gabarito → nota 10).
- **CA-14.2** RA `12?4567` → `RA_INVALID`, aluno não associado, marcações aproveitadas.
- **CA-14.3** RA com 8 dígitos → `RA_INVALID`, marcações aproveitadas (caso real observado no piloto).
- **CA-14.4** Duas folhas com o mesmo RA → ambas com `RA_DUPLICATE`.
- **CA-14.5** JSON inválido → `JSON_INVALID`, nota 0, 10 marcações `ILLEGIBLE`, folha em `AWAITING_REVIEW`.
- **CA-14.6** Questão com confiança 0,65 → `LOW_CONFIDENCE` naquela questão; com 0,70 → sem sinal.
- **CA-14.7** `BLANK`, `MULTIPLE` e `ILLEGIBLE` valem zero na nota; `MULTIPLE` e `ILLEGIBLE` geram sinal, `BLANK` não.

## Dúvidas abertas
(nenhuma)
