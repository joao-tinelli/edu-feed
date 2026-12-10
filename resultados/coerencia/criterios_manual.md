# Critério da conferência manual (definido antes da conferência)

Para cada linha de `amostra_manual.csv`, leia o `texto_feedback` e as `justificativas` da questão e marque
`contradiz_justificativa_S_N`:

- **S** se o texto afirma algo que contradiz alguma justificativa do professor (por exemplo, dá outro motivo
  para a alternativa estar certa ou errada, atribui uma propriedade incorreta a um conceito, ou diz que uma
  alternativa errada estaria correta), ou se acrescenta uma afirmação técnica falsa.
- **N** se o texto é compatível com as justificativas, mesmo que resuma, reformule ou omita partes delas.

Não avalie estilo, tamanho ou tom. As colunas que começam com `_` identificam a fonte e devem ser ignoradas
durante a conferência (a amostra está embaralhada para que a avaliação seja às cegas quanto ao modelo).
Depois de preencher, rode `python -m edufeed.coerencia ... --conferencia resultados/coerencia/amostra_manual.csv`.
