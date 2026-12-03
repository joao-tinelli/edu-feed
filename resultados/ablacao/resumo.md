# Resultados

Prompt: `leitura_v2` · bootstrap B=2000 (reamostragem por gabarito)

## Disponibilidade da API

| Modelo | Requisições | 200 | 503 | 429 | Rede | Outros | Imagens concluídas |
|---|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite | 142 | 72 | 67 | 0 | 3 | 0 | 72 |
| gemini-3.5-flash-lite | 72 | 72 | 0 | 0 | 0 | 0 | 72 |

## Leitura (só imagens com resposta do modelo)

| Modelo | Nível | Folhas | Acurácia [IC95] | Ac. bal. | F1 macro | RA dígito | RA completo [IC95] | Folha 100% | JSON inválido | Revisão | Fila capta erros | Lat. p90 (ms) | Tokens in/out/think |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite | a0_base | 6 | 0.867 [0.833; 0.900] | 0.859 | 0.832 | 0.976 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 0.667 | 0.667 | 24772 | 1862/305/nan |
| gemini-3.1-flash-lite | a1_geometria | 6 | 0.700 [0.567; 0.800] | 0.675 | 0.599 | 0.690 | 0.333 [0.000; 0.667] | 0.000 | 0.000 | 0.667 | 0.667 | 10583 | 1867/274/nan |
| gemini-3.1-flash-lite | a2_desfoque | 6 | 0.883 [0.850; 0.900] | 0.891 | 0.845 | 0.905 | 0.500 [0.167; 0.833] | 0.000 | 0.000 | 1.000 | 1.000 | 18070 | 1856/335/nan |
| gemini-3.1-flash-lite | a3_ruido_jpeg | 6 | 0.700 [0.417; 0.867] | 0.669 | 0.728 | 0.714 | 0.333 [0.000; 0.667] | 0.000 | 0.167 | 1.000 | 1.000 | 11124 | 1866/322/nan |
| gemini-3.1-flash-lite | a4_iluminacao | 6 | 0.883 [0.850; 0.900] | 0.891 | 0.845 | 0.976 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 1.000 | 1.000 | 12373 | 1882/326/nan |
| gemini-3.1-flash-lite | a5_resolucao | 6 | 0.867 [0.833; 0.900] | 0.844 | 0.829 | 0.976 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 0.667 | 0.667 | 21470 | 1869/288/nan |
| gemini-3.1-flash-lite | a6_ruim_sem_geometria | 6 | 0.833 [0.800; 0.867] | 0.836 | 0.782 | 0.643 | 0.167 [0.000; 0.500] | 0.000 | 0.000 | 0.833 | 0.833 | 15470 | 1856/300/nan |
| gemini-3.1-flash-lite | a7_ruim | 6 | 0.533 [0.417; 0.683] | 0.542 | 0.478 | 0.500 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 21787 | 1867/290/nan |
| gemini-3.1-flash-lite | r03_rotacao | 6 | 0.883 [0.850; 0.900] | 0.875 | 0.854 | 0.857 | 0.333 [0.000; 0.667] | 0.000 | 0.000 | 1.000 | 1.000 | 69939 | 1864/318/nan |
| gemini-3.1-flash-lite | r06_rotacao | 6 | 0.850 [0.817; 0.883] | 0.831 | 0.812 | 0.786 | 0.167 [0.000; 0.500] | 0.000 | 0.000 | 1.000 | 1.000 | 19768 | 1863/371/nan |
| gemini-3.1-flash-lite | r09_rotacao | 6 | 0.800 [0.733; 0.867] | 0.776 | 0.750 | 0.690 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 21034 | 1863/289/nan |
| gemini-3.1-flash-lite | r12_rotacao | 6 | 0.633 [0.500; 0.767] | 0.620 | 0.563 | 0.429 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 21839 | 1867/318/nan |
| gemini-3.5-flash-lite | a0_base | 6 | 0.883 [0.850; 0.900] | 0.875 | 0.851 | 0.905 | 0.500 [0.167; 0.833] | 0.000 | 0.000 | 0.833 | 0.833 | 4219 | 1862/331/nan |
| gemini-3.5-flash-lite | a1_geometria | 6 | 0.650 [0.450; 0.783] | 0.643 | 0.579 | 0.714 | 0.333 [0.000; 0.667] | 0.000 | 0.000 | 0.667 | 0.667 | 10238 | 1867/292/nan |
| gemini-3.5-flash-lite | a2_desfoque | 6 | 0.883 [0.850; 0.900] | 0.875 | 0.851 | 0.905 | 0.500 [0.167; 0.833] | 0.000 | 0.000 | 1.000 | 1.000 | 9351 | 1856/268/nan |
| gemini-3.5-flash-lite | a3_ruido_jpeg | 6 | 0.867 [0.833; 0.900] | 0.844 | 0.827 | 0.595 | 0.167 [0.000; 0.500] | 0.000 | 0.000 | 1.000 | 1.000 | 11050 | 1866/276/nan |
| gemini-3.5-flash-lite | a4_iluminacao | 6 | 0.867 [0.833; 0.900] | 0.844 | 0.830 | 0.976 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 0.833 | 0.833 | 7395 | 1882/291/nan |
| gemini-3.5-flash-lite | a5_resolucao | 6 | 0.833 [0.800; 0.867] | 0.781 | 0.763 | 0.976 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 0.667 | 0.667 | 8844 | 1869/314/nan |
| gemini-3.5-flash-lite | a6_ruim_sem_geometria | 6 | 0.850 [0.783; 0.900] | 0.839 | 0.795 | 0.571 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 21467 | 1856/291/nan |
| gemini-3.5-flash-lite | a7_ruim | 6 | 0.400 [0.233; 0.583] | 0.406 | 0.371 | 0.190 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 8894 | 1867/313/nan |
| gemini-3.5-flash-lite | r03_rotacao | 6 | 0.867 [0.833; 0.900] | 0.882 | 0.846 | 0.786 | 0.333 [0.000; 0.667] | 0.000 | 0.000 | 1.000 | 1.000 | 8802 | 1864/314/nan |
| gemini-3.5-flash-lite | r06_rotacao | 6 | 0.867 [0.817; 0.933] | 0.828 | 0.825 | 0.738 | 0.167 [0.000; 0.500] | 0.000 | 0.000 | 0.833 | 0.833 | 9747 | 1863/312/nan |
| gemini-3.5-flash-lite | r09_rotacao | 6 | 0.700 [0.533; 0.850] | 0.662 | 0.619 | 0.571 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 16568 | 1863/271/nan |
| gemini-3.5-flash-lite | r12_rotacao | 6 | 0.450 [0.333; 0.567] | 0.428 | 0.393 | 0.500 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 9400 | 1867/313/nan |

