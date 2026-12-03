# Resultados

Prompt: `leitura_v2` · bootstrap B=2000 (reamostragem por gabarito)

## Disponibilidade da API

| Modelo | Requisições | 200 | 503 | 429 | Rede | Outros | Imagens concluídas |
|---|---|---|---|---|---|---|---|
| gemini-3.5-flash-lite | 18 | 18 | 0 | 0 | 0 | 0 | 18 |
| gemini-3.8-flash | 18 | 2 | 16 | 0 | 0 | 0 | 2 |
| gemma-4-26b-a4b-it | 54 | 18 | 32 | 0 | 4 | 0 | 18 |
| gemma-4-31b-it | 107 | 18 | 89 | 0 | 0 | 0 | 18 |

## Leitura (só imagens com resposta do modelo)

| Modelo | Nível | Folhas | Acurácia [IC95] | Ac. bal. | F1 macro | RA dígito | RA completo [IC95] | Folha 100% | JSON inválido | Revisão | Fila capta erros | Lat. p90 (ms) | Tokens in/out/think |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gemini-3.5-flash-lite | boa | 6 | 0.900 [0.850; 0.950] | 0.885 | 0.880 | 0.929 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 0.833 | 0.833 | 3574 | 1866/270/nan |
| gemini-3.5-flash-lite | ruim | 6 | 0.433 [0.317; 0.567] | 0.446 | 0.384 | 0.143 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 3328 | 1865/293/nan |
| gemini-3.5-flash-lite | pessima | 6 | 0.167 [0.067; 0.267] | 0.164 | 0.151 | 0.119 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 3216 | 1870/272/nan |
| gemini-3.8-flash | boa | 1 | 0.900 [0.900; 0.900] | 0.857 | 0.810 | 1.000 | 1.000 [1.000; 1.000] | 0.000 | 0.000 | 1.000 | 1.000 | 6432 | 1843/260/299 |
| gemini-3.8-flash | ruim | 1 | 0.900 [0.900; 0.900] | 0.857 | 0.810 | 0.143 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 96464 | 1859/268/1496 |
| gemma-4-26b-a4b-it | boa | 6 | 0.883 [0.850; 0.900] | 0.875 | 0.856 | 0.976 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 1.000 | 1.000 | 25692 | 1037/262/nan |
| gemma-4-26b-a4b-it | ruim | 6 | 0.483 [0.333; 0.633] | 0.445 | 0.402 | 0.214 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 72226 | 1037/260/nan |
| gemma-4-26b-a4b-it | pessima | 6 | 0.233 [0.133; 0.333] | 0.208 | 0.175 | 0.119 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 105154 | 1037/260/nan |
| gemma-4-31b-it | boa | 6 | 0.783 [0.467; 0.967] | 0.786 | 0.851 | 0.833 | 0.833 [0.500; 1.000] | 0.333 | 0.167 | 1.000 | 1.000 | 55032 | 1037/367/nan |
| gemma-4-31b-it | ruim | 6 | 0.600 [0.450; 0.750] | 0.575 | 0.551 | 0.405 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 56784 | 1037/367/nan |
| gemma-4-31b-it | pessima | 6 | 0.167 [0.067; 0.317] | 0.135 | 0.157 | 0.310 | 0.000 [0.000; 0.000] | 0.000 | 0.167 | 1.000 | 1.000 | 75864 | 1037/398/nan |

## Matriz de confusão — gemini-3.5-flash-lite — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 0 | 0 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 0 | 1 | 2 | 0 | 0 | 1 | 0 | 4 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 2 | 0 | 1 | 2 | 0 | 1 | 0 | 0 | 0 |
| B | 2 | 1 | 1 | 1 | 1 | 0 | 0 | 0 | 0 |
| C | 0 | 1 | 1 | 2 | 2 | 3 | 1 | 1 | 0 |
| D | 0 | 3 | 0 | 2 | 1 | 4 | 0 | 0 | 0 |
| E | 0 | 1 | 3 | 1 | 3 | 3 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 1 | 1 | 1 | 1 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 2 | 0 | 0 | 2 | 0 | 0 | 0 |
| ILEGIVEL | 1 | 0 | 3 | 1 | 2 | 1 | 0 | 0 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 5 | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 1 | 0 | 5 | 0 | 3 | 1 | 1 | 0 | 0 |
| D | 0 | 0 | 2 | 2 | 4 | 2 | 0 | 0 | 0 |
| E | 1 | 1 | 2 | 1 | 5 | 1 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 1 | 1 | 0 | 2 | 0 | 0 | 0 |
| MULTIPLA | 1 | 2 | 0 | 1 | 0 | 0 | 0 | 0 | 0 |
| ILEGIVEL | 3 | 1 | 2 | 0 | 0 | 0 | 1 | 1 | 0 |

## Matriz de confusão — gemini-3.8-flash — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 2 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 1 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| ILEGIVEL | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 0 | 0 |

