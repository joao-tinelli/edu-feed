# Resultados

Prompt: `leitura_v2` · bootstrap B=2000 (reamostragem por gabarito)

## Disponibilidade da API

| Modelo | Requisições | 200 | 503 | 429 | Rede | Outros | Imagens concluídas |
|---|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite | 679 | 604 | 68 | 4 | 3 | 0 | 600 |
| gemini-3.5-flash-lite | 678 | 609 | 68 | 1 | 0 | 0 | 600 |
| gemma-4-26b-a4b-it | 987 | 600 | 385 | 0 | 2 | 0 | 600 |
| gemma-4-31b-it | 2230 | 600 | 1623 | 0 | 7 | 0 | 600 |

## Leitura (só imagens com resposta do modelo)

| Modelo | Nível | Folhas | Acurácia [IC95] | Ac. bal. | F1 macro | RA dígito | RA completo [IC95] | Folha 100% | JSON inválido | Revisão | Fila capta erros | Lat. p90 (ms) | Tokens in/out/think |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite | boa | 200 | 0.942 [0.927; 0.954] | 0.899 | 0.910 | 0.972 | 0.880 [0.835; 0.925] | 0.490 | 0.005 | 0.695 | 0.696 | 30229 | 1893/292/nan |
| gemini-3.1-flash-lite | ruim | 200 | 0.771 [0.744; 0.798] | 0.712 | 0.709 | 0.681 | 0.220 [0.165; 0.280] | 0.050 | 0.000 | 0.910 | 0.921 | 12543 | 1891/288/nan |
| gemini-3.1-flash-lite | pessima | 200 | 0.533 [0.496; 0.570] | 0.507 | 0.497 | 0.369 | 0.030 [0.010; 0.060] | 0.005 | 0.010 | 0.995 | 0.995 | 10415 | 1892/287/nan |
| gemini-3.5-flash-lite | boa | 200 | 0.935 [0.918; 0.949] | 0.898 | 0.910 | 0.934 | 0.740 [0.680; 0.800] | 0.395 | 0.005 | 0.770 | 0.802 | 9678 | 1893/295/nan |
| gemini-3.5-flash-lite | ruim | 200 | 0.760 [0.730; 0.789] | 0.718 | 0.722 | 0.561 | 0.115 [0.075; 0.160] | 0.025 | 0.010 | 0.920 | 0.928 | 10441 | 1891/293/nan |
| gemini-3.5-flash-lite | pessima | 200 | 0.489 [0.452; 0.527] | 0.461 | 0.461 | 0.288 | 0.025 [0.005; 0.050] | 0.005 | 0.025 | 0.995 | 0.995 | 11147 | 1892/296/nan |
| gemma-4-26b-a4b-it | boa | 200 | 0.912 [0.892; 0.930] | 0.853 | 0.875 | 0.943 | 0.825 [0.775; 0.875] | 0.385 | 0.015 | 0.745 | 0.740 | 9407 | 1064/261/nan |
| gemma-4-26b-a4b-it | ruim | 200 | 0.763 [0.739; 0.786] | 0.677 | 0.686 | 0.654 | 0.170 [0.120; 0.225] | 0.050 | 0.005 | 0.950 | 0.963 | 8781 | 1064/262/nan |
| gemma-4-26b-a4b-it | pessima | 200 | 0.611 [0.576; 0.646] | 0.564 | 0.566 | 0.417 | 0.020 [0.005; 0.040] | 0.015 | 0.015 | 0.990 | 0.995 | 8574 | 1064/262/nan |
| gemma-4-31b-it | boa | 200 | 0.944 [0.926; 0.958] | 0.906 | 0.921 | 0.985 | 0.975 [0.950; 0.995] | 0.600 | 0.010 | 0.760 | 0.762 | 65974 | 1064/362/nan |
| gemma-4-31b-it | ruim | 200 | 0.763 [0.728; 0.796] | 0.720 | 0.731 | 0.724 | 0.360 [0.295; 0.425] | 0.110 | 0.035 | 0.880 | 0.893 | 72173 | 1064/379/nan |
| gemma-4-31b-it | pessima | 200 | 0.595 [0.552; 0.638] | 0.578 | 0.581 | 0.543 | 0.135 [0.090; 0.180] | 0.035 | 0.050 | 0.970 | 0.974 | 64401 | 1064/372/nan |

