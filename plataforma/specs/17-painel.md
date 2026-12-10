# Spec 17 — Painel do professor

**Requisitos:** RF16, RF17, RNF02 (painel em até 3 s para turma de 60 alunos). **Depende de:** spec 16.

## Objetivo
Mostrar, por avaliação e por turma, a distribuição de notas, as questões com maior taxa de erro e as alternativas incorretas mais marcadas.

## Regras
- Considera só folhas `REVIEWED` ou `PUBLISHED` (dados revisados), com opção de incluir as `AWAITING_REVIEW` marcada como "dados não revisados".
- Distribuição de notas: histograma 0–10, média, mediana, desvio padrão, mínimo e máximo.
- Por questão: taxa de acerto, taxa de erro, taxa de em branco/múltipla/ilegível e contagem de cada alternativa marcada, destacando a alternativa incorreta mais marcada (distrator mais atraente).
- Por turma: as mesmas estatísticas por avaliação, lado a lado.
- Agregações feitas no PostgreSQL (consultas agregadas), não em memória.

## Telas
Página da avaliação com: cartões (folhas, média, mediana), histograma de notas, tabela/gráfico de barras por questão ordenado pela taxa de erro, e para cada questão a distribuição das alternativas marcadas. Gráficos com biblioteca leve compatível com React (por exemplo Recharts), acessíveis (rótulos e valores visíveis).

## Critérios de aceitação
- **CA-17.1** Com dados conhecidos (seed com 10 folhas revisadas), média, mediana, histograma e taxas por questão batem com o cálculo esperado no teste.
- **CA-17.2** A alternativa incorreta mais marcada de cada questão é identificada corretamente (empate: todas as empatadas).
- **CA-17.3** Para uma turma com 60 folhas, o endpoint responde em menos de 3 s no ambiente Docker local (teste de desempenho simples).
- **CA-17.4** Folhas não revisadas só entram quando a opção é marcada e aparecem sinalizadas.

## Dúvidas abertas
(nenhuma)
