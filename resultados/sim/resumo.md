# Resultados

Prompt: `leitura_v2` · bootstrap B=1000 (reamostragem por gabarito)

## Disponibilidade da API

| Modelo | Requisições | 200 | 503 | 429 | Rede | Outros | Imagens concluídas |
|---|---|---|---|---|---|---|---|
| sim-forte | 90 | 90 | 0 | 0 | 0 | 0 | 90 |
| sim-fraco | 90 | 90 | 0 | 0 | 0 | 0 | 90 |

## Leitura (só imagens com resposta do modelo)

| Modelo | Nível | Folhas | Acurácia [IC95] | Ac. bal. | F1 macro | RA dígito | RA completo [IC95] | Folha 100% | JSON inválido | Revisão | Fila capta erros | Lat. p90 (ms) | Tokens in/out/think |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| sim-forte | boa | 30 | 0.997 [0.990; 1.000] | 0.998 | 0.996 | 0.990 | 0.933 [0.833; 1.000] | 0.933 | 0.000 | 0.800 | 1.000 | 3594 | 1500/300/0 |
| sim-forte | ruim | 30 | 0.957 [0.927; 0.980] | 0.943 | 0.946 | 0.976 | 0.833 [0.700; 0.967] | 0.533 | 0.000 | 0.900 | 0.929 | 3632 | 1500/300/0 |
| sim-forte | pessima | 30 | 0.823 [0.753; 0.880] | 0.799 | 0.811 | 0.867 | 0.400 [0.233; 0.567] | 0.033 | 0.033 | 1.000 | 1.000 | 3422 | 1500/290/0 |
| sim-fraco | boa | 30 | 0.913 [0.833; 0.967] | 0.903 | 0.913 | 0.938 | 0.833 [0.700; 0.967] | 0.533 | 0.033 | 0.833 | 1.000 | 3567 | 1500/290/0 |
| sim-fraco | ruim | 30 | 0.713 [0.610; 0.800] | 0.693 | 0.717 | 0.776 | 0.300 [0.133; 0.467] | 0.033 | 0.100 | 0.967 | 1.000 | 3732 | 1500/271/0 |
| sim-fraco | pessima | 30 | 0.513 [0.420; 0.600] | 0.463 | 0.473 | 0.638 | 0.100 [0.000; 0.233] | 0.000 | 0.133 | 1.000 | 1.000 | 3764 | 1500/262/0 |

## Matriz de confusão — sim-forte — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 32 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 37 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 56 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 53 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 61 | 0 | 1 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 18 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 21 | 0 | 0 |
| ILEGIVEL | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 21 | 0 |

## Matriz de confusão — sim-forte — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 25 | 0 | 1 | 0 | 1 | 2 | 0 | 1 | 2 |
| B | 1 | 29 | 1 | 0 | 2 | 1 | 0 | 1 | 2 |
| C | 1 | 0 | 49 | 2 | 1 | 0 | 1 | 1 | 1 |
| D | 0 | 2 | 0 | 49 | 0 | 2 | 0 | 0 | 0 |
| E | 1 | 3 | 1 | 0 | 51 | 1 | 1 | 1 | 3 |
| BRANCO | 0 | 0 | 0 | 1 | 1 | 14 | 0 | 0 | 2 |
| MULTIPLA | 0 | 0 | 3 | 1 | 0 | 2 | 15 | 0 | 0 |
| ILEGIVEL | 0 | 1 | 0 | 2 | 1 | 1 | 1 | 15 | 0 |

## Matriz de confusão — sim-forte — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 31 | 0 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| B | 0 | 35 | 0 | 0 | 1 | 1 | 0 | 0 | 0 |
| C | 0 | 0 | 55 | 1 | 0 | 0 | 0 | 0 | 0 |
| D | 1 | 0 | 0 | 52 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 1 | 0 | 1 | 60 | 0 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 0 | 0 | 1 | 16 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 1 | 0 | 0 | 1 | 19 | 0 | 0 |
| ILEGIVEL | 0 | 0 | 1 | 0 | 0 | 1 | 0 | 19 | 0 |