## Matriz de confusão — gemini-3.1-flash-lite — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 331 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 229 | 0 | 0 | 0 | 1 | 0 | 0 | 2 |
| C | 0 | 0 | 317 | 0 | 0 | 0 | 0 | 0 | 1 |
| D | 0 | 0 | 2 | 250 | 0 | 0 | 0 | 0 | 2 |
| E | 0 | 0 | 0 | 0 | 463 | 0 | 0 | 0 | 2 |
| BRANCO | 2 | 1 | 4 | 0 | 0 | 112 | 0 | 0 | 1 |
| MULTIPLA | 4 | 5 | 9 | 1 | 2 | 0 | 117 | 0 | 2 |
| ILEGIVEL | 10 | 7 | 12 | 19 | 13 | 11 | 4 | 64 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 236 | 23 | 3 | 1 | 5 | 2 | 55 | 1 | 5 |
| B | 4 | 153 | 17 | 21 | 7 | 11 | 14 | 3 | 2 |
| C | 3 | 19 | 206 | 18 | 18 | 43 | 5 | 4 | 2 |
| D | 5 | 12 | 42 | 122 | 15 | 49 | 5 | 1 | 3 |
| E | 13 | 19 | 18 | 80 | 204 | 120 | 4 | 3 | 4 |
| BRANCO | 3 | 4 | 8 | 17 | 16 | 67 | 2 | 0 | 3 |
| MULTIPLA | 24 | 25 | 13 | 9 | 12 | 7 | 46 | 3 | 1 |
| ILEGIVEL | 7 | 5 | 14 | 21 | 21 | 33 | 7 | 32 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 309 | 0 | 2 | 1 | 4 | 7 | 8 | 0 | 0 |
| B | 1 | 212 | 7 | 1 | 6 | 3 | 1 | 1 | 0 |
| C | 5 | 2 | 287 | 5 | 9 | 8 | 2 | 0 | 0 |
| D | 3 | 4 | 27 | 183 | 16 | 18 | 2 | 1 | 0 |
| E | 8 | 9 | 8 | 32 | 364 | 42 | 1 | 1 | 0 |
| BRANCO | 7 | 4 | 5 | 11 | 11 | 81 | 1 | 0 | 0 |
| MULTIPLA | 13 | 15 | 21 | 14 | 8 | 3 | 66 | 0 | 0 |
| ILEGIVEL | 12 | 5 | 15 | 20 | 13 | 25 | 9 | 41 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 327 | 0 | 0 | 0 | 0 | 1 | 0 | 2 | 1 |
| B | 0 | 226 | 2 | 0 | 0 | 0 | 0 | 2 | 2 |
| C | 0 | 0 | 316 | 0 | 0 | 0 | 0 | 0 | 2 |
| D | 0 | 0 | 1 | 249 | 1 | 0 | 0 | 2 | 1 |
| E | 0 | 0 | 0 | 4 | 452 | 0 | 0 | 6 | 3 |
| BRANCO | 0 | 1 | 3 | 0 | 4 | 110 | 0 | 2 | 0 |
| MULTIPLA | 4 | 4 | 8 | 1 | 10 | 0 | 106 | 6 | 1 |
| ILEGIVEL | 7 | 5 | 13 | 11 | 9 | 9 | 2 | 84 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 235 | 25 | 11 | 13 | 24 | 2 | 6 | 6 | 9 |
| B | 1 | 123 | 34 | 15 | 22 | 20 | 2 | 4 | 11 |
| C | 5 | 4 | 163 | 52 | 25 | 53 | 4 | 4 | 8 |
| D | 6 | 8 | 18 | 127 | 21 | 56 | 2 | 7 | 9 |
| E | 6 | 11 | 26 | 72 | 202 | 130 | 3 | 8 | 7 |
| BRANCO | 1 | 4 | 8 | 18 | 17 | 64 | 2 | 3 | 3 |
| MULTIPLA | 23 | 21 | 24 | 16 | 19 | 10 | 22 | 4 | 1 |
| ILEGIVEL | 5 | 4 | 10 | 19 | 17 | 36 | 4 | 43 | 2 |

## Matriz de confusão — gemini-3.5-flash-lite — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 293 | 12 | 3 | 1 | 14 | 2 | 0 | 0 | 6 |
| B | 0 | 199 | 9 | 6 | 13 | 1 | 0 | 2 | 2 |
| C | 3 | 3 | 281 | 6 | 12 | 10 | 1 | 0 | 2 |
| D | 1 | 3 | 11 | 199 | 16 | 17 | 1 | 3 | 3 |
| E | 14 | 7 | 7 | 25 | 336 | 62 | 0 | 10 | 4 |
| BRANCO | 7 | 4 | 2 | 8 | 15 | 83 | 0 | 1 | 0 |
| MULTIPLA | 17 | 14 | 11 | 13 | 12 | 1 | 68 | 2 | 2 |
| ILEGIVEL | 7 | 3 | 12 | 16 | 10 | 26 | 4 | 61 | 1 |

