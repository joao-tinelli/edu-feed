# Resultados

Prompt: `leitura_v2` · bootstrap B=2000 (reamostragem por gabarito)

## Disponibilidade da API

| Modelo | Requisições | 200 | 503 | 429 | Rede | Outros | Imagens concluídas |
|---|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite | 18 | 18 | 0 | 0 | 0 | 0 | 18 |
| gemini-3.5-flash-lite | 19 | 18 | 0 | 1 | 0 | 0 | 18 |
| gemma-4-26b-a4b-it | 49 | 18 | 31 | 0 | 0 | 0 | 18 |
| gemma-4-31b-it | 108 | 18 | 90 | 0 | 0 | 0 | 18 |

## Leitura (só imagens com resposta do modelo)

| Modelo | Nível | Folhas | Acurácia [IC95] | Ac. bal. | F1 macro | RA dígito | RA completo [IC95] | Folha 100% | JSON inválido | Revisão | Fila capta erros | Lat. p90 (ms) | Tokens in/out/think |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite | boa | 6 | 0.883 [0.850; 0.900] | 0.894 | 0.870 | 0.976 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 0.833 | 0.833 | 3650 | 1893/329/nan |
| gemini-3.1-flash-lite | ruim | 6 | 0.800 [0.750; 0.850] | 0.739 | 0.728 | 0.786 | 0.333 [0.000; 0.667] | 0.000 | 0.000 | 0.667 | 0.667 | 2178 | 1895/273/nan |
| gemini-3.1-flash-lite | pessima | 6 | 0.467 [0.250; 0.700] | 0.449 | 0.409 | 0.500 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 2287 | 1900/287/nan |
| gemini-3.5-flash-lite | boa | 6 | 0.900 [0.850; 0.950] | 0.891 | 0.885 | 0.976 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 0.667 | 0.667 | 3020 | 1893/287/nan |
| gemini-3.5-flash-lite | ruim | 6 | 0.750 [0.717; 0.783] | 0.718 | 0.668 | 0.476 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 2562 | 1895/272/nan |
| gemini-3.5-flash-lite | pessima | 6 | 0.400 [0.217; 0.600] | 0.396 | 0.370 | 0.429 | 0.167 [0.000; 0.500] | 0.000 | 0.000 | 0.833 | 0.833 | 2200 | 1900/296/nan |
| gemma-4-26b-a4b-it | boa | 6 | 0.883 [0.850; 0.900] | 0.875 | 0.856 | 1.000 | 1.000 [1.000; 1.000] | 0.000 | 0.000 | 0.833 | 0.833 | 39434 | 1064/262/nan |
| gemma-4-26b-a4b-it | ruim | 6 | 0.717 [0.667; 0.767] | 0.666 | 0.641 | 0.476 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 35660 | 1064/260/nan |
| gemma-4-26b-a4b-it | pessima | 6 | 0.450 [0.200; 0.734] | 0.432 | 0.412 | 0.476 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 35570 | 1064/261/nan |
| gemma-4-31b-it | boa | 6 | 0.933 [0.900; 0.967] | 0.922 | 0.922 | 1.000 | 1.000 [1.000; 1.000] | 0.333 | 0.000 | 1.000 | 1.000 | 68408 | 1064/366/nan |
| gemma-4-31b-it | ruim | 6 | 0.717 [0.417; 0.917] | 0.665 | 0.725 | 0.548 | 0.333 [0.000; 0.667] | 0.000 | 0.167 | 0.833 | 0.833 | 55467 | 1064/367/nan |
| gemma-4-31b-it | pessima | 6 | 0.433 [0.167; 0.700] | 0.407 | 0.421 | 0.548 | 0.167 [0.000; 0.500] | 0.000 | 0.167 | 1.000 | 1.000 | 84386 | 1064/390/nan |

## Matriz de confusão — gemini-3.1-flash-lite — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 1 | 9 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 4 | 1 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| B | 0 | 5 | 0 | 0 | 1 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 6 | 0 | 1 | 4 | 0 | 0 | 0 |
| D | 0 | 0 | 1 | 5 | 2 | 2 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 2 | 6 | 2 | 0 | 1 | 0 |
| BRANCO | 0 | 1 | 1 | 0 | 0 | 2 | 0 | 0 | 0 |
| MULTIPLA | 1 | 0 | 0 | 0 | 1 | 1 | 0 | 1 | 0 |
| ILEGIVEL | 1 | 2 | 2 | 0 | 0 | 2 | 1 | 0 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 10 | 0 | 0 | 1 | 0 |
| BRANCO | 0 | 0 | 1 | 1 | 0 | 2 | 0 | 0 | 0 |
| MULTIPLA | 1 | 0 | 1 | 1 | 0 | 0 | 1 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 1 | 0 | 0 | 0 | 3 | 0 | 0 |
| ILEGIVEL | 1 | 1 | 2 | 1 | 0 | 0 | 0 | 3 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 4 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 4 | 1 | 0 | 0 | 1 | 0 | 0 | 0 |
| C | 0 | 0 | 5 | 1 | 1 | 4 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 3 | 3 | 4 | 0 | 0 | 0 |
| E | 0 | 1 | 1 | 2 | 5 | 1 | 0 | 1 | 0 |
| BRANCO | 0 | 0 | 1 | 1 | 0 | 2 | 0 | 0 | 0 |
| MULTIPLA | 1 | 0 | 1 | 0 | 1 | 1 | 0 | 0 | 0 |
| ILEGIVEL | 1 | 0 | 3 | 0 | 0 | 2 | 1 | 1 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 8 | 0 | 1 | 1 | 0 | 0 |
| E | 0 | 0 | 1 | 0 | 9 | 1 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 1 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 1 | 2 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| ILEGIVEL | 2 | 2 | 1 | 1 | 0 | 0 | 1 | 1 | 0 |

