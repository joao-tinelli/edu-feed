# Coerência do feedback

Prompt `feedback_v1` · avaliação `avaliacao_ficticia_v1` · bloco determinístico: OK (Correta só na alternativa oficial)

| Fonte | Nível | Feedbacks | Sem leitura | JSON inválido | Leitura certa | Fidelidade/questão [IC95] | Fidelidade completa | Real/questão [IC95] | Real completa | Falha campos | Falha letras | Falha afirmação |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| controle | controle | 200 | 0 | 78 | 1.000 | 0.607 [0.538; 0.674] | 0.580 | 0.607 [0.538; 0.674] | 0.580 | 0.006 | 0.000 | 0.000 |
| gemini-3.1-flash-lite | boa | 200 | 1 | 85 | 0.942 | 0.571 [0.505; 0.641] | 0.553 | 0.538 [0.474; 0.604] | 0.330 | 0.004 | 0.000 | 0.000 |
| gemini-3.1-flash-lite | ruim | 200 | 0 | 98 | 0.771 | 0.508 [0.439; 0.578] | 0.495 | 0.406 [0.348; 0.462] | 0.095 | 0.002 | 0.001 | 0.000 |
| gemini-3.1-flash-lite | pessima | 200 | 2 | 100 | 0.533 | 0.491 [0.422; 0.560] | 0.460 | 0.267 [0.221; 0.314] | 0.030 | 0.006 | 0.001 | 0.000 |
| gemini-3.5-flash-lite | boa | 200 | 1 | 82 | 0.935 | 0.586 [0.518; 0.656] | 0.573 | 0.545 [0.480; 0.609] | 0.290 | 0.003 | 0.001 | 0.000 |
| gemini-3.5-flash-lite | ruim | 200 | 2 | 79 | 0.760 | 0.598 [0.529; 0.669] | 0.576 | 0.456 [0.401; 0.512] | 0.145 | 0.003 | 0.001 | 0.000 |
| gemini-3.5-flash-lite | pessima | 200 | 5 | 91 | 0.489 | 0.531 [0.464; 0.598] | 0.508 | 0.269 [0.225; 0.315] | 0.035 | 0.005 | 0.000 | 0.000 |
| gemma-4-26b-a4b-it | boa | 200 | 3 | 85 | 0.912 | 0.567 [0.496; 0.638] | 0.553 | 0.510 [0.448; 0.573] | 0.205 | 0.002 | 0.001 | 0.000 |
| gemma-4-26b-a4b-it | ruim | 200 | 1 | 79 | 0.763 | 0.599 [0.530; 0.666] | 0.568 | 0.459 [0.403; 0.512] | 0.085 | 0.004 | 0.002 | 0.001 |
| gemma-4-26b-a4b-it | pessima | 200 | 3 | 89 | 0.611 | 0.547 [0.476; 0.617] | 0.533 | 0.329 [0.281; 0.381] | 0.045 | 0.003 | 0.000 | 0.000 |
| gemma-4-31b-it | boa | 200 | 2 | 86 | 0.944 | 0.566 [0.500; 0.636] | 0.566 | 0.538 [0.474; 0.605] | 0.365 | 0.000 | 0.000 | 0.000 |
| gemma-4-31b-it | ruim | 200 | 7 | 78 | 0.763 | 0.592 [0.522; 0.659] | 0.570 | 0.454 [0.398; 0.513] | 0.160 | 0.006 | 0.000 | 0.000 |
| gemma-4-31b-it | pessima | 200 | 10 | 87 | 0.595 | 0.539 [0.467; 0.608] | 0.516 | 0.292 [0.244; 0.342] | 0.075 | 0.004 | 0.001 | 0.000 |

- **Fidelidade**: coerência com a leitura recebida pelo gerador (mede a geração; exclui folhas sem leitura válida).
- **Real**: coerência com a marcação real do aluno (mede leitura + geração).
- No controle, leitura = real; a fidelidade do controle é a taxa de erro da geração sozinha.
- Amostra para conferência manual: `amostra_manual.csv` (100 parágrafos, critério em `criterios_manual.md`).