## Matriz de confusão — gemma-4-26b-a4b-it — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 326 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 5 |
| B | 0 | 228 | 1 | 0 | 0 | 0 | 2 | 0 | 1 |
| C | 0 | 0 | 310 | 2 | 0 | 0 | 0 | 0 | 6 |
| D | 0 | 0 | 0 | 248 | 0 | 0 | 1 | 0 | 5 |
| E | 0 | 0 | 0 | 1 | 453 | 0 | 2 | 1 | 8 |
| BRANCO | 15 | 7 | 11 | 7 | 17 | 59 | 0 | 1 | 3 |
| MULTIPLA | 3 | 5 | 3 | 0 | 5 | 0 | 122 | 1 | 1 |
| ILEGIVEL | 6 | 6 | 12 | 15 | 12 | 7 | 2 | 79 | 1 |

## Matriz de confusão — gemma-4-26b-a4b-it — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 284 | 16 | 1 | 1 | 0 | 1 | 21 | 0 | 7 |
| B | 2 | 181 | 18 | 12 | 5 | 2 | 6 | 4 | 2 |
| C | 8 | 28 | 196 | 48 | 11 | 10 | 10 | 3 | 4 |
| D | 5 | 18 | 28 | 152 | 26 | 19 | 2 | 1 | 3 |
| E | 39 | 27 | 22 | 57 | 261 | 39 | 7 | 7 | 6 |
| BRANCO | 18 | 8 | 12 | 22 | 19 | 37 | 0 | 0 | 4 |
| MULTIPLA | 31 | 22 | 12 | 9 | 3 | 1 | 57 | 2 | 3 |
| ILEGIVEL | 9 | 8 | 12 | 20 | 16 | 20 | 1 | 53 | 1 |

## Matriz de confusão — gemma-4-26b-a4b-it — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 300 | 8 | 0 | 1 | 3 | 0 | 18 | 0 | 1 |
| B | 1 | 200 | 22 | 1 | 2 | 0 | 3 | 3 | 0 |
| C | 0 | 6 | 285 | 17 | 3 | 0 | 4 | 1 | 2 |
| D | 2 | 9 | 12 | 207 | 15 | 3 | 3 | 2 | 1 |
| E | 27 | 11 | 8 | 26 | 382 | 4 | 3 | 0 | 4 |
| BRANCO | 22 | 20 | 9 | 14 | 30 | 24 | 0 | 0 | 1 |
| MULTIPLA | 23 | 22 | 19 | 9 | 4 | 0 | 62 | 1 | 0 |
| ILEGIVEL | 12 | 5 | 12 | 20 | 18 | 5 | 1 | 66 | 1 |

## Matriz de confusão — gemma-4-31b-it — boa

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 330 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |
| B | 0 | 230 | 0 | 0 | 0 | 0 | 0 | 0 | 2 |
| C | 0 | 0 | 316 | 0 | 0 | 0 | 0 | 0 | 2 |
| D | 0 | 0 | 0 | 248 | 0 | 0 | 0 | 2 | 4 |
| E | 0 | 0 | 0 | 0 | 455 | 0 | 1 | 2 | 7 |
| BRANCO | 1 | 1 | 3 | 0 | 2 | 93 | 0 | 19 | 1 |
| MULTIPLA | 4 | 2 | 3 | 0 | 1 | 0 | 128 | 0 | 2 |
| ILEGIVEL | 6 | 7 | 8 | 10 | 14 | 5 | 2 | 87 | 1 |

## Matriz de confusão — gemma-4-31b-it — pessima

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 246 | 10 | 2 | 2 | 2 | 0 | 53 | 2 | 14 |
| B | 0 | 160 | 13 | 8 | 8 | 8 | 17 | 2 | 16 |
| C | 0 | 7 | 200 | 27 | 17 | 37 | 6 | 6 | 18 |
| D | 2 | 6 | 17 | 145 | 17 | 40 | 5 | 8 | 14 |
| E | 0 | 9 | 19 | 42 | 243 | 98 | 7 | 25 | 22 |
| BRANCO | 5 | 3 | 8 | 12 | 18 | 65 | 2 | 3 | 4 |
| MULTIPLA | 20 | 14 | 11 | 2 | 5 | 6 | 75 | 3 | 4 |
| ILEGIVEL | 5 | 2 | 11 | 20 | 17 | 19 | 3 | 55 | 8 |

## Matriz de confusão — gemma-4-31b-it — ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 265 | 9 | 2 | 2 | 10 | 3 | 28 | 3 | 9 |
| B | 1 | 205 | 1 | 1 | 7 | 0 | 11 | 1 | 5 |
| C | 2 | 1 | 282 | 3 | 9 | 5 | 2 | 1 | 13 |
| D | 4 | 2 | 4 | 205 | 8 | 17 | 2 | 1 | 11 |
| E | 12 | 4 | 4 | 18 | 353 | 42 | 1 | 14 | 17 |
| BRANCO | 3 | 4 | 5 | 8 | 19 | 70 | 0 | 8 | 3 |
| MULTIPLA | 9 | 21 | 13 | 9 | 8 | 2 | 71 | 0 | 7 |
| ILEGIVEL | 4 | 5 | 5 | 13 | 13 | 18 | 2 | 75 | 5 |

