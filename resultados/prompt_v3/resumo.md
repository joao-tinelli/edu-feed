# Resultados

Prompt: `leitura_v2, leitura_v3` · bootstrap B=2000 (reamostragem por gabarito)

## Disponibilidade da API

| Modelo | Requisições | 200 | 503 | 429 | Rede | Outros | Imagens concluídas |
|---|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite@leitura_v2 | 142 | 72 | 67 | 0 | 3 | 0 | 72 |
| gemini-3.5-flash-lite@leitura_v2 | 72 | 72 | 0 | 0 | 0 | 0 | 72 |
| gemini-3.1-flash-lite@leitura_v3 | 24 | 24 | 0 | 0 | 0 | 0 | 24 |
| gemini-3.5-flash-lite@leitura_v3 | 24 | 24 | 0 | 0 | 0 | 0 | 24 |

## Leitura (só imagens com resposta do modelo)

| Modelo | Nível | Folhas | Acurácia [IC95] | Ac. bal. | F1 macro | RA dígito | RA completo [IC95] | Folha 100% | JSON inválido | Revisão | Fila capta erros | Lat. p90 (ms) | Tokens in/out/think |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite@leitura_v2 | a0_base | 6 | 0.867 [0.833; 0.900] | 0.859 | 0.832 | 0.143 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 24772 | 1862/305/nan |
| gemini-3.1-flash-lite@leitura_v2 | a1_geometria | 6 | 0.700 [0.567; 0.800] | 0.675 | 0.599 | 0.071 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 10583 | 1867/274/nan |
| gemini-3.1-flash-lite@leitura_v2 | a2_desfoque | 6 | 0.883 [0.850; 0.900] | 0.891 | 0.845 | 0.071 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 18070 | 1856/335/nan |
| gemini-3.1-flash-lite@leitura_v2 | a3_ruido_jpeg | 6 | 0.700 [0.417; 0.867] | 0.669 | 0.728 | 0.071 | 0.000 [0.000; 0.000] | 0.000 | 0.167 | 1.000 | 1.000 | 11124 | 1866/322/nan |
| gemini-3.1-flash-lite@leitura_v2 | a4_iluminacao | 6 | 0.883 [0.850; 0.900] | 0.891 | 0.845 | 0.143 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 12373 | 1882/326/nan |
| gemini-3.1-flash-lite@leitura_v2 | a5_resolucao | 6 | 0.867 [0.833; 0.900] | 0.844 | 0.829 | 0.143 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 21470 | 1869/288/nan |
| gemini-3.1-flash-lite@leitura_v2 | a6_ruim_sem_geometria | 6 | 0.833 [0.800; 0.867] | 0.836 | 0.782 | 0.214 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 15470 | 1856/300/nan |
| gemini-3.1-flash-lite@leitura_v2 | a7_ruim | 6 | 0.533 [0.417; 0.683] | 0.542 | 0.478 | 0.095 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 21787 | 1867/290/nan |
| gemini-3.1-flash-lite@leitura_v2 | r03_rotacao | 6 | 0.883 [0.850; 0.900] | 0.875 | 0.854 | 0.119 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 69939 | 1864/318/nan |
| gemini-3.1-flash-lite@leitura_v2 | r06_rotacao | 6 | 0.850 [0.817; 0.883] | 0.831 | 0.812 | 0.119 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 19768 | 1863/371/nan |
| gemini-3.1-flash-lite@leitura_v2 | r09_rotacao | 6 | 0.800 [0.733; 0.867] | 0.776 | 0.750 | 0.095 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 21034 | 1863/289/nan |
| gemini-3.1-flash-lite@leitura_v2 | r12_rotacao | 6 | 0.633 [0.500; 0.767] | 0.620 | 0.563 | 0.167 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 21839 | 1867/318/nan |
| gemini-3.1-flash-lite@leitura_v3 | a0_base | 6 | 0.867 [0.833; 0.900] | 0.859 | 0.820 | 1.000 | 1.000 [1.000; 1.000] | 0.000 | 0.000 | 0.833 | 0.833 | 27000 | 2091/270/nan |
| gemini-3.1-flash-lite@leitura_v3 | a7_ruim | 6 | 0.750 [0.683; 0.817] | 0.723 | 0.704 | 0.548 | 0.167 [0.000; 0.500] | 0.000 | 0.000 | 1.000 | 1.000 | 2796 | 2100/270/nan |
| gemini-3.1-flash-lite@leitura_v3 | r09_rotacao | 6 | 0.717 [0.433; 0.883] | 0.680 | 0.727 | 0.357 | 0.000 [0.000; 0.000] | 0.000 | 0.167 | 1.000 | 1.000 | 3252 | 2092/290/nan |
| gemini-3.1-flash-lite@leitura_v3 | r12_rotacao | 6 | 0.617 [0.533; 0.700] | 0.605 | 0.545 | 0.476 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 4164 | 2096/263/nan |
| gemini-3.5-flash-lite@leitura_v2 | a0_base | 6 | 0.883 [0.850; 0.900] | 0.875 | 0.851 | 0.119 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 4219 | 1862/331/nan |
| gemini-3.5-flash-lite@leitura_v2 | a1_geometria | 6 | 0.650 [0.467; 0.783] | 0.643 | 0.579 | 0.167 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 10238 | 1867/292/nan |
| gemini-3.5-flash-lite@leitura_v2 | a2_desfoque | 6 | 0.883 [0.850; 0.900] | 0.875 | 0.851 | 0.119 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 9351 | 1856/268/nan |
| gemini-3.5-flash-lite@leitura_v2 | a3_ruido_jpeg | 6 | 0.867 [0.833; 0.900] | 0.844 | 0.827 | 0.190 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 11050 | 1866/276/nan |
| gemini-3.5-flash-lite@leitura_v2 | a4_iluminacao | 6 | 0.867 [0.833; 0.900] | 0.844 | 0.830 | 0.167 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 7395 | 1882/291/nan |
| gemini-3.5-flash-lite@leitura_v2 | a5_resolucao | 6 | 0.833 [0.800; 0.867] | 0.781 | 0.763 | 0.143 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 8844 | 1869/314/nan |
| gemini-3.5-flash-lite@leitura_v2 | a6_ruim_sem_geometria | 6 | 0.850 [0.783; 0.900] | 0.839 | 0.795 | 0.143 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 21467 | 1856/291/nan |
| gemini-3.5-flash-lite@leitura_v2 | a7_ruim | 6 | 0.400 [0.217; 0.583] | 0.406 | 0.371 | 0.048 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 8894 | 1867/313/nan |
| gemini-3.5-flash-lite@leitura_v2 | r03_rotacao | 6 | 0.867 [0.833; 0.900] | 0.882 | 0.846 | 0.119 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 8802 | 1864/314/nan |
| gemini-3.5-flash-lite@leitura_v2 | r06_rotacao | 6 | 0.867 [0.817; 0.933] | 0.828 | 0.825 | 0.167 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 9747 | 1863/312/nan |
| gemini-3.5-flash-lite@leitura_v2 | r09_rotacao | 6 | 0.700 [0.550; 0.850] | 0.662 | 0.619 | 0.143 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 16568 | 1863/271/nan |
| gemini-3.5-flash-lite@leitura_v2 | r12_rotacao | 6 | 0.450 [0.317; 0.567] | 0.428 | 0.393 | 0.071 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 9400 | 1867/313/nan |
| gemini-3.5-flash-lite@leitura_v3 | a0_base | 6 | 0.817 [0.767; 0.867] | 0.798 | 0.786 | 0.952 | 0.833 [0.500; 1.000] | 0.000 | 0.000 | 0.667 | 0.667 | 3226 | 2091/291/nan |
| gemini-3.5-flash-lite@leitura_v3 | a7_ruim | 6 | 0.717 [0.616; 0.817] | 0.709 | 0.663 | 0.690 | 0.333 [0.000; 0.667] | 0.000 | 0.000 | 1.000 | 1.000 | 2572 | 2100/272/nan |
| gemini-3.5-flash-lite@leitura_v3 | r09_rotacao | 6 | 0.667 [0.450; 0.834] | 0.636 | 0.619 | 0.286 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 3303 | 2092/293/nan |
| gemini-3.5-flash-lite@leitura_v3 | r12_rotacao | 6 | 0.483 [0.350; 0.583] | 0.475 | 0.447 | 0.310 | 0.000 [0.000; 0.000] | 0.000 | 0.000 | 1.000 | 1.000 | 3146 | 2096/272/nan |

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — a0_base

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — a1_geometria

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — a2_desfoque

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — a3_ruido_jpeg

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — a4_iluminacao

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — a5_resolucao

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — a6_ruim_sem_geometria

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — a7_ruim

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — r03_rotacao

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — r06_rotacao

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — r09_rotacao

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v2 — r12_rotacao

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

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v3 — a0_base

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 0 | 0 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 0 | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 1 | 0 | 0 | 1 | 1 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v3 — a7_ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 9 | 1 | 0 | 0 | 0 | 0 |
| E | 2 | 0 | 1 | 1 | 7 | 0 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 0 | 0 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 1 | 1 | 1 | 0 | 0 | 0 | 1 | 0 | 0 |
| ILEGIVEL | 3 | 1 | 2 | 0 | 0 | 0 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v3 — r09_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |
| B | 0 | 5 | 0 | 0 | 0 | 0 | 0 | 0 | 1 |
| C | 0 | 0 | 10 | 0 | 0 | 0 | 0 | 0 | 1 |
| D | 0 | 0 | 0 | 8 | 0 | 0 | 0 | 0 | 2 |
| E | 0 | 0 | 0 | 0 | 9 | 0 | 0 | 0 | 2 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 3 | 0 | 0 | 1 |
| MULTIPLA | 0 | 1 | 1 | 0 | 0 | 0 | 1 | 0 | 1 |
| ILEGIVEL | 2 | 1 | 2 | 0 | 0 | 0 | 0 | 2 | 1 |

