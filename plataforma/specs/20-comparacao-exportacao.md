# Spec 20 — Comparação de modelos e exportação (S)

**Requisitos:** RF25. **Depende de:** spec 19.

## Objetivo
Comparar modelos lado a lado numa execução experimental e exportar os resultados em CSV.

## Regras e telas
- Seletor de 2 a 4 modelos e de nível; tabela lado a lado com acurácia, acurácia balanceada, F1 macro, RA dígito, RA completo, folha 100%, JSON inválido, disponibilidade (503 por requisição), latência p90 e tokens; diferenças com p de Holm quando houver comparação pareada correspondente.
- `GET /api/experiments/{id}/export.csv`: um CSV "largo" (uma linha por modelo e nível, uma coluna por métrica, com IC), UTF-8 com BOM e separador `;` (abre direto no Excel em pt-BR).

## Critérios de aceitação
- **CA-20.1** Comparar 31B × 3.1 Flash-Lite na foto boa mostra RA completo 0,975 × 0,880 e a diferença como significativa (com a execução real importada).
- **CA-20.2** O CSV exportado abre com colunas e acentos corretos e tem 12 linhas para 4 modelos × 3 níveis.

## Dúvidas abertas
(nenhuma)