## Matriz de confusão — gemini-3.8-flash — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 2 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 1 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| ILEGIVEL | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 0 | 0 |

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
| A | 3 | 1 | 1 | 1 | 0 | 0 | 0 | 0 | 0 |
| B | 1 | 2 | 2 | 1 | 0 | 0 | 0 | 0 | 0 |
| C | 2 | 3 | 4 | 1 | 1 | 0 | 0 | 0 | 0 |
| D | 2 | 2 | 2 | 1 | 2 | 1 | 0 | 0 | 0 |
| E | 0 | 1 | 4 | 1 | 4 | 0 | 0 | 1 | 0 |
| BRANCO | 0 | 1 | 1 | 2 | 0 | 0 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 1 | 1 | 1 | 1 | 0 | 0 | 0 |
| ILEGIVEL | 3 | 2 | 0 | 3 | 0 | 0 | 0 | 0 | 0 |

## Matriz de confusão — gemma-4-26b-a4b-it — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 4 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 5 | 1 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 7 | 1 | 2 | 0 | 0 | 1 | 0 |
| D | 0 | 0 | 2 | 5 | 1 | 0 | 2 | 0 | 0 |
| E | 1 | 1 | 1 | 2 | 6 | 0 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 0 | 2 | 1 | 0 | 0 | 0 | 0 |
| MULTIPLA | 1 | 2 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 2 | 0 | 0 | 0 | 1 | 0 |

## Matriz de confusão — gemma-4-31b-it — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 4 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 2 |
| B | 0 | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |
| C | 0 | 0 | 9 | 0 | 0 | 0 | 0 | 0 | 2 |
| D | 0 | 0 | 0 | 9 | 0 | 0 | 0 | 0 | 1 |
| E | 0 | 0 | 0 | 0 | 9 | 0 | 0 | 0 | 2 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 3 | 0 | 1 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 0 | 1 | 1 | 0 | 0 | 0 | 0 | 4 | 2 |

## Matriz de confusão — gemma-4-31b-it — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 1 | 3 | 0 | 1 | 0 | 0 | 0 | 0 | 1 |
| B | 0 | 1 | 1 | 1 | 0 | 1 | 1 | 1 | 0 |
| C | 0 | 1 | 2 | 3 | 1 | 1 | 0 | 0 | 3 |
| D | 1 | 0 | 0 | 2 | 0 | 4 | 0 | 1 | 2 |
| E | 0 | 0 | 2 | 1 | 4 | 1 | 0 | 2 | 1 |
| BRANCO | 0 | 0 | 2 | 1 | 0 | 0 | 0 | 0 | 1 |
| MULTIPLA | 1 | 2 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |
| ILEGIVEL | 1 | 0 | 2 | 1 | 0 | 3 | 0 | 0 | 1 |

## Matriz de confusão — gemma-4-31b-it — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 4 | 0 | 0 | 0 | 0 | 1 | 1 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 9 | 0 | 1 | 0 | 0 | 1 | 0 |
| D | 0 | 0 | 0 | 6 | 1 | 2 | 1 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 7 | 3 | 0 | 1 | 0 |
| BRANCO | 0 | 0 | 1 | 1 | 0 | 2 | 0 | 0 | 0 |
| MULTIPLA | 1 | 1 | 0 | 0 | 0 | 1 | 1 | 0 | 0 |
| ILEGIVEL | 2 | 0 | 2 | 1 | 0 | 1 | 1 | 1 | 0 |

## Comparações pareadas (p ajustado por Holm)

| Nível | Modelo 1 | Modelo 2 | Métrica | Teste | Diferença | p | p Holm |
|---|---|---|---|---|---|---|---|
| boa | gemini-3.5-flash-lite | gemini-3.8-flash | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemini-3.8-flash | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemini-3.8-flash | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.017 | 0.6470 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | -0.333 | 0.5000 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.117 | 0.6620 | 1.0000 |
| boa | gemini-3.8-flash | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.8-flash | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.8-flash | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.8-flash | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.8-flash | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemini-3.8-flash | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| boa | gemma-4-26b-a4b-it | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| boa | gemma-4-26b-a4b-it | gemma-4-31b-it | folha_ok | McNemar exato | -0.333 | 0.5000 | 1.0000 |
| boa | gemma-4-26b-a4b-it | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.100 | 0.6940 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemini-3.8-flash | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemini-3.8-flash | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemini-3.8-flash | acuracia_marcacao | bootstrap pareado | -0.300 | 0.0005 | 0.0225 |
| ruim | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | -0.050 | 0.3750 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.167 | 0.0190 | 0.7980 |
| ruim | gemini-3.8-flash | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.8-flash | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.8-flash | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.200 | 0.0005 | 0.0225 |
| ruim | gemini-3.8-flash | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.8-flash | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.8-flash | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.200 | 0.0005 | 0.0225 |
| ruim | gemma-4-26b-a4b-it | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemma-4-26b-a4b-it | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemma-4-26b-a4b-it | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.117 | 0.0270 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | -0.067 | 0.4680 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| pessima | gemma-4-26b-a4b-it | gemma-4-31b-it | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemma-4-26b-a4b-it | gemma-4-31b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemma-4-26b-a4b-it | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.067 | 0.2190 | 1.0000 |