## Matriz de confusão — sim-fraco — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 29 | 0 | 0 | 0 | 0 | 1 | 1 | 0 | 1 |
| B | 0 | 37 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 49 | 2 | 1 | 2 | 0 | 0 | 2 |
| D | 0 | 0 | 0 | 50 | 0 | 0 | 1 | 0 | 2 |
| E | 0 | 0 | 0 | 0 | 58 | 0 | 1 | 0 | 3 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 17 | 0 | 0 | 1 |
| MULTIPLA | 2 | 0 | 0 | 1 | 0 | 1 | 15 | 1 | 1 |
| ILEGIVEL | 0 | 1 | 0 | 0 | 1 | 0 | 0 | 19 | 0 |

## Matriz de confusão — sim-fraco — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 18 | 1 | 1 | 1 | 1 | 3 | 1 | 2 | 4 |
| B | 2 | 22 | 2 | 1 | 0 | 4 | 0 | 1 | 5 |
| C | 2 | 3 | 30 | 2 | 5 | 4 | 1 | 0 | 9 |
| D | 4 | 2 | 2 | 36 | 0 | 3 | 1 | 1 | 4 |
| E | 1 | 2 | 3 | 5 | 33 | 2 | 4 | 2 | 10 |
| BRANCO | 0 | 0 | 2 | 0 | 1 | 11 | 0 | 2 | 2 |
| MULTIPLA | 3 | 2 | 4 | 2 | 6 | 1 | 2 | 0 | 1 |
| ILEGIVEL | 1 | 3 | 1 | 2 | 3 | 3 | 1 | 2 | 5 |

## Matriz de confusão — sim-fraco — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 26 | 3 | 0 | 1 | 0 | 0 | 0 | 1 | 1 |
| B | 1 | 25 | 1 | 1 | 1 | 3 | 0 | 2 | 3 |
| C | 1 | 1 | 43 | 1 | 1 | 0 | 0 | 4 | 5 |
| D | 3 | 0 | 1 | 40 | 1 | 1 | 3 | 0 | 4 |
| E | 1 | 0 | 1 | 1 | 44 | 1 | 2 | 2 | 10 |
| BRANCO | 2 | 0 | 0 | 0 | 1 | 14 | 0 | 0 | 1 |
| MULTIPLA | 0 | 0 | 0 | 2 | 1 | 2 | 12 | 2 | 2 |
| ILEGIVEL | 2 | 2 | 1 | 0 | 1 | 0 | 1 | 10 | 4 |

## Comparações pareadas (p ajustado por Holm)

| Nível | Modelo 1 | Modelo 2 | Métrica | Teste | Diferença | p | p Holm |
|---|---|---|---|---|---|---|---|
| boa | sim-forte | sim-fraco | ra_ok | McNemar exato | +0.100 | 0.4531 | 0.9062 |
| boa | sim-forte | sim-fraco | folha_ok | McNemar exato | +0.400 | 0.0018 | 0.0073 |
| boa | sim-forte | sim-fraco | acuracia_marcacao | bootstrap pareado | +0.083 | 0.0010 | 0.0070 |
| ruim | sim-forte | sim-fraco | ra_ok | McNemar exato | +0.533 | 0.0004 | 0.0032 |
| ruim | sim-forte | sim-fraco | folha_ok | McNemar exato | +0.500 | 0.0003 | 0.0025 |
| ruim | sim-forte | sim-fraco | acuracia_marcacao | bootstrap pareado | +0.243 | 0.0010 | 0.0070 |
| pessima | sim-forte | sim-fraco | ra_ok | McNemar exato | +0.300 | 0.0352 | 0.1055 |
| pessima | sim-forte | sim-fraco | folha_ok | McNemar exato | +0.033 | 1.0000 | 1.0000 |
| pessima | sim-forte | sim-fraco | acuracia_marcacao | bootstrap pareado | +0.310 | 0.0010 | 0.0070 |