## Matriz de confusão — gemma-4-26b-a4b-it — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 0 | 0 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 0 | 2 | 0 |

## Matriz de confusão — gemma-4-26b-a4b-it — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 3 | 2 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| B | 1 | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 1 | 5 | 4 | 1 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 1 | 1 | 5 | 1 | 0 | 2 | 0 | 0 |
| E | 0 | 2 | 1 | 0 | 7 | 0 | 0 | 1 | 0 |
| BRANCO | 1 | 0 | 0 | 1 | 0 | 2 | 0 | 0 | 0 |
| MULTIPLA | 1 | 1 | 1 | 0 | 0 | 1 | 0 | 0 | 0 |
| ILEGIVEL | 3 | 3 | 1 | 0 | 0 | 0 | 0 | 1 | 0 |

## Matriz de confusão — gemma-4-26b-a4b-it — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 10 | 1 | 0 | 0 | 0 | 0 | 0 |
| D | 1 | 0 | 0 | 8 | 1 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 1 | 10 | 0 | 0 | 0 | 0 |
| BRANCO | 2 | 0 | 0 | 0 | 1 | 1 | 0 | 0 | 0 |
| MULTIPLA | 1 | 1 | 0 | 0 | 0 | 0 | 2 | 0 | 0 |
| ILEGIVEL | 2 | 2 | 1 | 1 | 1 | 0 | 0 | 1 | 0 |

## Matriz de confusão — gemma-4-31b-it — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 3 | 0 | 1 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 1 | 1 | 1 | 0 | 0 | 0 | 0 | 5 | 0 |

## Matriz de confusão — gemma-4-31b-it — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 2 | 2 | 0 | 0 | 0 | 0 | 1 | 0 | 1 |
| B | 0 | 4 | 1 | 0 | 0 | 1 | 0 | 0 | 0 |
| C | 0 | 1 | 4 | 1 | 1 | 1 | 0 | 0 | 3 |
| D | 0 | 0 | 0 | 6 | 1 | 0 | 1 | 0 | 2 |
| E | 0 | 0 | 2 | 0 | 6 | 2 | 0 | 0 | 1 |
| BRANCO | 0 | 0 | 0 | 1 | 0 | 2 | 0 | 0 | 1 |
| MULTIPLA | 1 | 1 | 0 | 0 | 0 | 1 | 0 | 0 | 1 |
| ILEGIVEL | 1 | 1 | 2 | 0 | 0 | 1 | 0 | 2 | 1 |

## Matriz de confusão — gemma-4-31b-it — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |
| B | 0 | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |
| C | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 | 1 |
| D | 0 | 0 | 0 | 8 | 0 | 0 | 0 | 0 | 2 |
| E | 0 | 0 | 0 | 0 | 9 | 0 | 0 | 0 | 2 |
| BRANCO | 1 | 0 | 0 | 0 | 0 | 1 | 0 | 1 | 1 |
| MULTIPLA | 1 | 0 | 0 | 0 | 0 | 0 | 2 | 0 | 1 |
| ILEGIVEL | 2 | 0 | 2 | 0 | 0 | 0 | 0 | 3 | 1 |

## Comparações pareadas (p ajustado por Holm)

| Nível | Modelo 1 | Modelo 2 | Métrica | Teste | Diferença | p | p Holm |
|---|---|---|---|---|---|---|---|
| boa | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | -0.017 | 0.7430 | 1.0000 |
| boa | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | -0.333 | 0.5000 | 1.0000 |
| boa | gemini-3.1-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.050 | 0.0310 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.017 | 0.7450 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | -0.333 | 0.5000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.033 | 0.5230 | 1.0000 |
| boa | gemma-4-26b-a4b-it | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemma-4-26b-a4b-it | gemma-4-31b-it | folha_ok | McNemar exato | -0.333 | 0.5000 | 1.0000 |
| boa | gemma-4-26b-a4b-it | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.050 | 0.0350 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.333 | 0.5000 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.050 | 0.2730 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.333 | 0.5000 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.083 | 0.0005 | 0.0270 |
| ruim | gemini-3.1-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.083 | 0.6730 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.033 | 0.5500 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | -0.333 | 0.5000 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.033 | 0.8610 | 1.0000 |
| ruim | gemma-4-26b-a4b-it | gemma-4-31b-it | ra_ok | McNemar exato | -0.333 | 0.5000 | 1.0000 |
| ruim | gemma-4-26b-a4b-it | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemma-4-26b-a4b-it | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.000 | 0.8360 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.067 | 0.1940 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.017 | 0.8130 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.033 | 0.5500 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.167 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | -0.050 | 0.4790 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.033 | 0.5200 | 1.0000 |
| pessima | gemma-4-26b-a4b-it | gemma-4-31b-it | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| pessima | gemma-4-26b-a4b-it | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemma-4-26b-a4b-it | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.017 | 0.7610 | 1.0000 |