## Matriz de confusão — gemini-3.1-flash-lite — a0_base

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 1 | 0 | 0 | 0 | 3 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 3 | 1 | 0 | 0 | 0 | 1 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — a1_geometria

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 0 | 0 | 0 | 0 | 1 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 10 | 0 | 1 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 1 | 9 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 1 | 0 | 7 | 2 | 0 | 1 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 1 | 1 | 1 | 1 | 0 | 0 | 0 | 0 | 0 |
| ILEGIVEL | 3 | 2 | 1 | 0 | 1 | 0 | 0 | 1 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — a2_desfoque

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 1 | 1 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — a3_ruido_jpeg

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |
| B | 0 | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |
| C | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 | 1 |
| D | 0 | 0 | 0 | 8 | 0 | 0 | 0 | 0 | 2 |
| E | 0 | 0 | 1 | 0 | 8 | 0 | 0 | 0 | 2 |
| BRANCO | 0 | 0 | 0 | 1 | 0 | 2 | 0 | 0 | 1 |
| MULTIPLA | 0 | 0 | 1 | 0 | 0 | 0 | 2 | 0 | 1 |
| ILEGIVEL | 2 | 1 | 2 | 0 | 0 | 0 | 0 | 2 | 1 |

## Matriz de confusão — gemini-3.1-flash-lite — a4_iluminacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 1 | 1 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — a5_resolucao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 1 | 1 | 0 | 0 | 2 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — a6_ruim_sem_geometria

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 9 | 0 | 1 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 10 | 1 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 1 | 0 | 0 | 0 | 3 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 0 | 0 | 1 | 1 | 1 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — a7_ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 1 | 4 | 0 | 1 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 10 | 0 | 1 | 0 | 0 | 0 | 0 |
| D | 1 | 0 | 1 | 4 | 1 | 3 | 0 | 0 | 0 |
| E | 0 | 1 | 1 | 2 | 4 | 2 | 0 | 1 | 0 |
| BRANCO | 0 | 0 | 0 | 1 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 1 | 1 | 0 | 0 | 0 | 1 | 1 | 0 | 0 |
| ILEGIVEL | 1 | 1 | 3 | 1 | 0 | 2 | 0 | 0 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — r03_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 1 | 0 | 0 | 3 | 0 | 0 |
| ILEGIVEL | 2 | 0 | 2 | 1 | 0 | 1 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — r06_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 1 | 9 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 2 | 0 | 0 | 0 | 2 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 0 | 0 | 1 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — r09_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 2 | 8 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 10 | 1 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 1 | 2 | 0 | 0 | 1 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite — r12_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 0 | 0 | 0 | 0 | 1 | 0 | 0 | 0 |
| B | 0 | 5 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 2 | 5 | 2 | 1 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 2 | 6 | 3 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 1 | 1 | 1 | 0 | 1 | 0 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 1 | 0 | 0 | 1 | 1 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — a0_base

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 3 | 1 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 0 | 0 | 1 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — a1_geometria

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 5 | 0 | 0 | 1 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 9 | 0 | 0 | 1 | 0 | 1 | 0 |
| D | 0 | 0 | 1 | 7 | 0 | 2 | 0 | 0 | 0 |
| E | 0 | 1 | 2 | 0 | 6 | 2 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 1 | 2 | 1 | 0 | 0 | 0 | 0 | 0 |
| ILEGIVEL | 2 | 0 | 2 | 0 | 0 | 2 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — a2_desfoque

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 3 | 0 | 1 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 0 | 0 | 1 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — a3_ruido_jpeg

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 1 | 0 | 0 | 1 | 0 | 0 | 2 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — a4_iluminacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 0 | 0 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 0 | 1 | 0 | 0 | 0 | 0 | 3 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — a5_resolucao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 3 | 0 | 1 | 0 |
| MULTIPLA | 0 | 0 | 2 | 0 | 0 | 0 | 1 | 1 | 0 |
| ILEGIVEL | 2 | 0 | 2 | 0 | 0 | 2 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — a6_ruim_sem_geometria

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 1 | 0 | 3 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 0 | 0 | 1 | 1 | 1 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — a7_ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 4 | 1 | 0 | 1 | 0 | 0 | 0 | 0 | 0 |
| B | 1 | 3 | 0 | 1 | 1 | 0 | 0 | 0 | 0 |
| C | 1 | 0 | 8 | 0 | 2 | 0 | 0 | 0 | 0 |
| D | 1 | 0 | 2 | 3 | 1 | 2 | 1 | 0 | 0 |
| E | 1 | 1 | 2 | 2 | 2 | 1 | 1 | 1 | 0 |
| BRANCO | 0 | 0 | 1 | 1 | 0 | 2 | 0 | 0 | 0 |
| MULTIPLA | 0 | 1 | 0 | 0 | 1 | 1 | 1 | 0 | 0 |
| ILEGIVEL | 1 | 1 | 2 | 0 | 1 | 1 | 1 | 1 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — r03_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 9 | 0 | 0 | 0 | 1 | 0 |
| E | 0 | 0 | 0 | 0 | 10 | 1 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 2 | 0 | 2 | 0 | 0 | 2 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — r06_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 0 | 0 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 1 | 0 | 0 | 0 | 2 | 1 | 0 |
| ILEGIVEL | 2 | 0 | 2 | 0 | 0 | 1 | 0 | 3 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — r09_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 1 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 10 | 0 | 1 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 7 | 1 | 1 | 0 | 1 | 0 |
| E | 0 | 1 | 0 | 0 | 8 | 2 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 3 | 0 | 1 | 0 |
| MULTIPLA | 0 | 2 | 1 | 0 | 1 | 0 | 0 | 0 | 0 |
| ILEGIVEL | 1 | 1 | 2 | 1 | 0 | 0 | 0 | 3 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite — r12_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 5 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| C | 0 | 0 | 9 | 1 | 0 | 1 | 0 | 0 | 0 |
| D | 0 | 0 | 1 | 2 | 3 | 4 | 0 | 0 | 0 |
| E | 1 | 0 | 0 | 2 | 4 | 4 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 1 | 1 | 0 | 1 | 0 | 0 | 0 |
| MULTIPLA | 1 | 1 | 1 | 0 | 0 | 1 | 0 | 0 | 0 |
| ILEGIVEL | 4 | 0 | 2 | 0 | 0 | 0 | 1 | 1 | 0 |