## Matriz de confusão — gemini-3.1-flash-lite@leitura_v3 — r12_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 5 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| C | 0 | 0 | 10 | 0 | 1 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 1 | 5 | 2 | 2 | 0 | 0 | 0 |
| E | 0 | 0 | 1 | 1 | 7 | 2 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 1 | 1 | 1 | 0 | 1 | 0 | 0 | 0 |
| ILEGIVEL | 2 | 0 | 3 | 0 | 0 | 1 | 1 | 1 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — a0_base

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — a1_geometria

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — a2_desfoque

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — a3_ruido_jpeg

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — a4_iluminacao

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — a5_resolucao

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — a6_ruim_sem_geometria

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — a7_ruim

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — r03_rotacao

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — r06_rotacao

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — r09_rotacao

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v2 — r12_rotacao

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

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v3 — a0_base

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 5 | 0 | 0 | 0 | 0 | 0 | 1 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 8 | 0 | 0 | 0 | 2 | 0 |
| E | 0 | 0 | 0 | 0 | 11 | 0 | 0 | 0 | 0 |
| BRANCO | 1 | 0 | 0 | 0 | 0 | 3 | 0 | 0 | 0 |
| MULTIPLA | 0 | 1 | 0 | 0 | 0 | 0 | 3 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 2 | 0 | 0 | 1 | 0 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v3 — a7_ruim

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 1 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 11 | 0 | 0 | 0 | 0 | 0 | 0 |
| D | 1 | 0 | 0 | 7 | 2 | 0 | 0 | 0 | 0 |
| E | 0 | 1 | 1 | 1 | 7 | 1 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 0 | 0 | 4 | 0 | 0 | 0 |
| MULTIPLA | 0 | 2 | 0 | 1 | 0 | 0 | 1 | 0 | 0 |
| ILEGIVEL | 2 | 1 | 1 | 0 | 0 | 1 | 1 | 2 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v3 — r09_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 6 | 0 | 0 | 0 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 5 | 0 | 0 | 1 | 0 | 0 | 0 | 0 |
| C | 0 | 0 | 10 | 1 | 0 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 0 | 4 | 1 | 4 | 1 | 0 | 0 |
| E | 0 | 0 | 0 | 1 | 9 | 1 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 1 | 0 | 2 | 0 | 1 | 0 |
| MULTIPLA | 0 | 2 | 0 | 0 | 1 | 0 | 1 | 0 | 0 |
| ILEGIVEL | 1 | 0 | 2 | 1 | 0 | 1 | 0 | 3 | 0 |

