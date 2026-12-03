# Resultados

Prompt: `leitura_v2, leitura_v3` · bootstrap B=2000 (reamostragem por gabarito)

## Disponibilidade da API

| Modelo | Requisições | 200 | 503 | 429 | Rede | Outros | Imagens concluídas |
|---|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite@leitura_v2 | 18 | 18 | 0 | 0 | 0 | 0 | 18 |
| gemini-3.5-flash-lite@leitura_v2 | 19 | 18 | 0 | 1 | 0 | 0 | 18 |
| gemini-3.1-flash-lite@leitura_v3 | 18 | 18 | 0 | 0 | 0 | 0 | 18 |
| gemini-3.5-flash-lite@leitura_v3 | 18 | 18 | 0 | 0 | 0 | 0 | 18 |

## Leitura (só imagens com resposta do modelo)

| Modelo | Nível | Folhas | Acurácia [IC95] | Ac. bal. | F1 macro | RA dígito | RA completo [IC95] | Folha 100% | JSON inválido | Revisão | Fila capta erros | Lat. p90 (ms) | Tokens in/out/think |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite@leitura_v2 | boa | 6 | 0.883 [0.850; 0.900] | 0.894 | 0.870 | 0.976 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 0.833 | 0.833 | 3650 | 1893/329/nan |
| gemini-3.1-flash-lite@leitura_v2 | ruim | 6 | 0.800 [0.750; 0.850] | 0.739 | 0.728 | 0.786 | 0.333 [0.000; 0.667] | 0.000 | 0.000 | 0.667 | 0.667 | 2178 | 1895/273/nan |
| gemini-3.1-flash-lite@leitura_v2 | pessima | 6 | 0.467 [0.250; 0.700] | 0.449 | 0.409 | 0.500 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 2287 | 1900/287/nan |
| gemini-3.1-flash-lite@leitura_v3 | boa | 6 | 0.900 [0.900; 0.900] | 0.906 | 0.881 | 0.952 | 0.667 [0.333; 1.000] | 0.000 | 0.000 | 1.000 | 1.000 | 2983 | 2095/303/nan |
| gemini-3.1-flash-lite@leitura_v3 | ruim | 6 | 0.750 [0.667; 0.817] | 0.664 | 0.622 | 0.762 | 0.333 [0.000; 0.667] | 0.000 | 0.000 | 0.667 | 0.667 | 6525 | 2097/263/nan |
| gemini-3.1-flash-lite@leitura_v3 | pessima | 6 | 0.433 [0.217; 0.667] | 0.416 | 0.361 | 0.405 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 2379 | 2102/271/nan |
| gemini-3.5-flash-lite@leitura_v2 | boa | 6 | 0.900 [0.850; 0.950] | 0.891 | 0.885 | 0.976 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 0.667 | 0.667 | 3020 | 1893/287/nan |
| gemini-3.5-flash-lite@leitura_v2 | ruim | 6 | 0.750 [0.717; 0.783] | 0.718 | 0.668 | 0.476 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 2562 | 1895/272/nan |
| gemini-3.5-flash-lite@leitura_v2 | pessima | 6 | 0.400 [0.217; 0.617] | 0.396 | 0.370 | 0.429 | 0.167 [0.000; 0.500] | 0.000 | 0.000 | 0.833 | 0.833 | 2200 | 1900/296/nan |
| gemini-3.5-flash-lite@leitura_v3 | boa | 6 | 0.867 [0.817; 0.933] | 0.847 | 0.847 | 0.857 | 0.333 [0.000; 0.667] | 0.000 | 0.000 | 1.000 | 1.000 | 2506 | 2095/312/nan |
| gemini-3.5-flash-lite@leitura_v3 | ruim | 6 | 0.750 [0.683; 0.800] | 0.716 | 0.715 | 0.405 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 1814 | 2097/271/nan |
| gemini-3.5-flash-lite@leitura_v3 | pessima | 6 | 0.400 [0.167; 0.633] | 0.403 | 0.347 | 0.405 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 2167 | 2102/300/nan |

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — boa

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — pessima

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — ruim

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v3 — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v3 — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 3 | 2 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| B | 0 | 5 | 0 | 0 | 1 | 0 | 0 | 0 | 0 |
| C | 0 | 1 | 7 | 1 | 0 | 2 | 0 | 0 | 0 |
| D | 0 | 1 | 0 | 4 | 2 | 3 | 0 | 0 | 0 |
| E | 0 | 0 | 1 | 3 | 5 | 1 | 0 | 1 | 0 |
| BRANCO | 0 | 0 | 2 | 0 | 0 | 2 | 0 | 0 | 0 |
| MULTIPLA | 1 | 1 | 0 | 0 | 1 | 1 | 0 | 0 | 0 |
| ILEGIVEL | 2 | 3 | 2 | 0 | 0 | 0 | 1 | 0 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v3 — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 1 | 9 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 10 | 0 | 0 | 1 | 0 |
| BRANCO | 0 | 0 | 3 | 1 | 0 | 0 | 0 | 0 | 0 |
| MULTIPLA | 1 | 0 | 1 | 1 | 0 | 0 | 1 | 0 | 0 |
| ILEGIVEL | 2 | 2 | 1 | 1 | 0 | 0 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — boa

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — pessima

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — ruim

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v3 — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 9 | 0 | 0 | 0 | 1 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 0 | 0 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 1 | 0 | 0 | 0 | 3 | 0 | 0 |
| ILEGIVEL | 1 | 1 | 2 | 1 | 0 | 0 | 0 | 3 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v3 — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 3 | 2 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| B | 1 | 4 | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 1 | 0 | 6 | 0 | 1 | 3 | 0 | 0 | 0 |
| D | 0 | 0 | 1 | 4 | 2 | 2 | 1 | 0 | 0 |
| E | 0 | 2 | 1 | 3 | 4 | 0 | 0 | 1 | 0 |
| BRANCO | 0 | 0 | 1 | 0 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 1 | 0 | 1 | 0 | 1 | 1 | 0 | 0 | 0 |
| ILEGIVEL | 1 | 0 | 2 | 2 | 0 | 2 | 1 | 0 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v3 — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 5 | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 1 | 7 | 1 | 0 | 1 | 0 | 0 |
| E | 1 | 1 | 0 | 0 | 9 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 2 | 0 | 2 | 0 | 0 | 0 |
| MULTIPLA | 1 | 0 | 1 | 0 | 0 | 0 | 2 | 0 | 0 |
| ILEGIVEL | 1 | 0 | 2 | 1 | 0 | 0 | 1 | 3 | 0 |

## Comparações pareadas (p ajustado por Holm)

| Nível | Modelo 1 | Modelo 2 | Métrica | Teste | Diferença | p | p Holm |
|---|---|---|---|---|---|---|---|
| boa | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.167 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | -0.017 | 0.6840 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | -0.017 | 0.7480 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.500 | 0.3750 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.017 | 0.7820 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.333 | 0.6250 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.033 | 0.4050 | 1.0000 |
| boa | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.500 | 0.2500 | 1.0000 |
| boa | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.033 | 0.1720 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.050 | 0.3110 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.333 | 0.5000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.050 | 0.2830 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.333 | 0.5000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.050 | 0.1870 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.333 | 0.5000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.333 | 0.5000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.033 | 0.1930 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.067 | 0.2010 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.067 | 0.1260 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.033 | 0.6950 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.033 | 0.5490 | 1.0000 |
| pessima | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.167 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | -0.000 | 1.0000 | 1.0000 |