## Comparações pareadas (p ajustado por Holm)

| Nível | Modelo 1 | Modelo 2 | Métrica | Teste | Diferença | p | p Holm |
|---|---|---|---|---|---|---|---|
| a0_base | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.333 | 0.5000 | 1.0000 |
| a0_base | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a0_base | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | -0.017 | 0.7870 | 1.0000 |
| a1_geometria | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a1_geometria | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a1_geometria | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.050 | 0.1730 | 1.0000 |
| a2_desfoque | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a2_desfoque | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a2_desfoque | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| a3_ruido_jpeg | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.167 | 1.0000 | 1.0000 |
| a3_ruido_jpeg | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a3_ruido_jpeg | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | -0.167 | 0.0370 | 1.0000 |
| a4_iluminacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a4_iluminacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a4_iluminacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.017 | 0.7790 | 1.0000 |
| a5_resolucao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a5_resolucao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a5_resolucao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.033 | 0.1690 | 1.0000 |
| a6_ruim_sem_geometria | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.167 | 1.0000 | 1.0000 |
| a6_ruim_sem_geometria | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a6_ruim_sem_geometria | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | -0.017 | 0.7890 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.133 | 0.0030 | 0.1080 |
| r03_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r03_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r03_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.017 | 0.7550 | 1.0000 |
| r06_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r06_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r06_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | -0.017 | 0.7600 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.100 | 0.1750 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite | gemini-3.5-flash-lite | acuracia_marcacao | bootstrap pareado | +0.183 | 0.0270 | 0.9450 |

