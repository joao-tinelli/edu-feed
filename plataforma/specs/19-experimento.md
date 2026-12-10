# Spec 19 — Experimento na plataforma

**Requisitos:** RF21, RF22, RF23, RF24 (M). **Depende de:** spec 10.

## Objetivo
Trazer para a plataforma os resultados do experimento do TCC, que **já foram produzidos e congelados pelos scripts Python** (raiz do repositório). A plataforma **não refaz** a geração das imagens, a bateria de leituras nem o cálculo estatístico: ela importa os arquivos gerados pelos scripts e os apresenta. Esta é a opção prevista no Documento de Concepção ("manter RF21 a RF23 e calcular as métricas nos scripts"); os RF21–RF24 estão atendidos pelos scripts, e a plataforma dá acesso e visualização.

## Entradas (pasta gerada pelos scripts, enviada como .zip)
- `dados/bateria/avaliacao.json` e `manifest.csv` (ground truth e parâmetros de degradação de cada imagem: RF21, RF22);
- `resultados/bateria/metricas.csv`, `metricas_por_classe.csv`, `comparacoes.csv`, `disponibilidade.csv`, `calibracao.csv` e `matriz_<modelo>_<nivel>.csv` (RF23, RF24);
- opcional: `resultados/coerencia/coerencia.csv` (qualidade do feedback).

Os formatos são os produzidos por `../edufeed/metricas.py` e `../edufeed/coerencia.py` (ler esses arquivos para conhecer as colunas; não alterá-los).

## Regras
- `POST /api/experiments/import` recebe o .zip, valida a presença e o cabeçalho dos arquivos obrigatórios e grava `experiment_run` e as tabelas `experiment_*` numa única transação (falhou um arquivo, nada é gravado).
- Metadados (`source_info`): versão do gerador e semente (de `avaliacao.json`), versão do prompt (do `resumo.md`, se presente) e um campo livre para a tag do git informado pelo professor.
- As imagens do experimento **não** são importadas (só o manifest).

## Telas
- Lista de execuções importadas.
- Detalhe: tabela de métricas por modelo e nível (com IC), gráficos de acurácia e de RA completo por nível com barras de erro, matrizes de confusão (heatmap com contagens e percentuais por linha), comparações pareadas (com p e p de Holm, destacando significativas), disponibilidade por modelo e, se importada, a coerência do feedback.

## Critérios de aceitação
- **CA-19.1** Importar a pasta de resultados da bateria real cria uma execução com 4 modelos × 3 níveis de métricas e 12 matrizes de confusão.
- **CA-19.2** Um .zip sem `metricas.csv` é rejeitado com mensagem clara e nada é gravado.
- **CA-19.3** Os valores exibidos batem com os CSVs (teste com um conjunto pequeno de arquivos de exemplo criado no próprio teste).
- **CA-19.4** Só professores acessam; aluno recebe 403.

## Fora do escopo
Executar leituras experimentais pela plataforma; recalcular estatísticas.

## Dúvidas abertas
(nenhuma)