## Matriz de confusão — gemini-3.5-flash-lite@leitura_v3 — r12_rotacao

| real \ lido | A | B | C | D | E | BRANCO | MULTIPLA | ILEGIVEL | SEM_LEITURA |
|---|---|---|---|---|---|---|---|---|---|
| A | 5 | 0 | 0 | 1 | 0 | 0 | 0 | 0 | 0 |
| B | 0 | 5 | 0 | 0 | 0 | 0 | 1 | 0 | 0 |
| C | 0 | 0 | 9 | 1 | 1 | 0 | 0 | 0 | 0 |
| D | 0 | 0 | 1 | 2 | 3 | 4 | 0 | 0 | 0 |
| E | 0 | 0 | 1 | 3 | 4 | 3 | 0 | 0 | 0 |
| BRANCO | 0 | 0 | 0 | 1 | 0 | 2 | 0 | 1 | 0 |
| MULTIPLA | 1 | 1 | 1 | 0 | 0 | 1 | 0 | 0 | 0 |
| ILEGIVEL | 1 | 0 | 2 | 0 | 0 | 2 | 1 | 2 | 0 |

## Comparações pareadas (p ajustado por Holm)

| Nível | Modelo 1 | Modelo 2 | Métrica | Teste | Diferença | p | p Holm |
|---|---|---|---|---|---|---|---|
| a0_base | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | ra_ok | McNemar exato | -1.000 | 0.0312 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | -0.017 | 0.7760 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | -0.833 | 0.0625 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.050 | 0.2890 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +1.000 | 0.0312 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | -0.017 | 0.7630 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.167 | 1.0000 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a0_base | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.050 | 0.2860 | 1.0000 |
| a0_base | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | -0.833 | 0.0625 | 1.0000 |
| a0_base | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a0_base | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.067 | 0.0010 | 0.0940 |
| a1_geometria | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a1_geometria | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a1_geometria | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.050 | 0.1970 | 1.0000 |
| a2_desfoque | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a2_desfoque | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a2_desfoque | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.000 | 1.0000 | 1.0000 |
| a3_ruido_jpeg | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a3_ruido_jpeg | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a3_ruido_jpeg | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | -0.167 | 0.0390 | 1.0000 |
| a4_iluminacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a4_iluminacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a4_iluminacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.017 | 0.7400 | 1.0000 |
| a5_resolucao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a5_resolucao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a5_resolucao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.033 | 0.1920 | 1.0000 |
| a6_ruim_sem_geometria | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a6_ruim_sem_geometria | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a6_ruim_sem_geometria | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | -0.017 | 0.8230 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | -0.217 | 0.0090 | 0.8280 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.133 | 0.0040 | 0.3720 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | -0.333 | 0.5000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | -0.183 | 0.0200 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.167 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.350 | 0.0005 | 0.0480 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | -0.167 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.033 | 0.3820 | 1.0000 |
| a7_ruim | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | -0.333 | 0.5000 | 1.0000 |
| a7_ruim | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| a7_ruim | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | -0.317 | 0.0005 | 0.0480 |
| r03_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r03_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r03_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.017 | 0.7820 | 1.0000 |
| r06_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r06_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r06_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | -0.017 | 0.7460 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.083 | 0.6260 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.100 | 0.2010 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.133 | 0.1170 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.017 | 0.8770 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.050 | 0.7540 | 1.0000 |
| r09_rotacao | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r09_rotacao | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.033 | 0.8940 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.1-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.017 | 0.8310 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.183 | 0.0140 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.150 | 0.0250 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v2 | acuracia_marcacao | bootstrap pareado | +0.167 | 0.0380 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.1-flash-lite@leitura_v3 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | +0.133 | 0.1250 | 1.0000 |
| r12_rotacao | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | ra_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | folha_ok | McNemar exato | +0.000 | 1.0000 | 1.0000 |
| r12_rotacao | gemini-3.5-flash-lite@leitura_v2 | gemini-3.5-flash-lite@leitura_v3 | acuracia_marcacao | bootstrap pareado | -0.033 | 0.1690 | 1.0000 |