## Ablação: diferença contra `a0_base` (mesmo modelo, pareado por gabarito)

| Modelo | Variante | Métrica | Referência | Variante | Diferença [IC95] | p |
|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite | a1_geometria | acuracia_marcacao | 0.867 | 0.700 | -0.167 [-0.317; -0.033] | 0.0010 |
| gemini-3.1-flash-lite | a1_geometria | ra_digito | 0.976 | 0.690 | -0.286 [-0.548; -0.071] | 0.0005 |
| gemini-3.1-flash-lite | a2_desfoque | acuracia_marcacao | 0.867 | 0.883 | +0.017 [+0.000; +0.050] | 0.7070 |
| gemini-3.1-flash-lite | a2_desfoque | ra_digito | 0.976 | 0.905 | -0.071 [-0.167; +0.000] | 0.1650 |
| gemini-3.1-flash-lite | a3_ruido_jpeg | acuracia_marcacao | 0.867 | 0.700 | -0.167 [-0.483; +0.033] | 0.2440 |
| gemini-3.1-flash-lite | a3_ruido_jpeg | ra_digito | 0.976 | 0.714 | -0.262 [-0.595; +0.000] | 0.0650 |
| gemini-3.1-flash-lite | a4_iluminacao | acuracia_marcacao | 0.867 | 0.883 | +0.017 [+0.000; +0.050] | 0.6630 |
| gemini-3.1-flash-lite | a4_iluminacao | ra_digito | 0.976 | 0.976 | +0.000 [-0.071; +0.071] | 1.0000 |
| gemini-3.1-flash-lite | a5_resolucao | acuracia_marcacao | 0.867 | 0.867 | +0.000 [-0.050; +0.050] | 1.0000 |
| gemini-3.1-flash-lite | a5_resolucao | ra_digito | 0.976 | 0.976 | +0.000 [-0.071; +0.071] | 1.0000 |
| gemini-3.1-flash-lite | a6_ruim_sem_geometria | acuracia_marcacao | 0.867 | 0.833 | -0.033 [-0.083; +0.033] | 0.4240 |
| gemini-3.1-flash-lite | a6_ruim_sem_geometria | ra_digito | 0.976 | 0.643 | -0.333 [-0.571; -0.119] | 0.0005 |
| gemini-3.1-flash-lite | a7_ruim | acuracia_marcacao | 0.867 | 0.533 | -0.333 [-0.467; -0.183] | 0.0005 |
| gemini-3.1-flash-lite | a7_ruim | ra_digito | 0.976 | 0.500 | -0.476 [-0.595; -0.357] | 0.0005 |
| gemini-3.1-flash-lite | r03_rotacao | acuracia_marcacao | 0.867 | 0.883 | +0.017 [-0.033; +0.067] | 0.7510 |
| gemini-3.1-flash-lite | r03_rotacao | ra_digito | 0.976 | 0.857 | -0.119 [-0.190; -0.048] | 0.0020 |
| gemini-3.1-flash-lite | r06_rotacao | acuracia_marcacao | 0.867 | 0.850 | -0.017 [-0.067; +0.033] | 0.7510 |
| gemini-3.1-flash-lite | r06_rotacao | ra_digito | 0.976 | 0.786 | -0.190 [-0.286; -0.095] | 0.0040 |
| gemini-3.1-flash-lite | r09_rotacao | acuracia_marcacao | 0.867 | 0.800 | -0.067 [-0.150; +0.017] | 0.1960 |
| gemini-3.1-flash-lite | r09_rotacao | ra_digito | 0.976 | 0.690 | -0.286 [-0.429; -0.119] | 0.0005 |
| gemini-3.1-flash-lite | r12_rotacao | acuracia_marcacao | 0.867 | 0.633 | -0.233 [-0.350; -0.083] | 0.0030 |
| gemini-3.1-flash-lite | r12_rotacao | ra_digito | 0.976 | 0.429 | -0.548 [-0.667; -0.405] | 0.0005 |
| gemini-3.5-flash-lite | a1_geometria | acuracia_marcacao | 0.883 | 0.650 | -0.233 [-0.417; -0.117] | 0.0005 |
| gemini-3.5-flash-lite | a1_geometria | ra_digito | 0.905 | 0.714 | -0.190 [-0.381; -0.048] | 0.0290 |
| gemini-3.5-flash-lite | a2_desfoque | acuracia_marcacao | 0.883 | 0.883 | +0.000 [-0.050; +0.050] | 1.0000 |
| gemini-3.5-flash-lite | a2_desfoque | ra_digito | 0.905 | 0.905 | +0.000 [-0.071; +0.071] | 1.0000 |
| gemini-3.5-flash-lite | a3_ruido_jpeg | acuracia_marcacao | 0.883 | 0.867 | -0.017 [-0.050; +0.000] | 0.7070 |
| gemini-3.5-flash-lite | a3_ruido_jpeg | ra_digito | 0.905 | 0.595 | -0.310 [-0.500; -0.119] | 0.0020 |
| gemini-3.5-flash-lite | a4_iluminacao | acuracia_marcacao | 0.883 | 0.867 | -0.017 [-0.067; +0.033] | 0.7720 |
| gemini-3.5-flash-lite | a4_iluminacao | ra_digito | 0.905 | 0.976 | +0.071 [-0.048; +0.190] | 0.2900 |
| gemini-3.5-flash-lite | a5_resolucao | acuracia_marcacao | 0.883 | 0.833 | -0.050 [-0.083; -0.017] | 0.0290 |
| gemini-3.5-flash-lite | a5_resolucao | ra_digito | 0.905 | 0.976 | +0.071 [-0.048; +0.190] | 0.3080 |
| gemini-3.5-flash-lite | a6_ruim_sem_geometria | acuracia_marcacao | 0.883 | 0.850 | -0.033 [-0.100; +0.000] | 0.6700 |
| gemini-3.5-flash-lite | a6_ruim_sem_geometria | ra_digito | 0.905 | 0.571 | -0.333 [-0.524; -0.119] | 0.0040 |
| gemini-3.5-flash-lite | a7_ruim | acuracia_marcacao | 0.883 | 0.400 | -0.483 [-0.650; -0.300] | 0.0005 |
| gemini-3.5-flash-lite | a7_ruim | ra_digito | 0.905 | 0.190 | -0.714 [-0.833; -0.571] | 0.0005 |
| gemini-3.5-flash-lite | r03_rotacao | acuracia_marcacao | 0.883 | 0.867 | -0.017 [-0.067; +0.033] | 0.7520 |
| gemini-3.5-flash-lite | r03_rotacao | ra_digito | 0.905 | 0.786 | -0.119 [-0.238; +0.000] | 0.0920 |
| gemini-3.5-flash-lite | r06_rotacao | acuracia_marcacao | 0.883 | 0.867 | -0.017 [-0.067; +0.033] | 0.7490 |
| gemini-3.5-flash-lite | r06_rotacao | ra_digito | 0.905 | 0.738 | -0.167 [-0.238; -0.095] | 0.0005 |
| gemini-3.5-flash-lite | r09_rotacao | acuracia_marcacao | 0.883 | 0.700 | -0.183 [-0.350; -0.017] | 0.0350 |
| gemini-3.5-flash-lite | r09_rotacao | ra_digito | 0.905 | 0.571 | -0.333 [-0.405; -0.238] | 0.0005 |
| gemini-3.5-flash-lite | r12_rotacao | acuracia_marcacao | 0.883 | 0.450 | -0.433 [-0.550; -0.333] | 0.0005 |
| gemini-3.5-flash-lite | r12_rotacao | ra_digito | 0.905 | 0.500 | -0.405 [-0.643; -0.143] | 0.0005 |
