# Coerência do feedback

Prompt `feedback_v1` · avaliação `avaliacao_ficticia_v1` · extrator tolerante (v2) · bloco determinístico: OK (Correta só na alternativa oficial)

| Fonte | Nível | Feedbacks | Sem leitura | JSON inválido (estrito / tolerante) | Leitura certa | Fidelidade/questão [IC95] | Fidelidade completa | Real/questão [IC95] | Real completa | Falha campos | Falha letras | Falha afirmação |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| controle | controle | 200 | 0 | 78 / 7 | 1.000 | 0.961 [0.934; 0.983] | 0.930 | 0.961 [0.935; 0.985] | 0.930 | 0.004 | 0.001 | 0.000 |
| gemini-3.1-flash-lite | boa | 200 | 1 | 85 / 12 | 0.942 | 0.938 [0.903; 0.968] | 0.920 | 0.883 [0.848; 0.914] | 0.520 | 0.002 | 0.000 | 0.000 |
| gemini-3.1-flash-lite | ruim | 200 | 0 | 98 / 7 | 0.771 | 0.964 [0.938; 0.988] | 0.950 | 0.746 [0.714; 0.778] | 0.150 | 0.001 | 0.001 | 0.000 |
| gemini-3.1-flash-lite | pessima | 200 | 2 | 100 / 13 | 0.533 | 0.931 [0.896; 0.963] | 0.899 | 0.499 [0.460; 0.538] | 0.055 | 0.003 | 0.001 | 0.000 |
| gemini-3.5-flash-lite | boa | 200 | 1 | 82 / 7 | 0.935 | 0.962 [0.936; 0.985] | 0.945 | 0.898 [0.869; 0.923] | 0.530 | 0.002 | 0.001 | 0.000 |
| gemini-3.5-flash-lite | ruim | 200 | 2 | 79 / 6 | 0.760 | 0.966 [0.941; 0.988] | 0.934 | 0.735 [0.699; 0.768] | 0.190 | 0.003 | 0.001 | 0.000 |
| gemini-3.5-flash-lite | pessima | 200 | 5 | 91 / 9 | 0.489 | 0.951 [0.919; 0.978] | 0.928 | 0.476 [0.437; 0.515] | 0.050 | 0.003 | 0.000 | 0.000 |
| gemma-4-26b-a4b-it | boa | 200 | 3 | 85 / 11 | 0.912 | 0.943 [0.907; 0.972] | 0.929 | 0.860 [0.823; 0.892] | 0.430 | 0.001 | 0.001 | 0.000 |
| gemma-4-26b-a4b-it | ruim | 200 | 1 | 79 / 12 | 0.763 | 0.936 [0.901; 0.967] | 0.905 | 0.711 [0.676; 0.746] | 0.115 | 0.003 | 0.001 | 0.001 |
| gemma-4-26b-a4b-it | pessima | 200 | 3 | 89 / 14 | 0.611 | 0.927 [0.891; 0.959] | 0.914 | 0.566 [0.525; 0.604] | 0.080 | 0.002 | 0.000 | 0.000 |
| gemma-4-31b-it | boa | 200 | 2 | 86 / 13 | 0.944 | 0.933 [0.896; 0.967] | 0.924 | 0.883 [0.847; 0.917] | 0.585 | 0.001 | 0.001 | 0.000 |
| gemma-4-31b-it | ruim | 200 | 7 | 78 / 8 | 0.763 | 0.954 [0.922; 0.979] | 0.922 | 0.726 [0.687; 0.762] | 0.225 | 0.005 | 0.000 | 0.000 |
| gemma-4-31b-it | pessima | 200 | 10 | 87 / 15 | 0.595 | 0.918 [0.877; 0.954] | 0.895 | 0.537 [0.492; 0.584] | 0.145 | 0.002 | 0.001 | 0.000 |

- **Extrator tolerante (v2):** antes da validação, aceita a chave `text` como `texto` e uma lista de itens sem o envelope `feedbacks`; nenhum valor é alterado. A coluna de JSON inválido mostra o estrito e o tolerante.
- **Fidelidade**: coerência com a leitura recebida pelo gerador (mede a geração; exclui folhas sem leitura válida).
- **Real**: coerência com a marcação real do aluno (mede leitura + geração).
- No controle, leitura = real; a fidelidade do controle é a taxa de erro da geração sozinha.
- Amostra para conferência manual: `amostra_manual.csv` (100 parágrafos, critério em `criterios_manual.md`).