## Ablação: diferença contra `a0_base` (mesmo modelo, pareado por gabarito)

| Modelo | Variante | Métrica | Referência | Variante | Diferença [IC95] | p |
|---|---|---|---|---|---|---|
| gemini-3.1-flash-lite@leitura_v2 | a1_geometria | acuracia_marcacao | 0.867 | 0.700 | -0.167 [-0.317; -0.033] | 0.0030 |
| gemini-3.1-flash-lite@leitura_v2 | a1_geometria | ra_digito | 0.143 | 0.071 | -0.071 [-0.119; -0.024] | 0.0290 |
| gemini-3.1-flash-lite@leitura_v2 | a2_desfoque | acuracia_marcacao | 0.867 | 0.883 | +0.017 [+0.000; +0.050] | 0.6920 |
| gemini-3.1-flash-lite@leitura_v2 | a2_desfoque | ra_digito | 0.143 | 0.071 | -0.071 [-0.167; +0.000] | 0.1800 |
| gemini-3.1-flash-lite@leitura_v2 | a3_ruido_jpeg | acuracia_marcacao | 0.867 | 0.700 | -0.167 [-0.467; +0.033] | 0.2170 |
| gemini-3.1-flash-lite@leitura_v2 | a3_ruido_jpeg | ra_digito | 0.143 | 0.071 | -0.071 [-0.119; -0.024] | 0.0270 |
| gemini-3.1-flash-lite@leitura_v2 | a4_iluminacao | acuracia_marcacao | 0.867 | 0.883 | +0.017 [+0.000; +0.050] | 0.6670 |
| gemini-3.1-flash-lite@leitura_v2 | a4_iluminacao | ra_digito | 0.143 | 0.143 | +0.000 [+0.000; +0.000] | 1.0000 |
| gemini-3.1-flash-lite@leitura_v2 | a5_resolucao | acuracia_marcacao | 0.867 | 0.867 | +0.000 [-0.050; +0.050] | 1.0000 |
| gemini-3.1-flash-lite@leitura_v2 | a5_resolucao | ra_digito | 0.143 | 0.143 | +0.000 [+0.000; +0.000] | 1.0000 |
| gemini-3.1-flash-lite@leitura_v2 | a6_ruim_sem_geometria | acuracia_marcacao | 0.867 | 0.833 | -0.033 [-0.083; +0.033] | 0.4070 |
| gemini-3.1-flash-lite@leitura_v2 | a6_ruim_sem_geometria | ra_digito | 0.143 | 0.214 | +0.071 [+0.000; +0.167] | 0.1740 |
| gemini-3.1-flash-lite@leitura_v2 | a7_ruim | acuracia_marcacao | 0.867 | 0.533 | -0.333 [-0.467; -0.183] | 0.0005 |
| gemini-3.1-flash-lite@leitura_v2 | a7_ruim | ra_digito | 0.143 | 0.095 | -0.048 [-0.095; +0.000] | 0.1620 |
| gemini-3.1-flash-lite@leitura_v2 | r03_rotacao | acuracia_marcacao | 0.867 | 0.883 | +0.017 [-0.033; +0.067] | 0.7400 |
| gemini-3.1-flash-lite@leitura_v2 | r03_rotacao | ra_digito | 0.143 | 0.119 | -0.024 [-0.071; +0.000] | 0.6700 |
| gemini-3.1-flash-lite@leitura_v2 | r06_rotacao | acuracia_marcacao | 0.867 | 0.850 | -0.017 [-0.067; +0.033] | 0.7190 |
| gemini-3.1-flash-lite@leitura_v2 | r06_rotacao | ra_digito | 0.143 | 0.119 | -0.024 [-0.071; +0.000] | 0.6380 |
| gemini-3.1-flash-lite@leitura_v2 | r09_rotacao | acuracia_marcacao | 0.867 | 0.800 | -0.067 [-0.150; +0.017] | 0.1850 |
| gemini-3.1-flash-lite@leitura_v2 | r09_rotacao | ra_digito | 0.143 | 0.095 | -0.048 [-0.143; +0.000] | 0.6910 |
| gemini-3.1-flash-lite@leitura_v2 | r12_rotacao | acuracia_marcacao | 0.867 | 0.633 | -0.233 [-0.367; -0.083] | 0.0050 |
| gemini-3.1-flash-lite@leitura_v2 | r12_rotacao | ra_digito | 0.143 | 0.167 | +0.024 [-0.048; +0.095] | 0.7210 |
| gemini-3.1-flash-lite@leitura_v3 | a7_ruim | acuracia_marcacao | 0.867 | 0.750 | -0.117 [-0.217; +0.000] | 0.0520 |
| gemini-3.1-flash-lite@leitura_v3 | a7_ruim | ra_digito | 1.000 | 0.548 | -0.452 [-0.619; -0.238] | 0.0005 |
| gemini-3.1-flash-lite@leitura_v3 | r09_rotacao | acuracia_marcacao | 0.867 | 0.717 | -0.150 [-0.450; +0.050] | 0.3840 |
| gemini-3.1-flash-lite@leitura_v3 | r09_rotacao | ra_digito | 1.000 | 0.357 | -0.643 [-0.810; -0.452] | 0.0005 |
| gemini-3.1-flash-lite@leitura_v3 | r12_rotacao | acuracia_marcacao | 0.867 | 0.617 | -0.250 [-0.367; -0.133] | 0.0005 |
| gemini-3.1-flash-lite@leitura_v3 | r12_rotacao | ra_digito | 1.000 | 0.476 | -0.524 [-0.714; -0.333] | 0.0005 |
| gemini-3.5-flash-lite@leitura_v2 | a1_geometria | acuracia_marcacao | 0.883 | 0.650 | -0.233 [-0.433; -0.117] | 0.0005 |
| gemini-3.5-flash-lite@leitura_v2 | a1_geometria | ra_digito | 0.119 | 0.167 | +0.048 [+0.000; +0.095] | 0.1600 |
| gemini-3.5-flash-lite@leitura_v2 | a2_desfoque | acuracia_marcacao | 0.883 | 0.883 | +0.000 [-0.050; +0.050] | 1.0000 |
| gemini-3.5-flash-lite@leitura_v2 | a2_desfoque | ra_digito | 0.119 | 0.119 | +0.000 [+0.000; +0.000] | 1.0000 |
| gemini-3.5-flash-lite@leitura_v2 | a3_ruido_jpeg | acuracia_marcacao | 0.883 | 0.867 | -0.017 [-0.050; +0.000] | 0.6380 |
| gemini-3.5-flash-lite@leitura_v2 | a3_ruido_jpeg | ra_digito | 0.119 | 0.190 | +0.071 [+0.000; +0.167] | 0.1810 |
| gemini-3.5-flash-lite@leitura_v2 | a4_iluminacao | acuracia_marcacao | 0.883 | 0.867 | -0.017 [-0.067; +0.033] | 0.7470 |
| gemini-3.5-flash-lite@leitura_v2 | a4_iluminacao | ra_digito | 0.119 | 0.167 | +0.048 [+0.000; +0.095] | 0.1950 |
| gemini-3.5-flash-lite@leitura_v2 | a5_resolucao | acuracia_marcacao | 0.883 | 0.833 | -0.050 [-0.083; -0.017] | 0.0330 |
| gemini-3.5-flash-lite@leitura_v2 | a5_resolucao | ra_digito | 0.119 | 0.143 | +0.024 [+0.000; +0.071] | 0.6490 |
| gemini-3.5-flash-lite@leitura_v2 | a6_ruim_sem_geometria | acuracia_marcacao | 0.883 | 0.850 | -0.033 [-0.100; +0.000] | 0.6960 |
| gemini-3.5-flash-lite@leitura_v2 | a6_ruim_sem_geometria | ra_digito | 0.119 | 0.143 | +0.024 [-0.048; +0.095] | 0.7540 |
| gemini-3.5-flash-lite@leitura_v2 | a7_ruim | acuracia_marcacao | 0.883 | 0.400 | -0.483 [-0.633; -0.300] | 0.0005 |
| gemini-3.5-flash-lite@leitura_v2 | a7_ruim | ra_digito | 0.119 | 0.048 | -0.071 [-0.190; +0.048] | 0.2660 |
| gemini-3.5-flash-lite@leitura_v2 | r03_rotacao | acuracia_marcacao | 0.883 | 0.867 | -0.017 [-0.067; +0.033] | 0.7820 |
| gemini-3.5-flash-lite@leitura_v2 | r03_rotacao | ra_digito | 0.119 | 0.119 | +0.000 [-0.095; +0.095] | 1.0000 |
| gemini-3.5-flash-lite@leitura_v2 | r06_rotacao | acuracia_marcacao | 0.883 | 0.867 | -0.017 [-0.067; +0.033] | 0.7500 |
| gemini-3.5-flash-lite@leitura_v2 | r06_rotacao | ra_digito | 0.119 | 0.167 | +0.048 [+0.000; +0.095] | 0.1960 |
| gemini-3.5-flash-lite@leitura_v2 | r09_rotacao | acuracia_marcacao | 0.883 | 0.700 | -0.183 [-0.350; -0.017] | 0.0410 |
| gemini-3.5-flash-lite@leitura_v2 | r09_rotacao | ra_digito | 0.119 | 0.143 | +0.024 [+0.000; +0.071] | 0.6670 |
| gemini-3.5-flash-lite@leitura_v2 | r12_rotacao | acuracia_marcacao | 0.883 | 0.450 | -0.433 [-0.550; -0.333] | 0.0005 |
| gemini-3.5-flash-lite@leitura_v2 | r12_rotacao | ra_digito | 0.119 | 0.071 | -0.048 [-0.143; +0.048] | 0.6180 |
| gemini-3.5-flash-lite@leitura_v3 | a7_ruim | acuracia_marcacao | 0.817 | 0.717 | -0.100 [-0.233; +0.033] | 0.2160 |
| gemini-3.5-flash-lite@leitura_v3 | a7_ruim | ra_digito | 0.952 | 0.690 | -0.262 [-0.548; -0.024] | 0.0240 |
| gemini-3.5-flash-lite@leitura_v3 | r09_rotacao | acuracia_marcacao | 0.817 | 0.667 | -0.150 [-0.350; +0.000] | 0.0760 |
| gemini-3.5-flash-lite@leitura_v3 | r09_rotacao | ra_digito | 0.952 | 0.286 | -0.667 [-0.810; -0.452] | 0.0005 |
| gemini-3.5-flash-lite@leitura_v3 | r12_rotacao | acuracia_marcacao | 0.817 | 0.483 | -0.333 [-0.450; -0.267] | 0.0005 |
| gemini-3.5-flash-lite@leitura_v3 | r12_rotacao | ra_digito | 0.952 | 0.310 | -0.643 [-0.762; -0.499] | 0.0005 |
