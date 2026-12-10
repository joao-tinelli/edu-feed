# Spec 21 — Históricos (S) e relatórios (C)

**Requisitos:** RF18 (S), RF27 (S), RF19 (C). **Depende de:** specs 17 e 18.

## Histórico do professor (RF18)
Página com as avaliações de todas as turmas do professor, filtrável por turma e período, com média, nº de folhas e situação (pendentes de revisão, publicadas). Por turma, a evolução da média entre avaliações (gráfico de linha).

## Histórico e evolução do aluno (RF27)
Página do aluno com todas as avaliações publicadas em ordem cronológica e um gráfico de linha da nota; por questão, nada novo (detalhe continua na spec 18).

## Relatórios (RF19, desejável)
- `GET /api/assessments/{id}/report.csv`: uma linha por aluno (nome, RA, nota, marcação por questão, situação), UTF-8 com BOM, separador `;`.
- `GET /api/assessments/{id}/report.pdf`: resumo da avaliação (estatísticas e gráficos da spec 17) e tabela de notas; gerado no back-end (por exemplo OpenPDF ou similar com licença livre).

## Critérios de aceitação
- **CA-21.1** O aluno vê só as próprias avaliações publicadas no histórico, em ordem de data.
- **CA-21.2** A evolução da média por turma considera só folhas revisadas ou publicadas.
- **CA-21.3** O CSV tem uma linha por folha revisada/publicada e abre corretamente no Excel em pt-BR.
- **CA-21.4** O PDF é gerado para uma avaliação com 60 folhas em menos de 5 s.

## Dúvidas abertas
(nenhuma)