## Comparações pareadas (p ajustado por Holm)

| Nível | Modelo 1 | Modelo 2 | Métrica | Teste | Diferença | p | p Holm |
|---|---|---|---|---|---|---|---|
| boa | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.140 | 0.0003 | 0.0129 |
| boa | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.095 | 0.0163 | 0.4904 |
| boa | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.007 | 0.4250 | 1.0000 |
| boa | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.055 | 0.1608 | 1.0000 |
| boa | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.105 | 0.0154 | 0.4784 |
| boa | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.029 | 0.0070 | 0.2380 |
| boa | gemini-3.1-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | -0.095 | 0.0002 | 0.0067 |
| boa | gemini-3.1-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | -0.110 | 0.0038 | 0.1343 |
| boa | gemini-3.1-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.002 | 0.7910 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | -0.085 | 0.0464 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.010 | 0.9050 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.022 | 0.0480 | 1.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | -0.235 | 0.0000 | 0.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | -0.205 | 0.0000 | 0.0000 |
| boa | gemini-3.5-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.009 | 0.2430 | 1.0000 |
| boa | gemma-4-26b-a4b-it | gemma-4-31b-it | ra_ok | McNemar exato | -0.150 | 0.0000 | 0.0000 |
| boa | gemma-4-26b-a4b-it | gemma-4-31b-it | folha_ok | McNemar exato | -0.215 | 0.0000 | 0.0000 |
| boa | gemma-4-26b-a4b-it | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.031 | 0.0090 | 0.2880 |
| ruim | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.105 | 0.0005 | 0.0205 |
| ruim | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.025 | 0.2266 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.011 | 0.3130 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.050 | 0.1839 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | +0.008 | 0.5080 | 1.0000 |
| ruim | gemini-3.1-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | -0.140 | 0.0001 | 0.0028 |
| ruim | gemini-3.1-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | -0.060 | 0.0075 | 0.2487 |
| ruim | gemini-3.1-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.008 | 0.6630 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | -0.055 | 0.0801 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | -0.025 | 0.2668 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | -0.003 | 0.8510 | 1.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | -0.245 | 0.0000 | 0.0000 |
| ruim | gemini-3.5-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | -0.085 | 0.0001 | 0.0034 |
| ruim | gemini-3.5-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.003 | 0.8480 | 1.0000 |
| ruim | gemma-4-26b-a4b-it | gemma-4-31b-it | ra_ok | McNemar exato | -0.190 | 0.0000 | 0.0000 |
| ruim | gemma-4-26b-a4b-it | gemma-4-31b-it | folha_ok | McNemar exato | -0.060 | 0.0169 | 0.4904 |
| ruim | gemma-4-26b-a4b-it | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.000 | 0.9750 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.005 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.043 | 0.0010 | 0.0370 |
| pessima | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.010 | 0.7266 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | -0.010 | 0.5000 | 1.0000 |
| pessima | gemini-3.1-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | -0.078 | 0.0005 | 0.0205 |
| pessima | gemini-3.1-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | -0.105 | 0.0000 | 0.0023 |
| pessima | gemini-3.1-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | -0.030 | 0.0312 | 0.8750 |
| pessima | gemini-3.1-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.061 | 0.0010 | 0.0370 |
| pessima | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | ra_ok | McNemar exato | +0.005 | 1.0000 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | folha_ok | McNemar exato | -0.010 | 0.5000 | 1.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-26b-a4b-it | acuracia_marcacao | bootstrap pareado | -0.121 | 0.0005 | 0.0205 |
| pessima | gemini-3.5-flash-lite | gemma-4-31b-it | ra_ok | McNemar exato | -0.110 | 0.0000 | 0.0000 |
| pessima | gemini-3.5-flash-lite | gemma-4-31b-it | folha_ok | McNemar exato | -0.030 | 0.0312 | 0.8750 |
| pessima | gemini-3.5-flash-lite | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | -0.105 | 0.0005 | 0.0205 |
| pessima | gemma-4-26b-a4b-it | gemma-4-31b-it | ra_ok | McNemar exato | -0.115 | 0.0000 | 0.0001 |
| pessima | gemma-4-26b-a4b-it | gemma-4-31b-it | folha_ok | McNemar exato | -0.020 | 0.2891 | 1.0000 |
| pessima | gemma-4-26b-a4b-it | gemma-4-31b-it | acuracia_marcacao | bootstrap pareado | +0.016 | 0.3300 | 1.0000 |
