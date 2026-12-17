# Spec 15 — Feedback pedagógico

**Requisitos:** RF12. **Depende de:** specs 12 e 14. Siga a skill `integracao-vlm`. Referência de comportamento: `../edufeed/feedback.py` (só leitura).

## Objetivo
Gerar, para cada folha, o feedback em duas partes: (1) bloco determinístico por questão, a partir das justificativas cadastradas; (2) um parágrafo curto por questão, gerado pelo LLM numa única chamada por folha.

## Parte 1 — Bloco determinístico
Montado na hora de exibir, nunca armazenado. Formato por questão (deve reproduzir `fixtures/bloco_deterministico_q3_marcada_A.txt` para a questão 3 da avaliação fictícia com marcação A):

```
Questão {n}. {enunciado}
Sua resposta: {X}.                       (ou: Sua resposta não pôde ser considerada ({motivo}).)
A) {texto} — {Correta|Errada}. {justificativa}{ ← sua resposta, se marcada}
... (B a E)
```
Motivos: `em branco`, `mais de uma alternativa marcada`, `marcação ilegível`. **"Correta" aparece somente na alternativa do gabarito oficial**, para qualquer marcação.

## Parte 2 — Parágrafos por LLM
- Prompt `feedback_v1` (template em `fixtures/feedback_v1.template.txt`), renderizado com as marcações **vigentes** da folha (`SheetAnswer`); por questão vão o enunciado, a correta com a justificativa, a situação (`ACERTOU`, `ERROU`, `SEM_RESPOSTA` com o motivo) e, se errou, a justificativa da marcada. Teste golden: para as marcações de `hashes.json`, o texto é idêntico a `prompt_feedback_v1_exemplo.rendered.txt`.
- Uma chamada por folha ao `VLM_FEEDBACK_MODEL`; resposta validada por `esquema_feedback.json` (10 itens, questões 1..10), **depois** das correções de estrutura do extrator tolerante (chave `text` → `texto`; lista sem envelope → `{"feedbacks": [...]}`; nenhum valor é corrigido).
- JSON ainda inválido após as correções: **até 2 novas tentativas** da mesma chamada (cada uma registrada em `vlm_call`); só então a questão recebe `FEEDBACK_PENDING`. Na bateria, ~4% das respostas tinham erro de sintaxe real.
- **Checagem de coerência na gravação** (mesmas regras de `../edufeed/coerencia.py`): para cada item, `marcada`, `correta` e `resultado` devem bater com os esperados; o texto só pode citar a letra correta e a marcada; não pode afirmar acerto quando o resultado não é `ACERTOU`, nem erro quando é. Item incoerente: o parágrafo é gravado mesmo assim, mas a questão recebe o sinal `FEEDBACK_PENDING` (o professor confere na revisão).
- JSON inválido ou indisponibilidade: a folha segue para revisão com `FEEDBACK_PENDING`; nova tentativa em segundo plano (mesma política de esperas da fila).
- Quando uma marcação muda na revisão, o parágrafo daquela questão fica `stale=true`; "Regenerar feedback" faz nova chamada com as marcações atuais e substitui só os parágrafos `LLM` (os editados pelo professor são mantidos, a não ser que ele escolha substituir todos).

## Critérios de aceitação
- **CA-15.1** O bloco da questão 3 com marcação A é idêntico ao fixture; para todas as questões e todas as marcações possíveis, "Correta" aparece só na alternativa oficial.
- **CA-15.2** Teste golden do prompt de feedback (texto idêntico ao fixture).
- **CA-15.3** Com o simulado, a folha recebe 10 `QuestionFeedback` (`source=LLM`) ligados à `VlmCall` de `purpose=FEEDBACK`.
- **CA-15.4** Resposta do LLM que diz "Parabéns, você acertou!" numa questão errada gera `FEEDBACK_PENDING` naquela questão.
- **CA-15.5** Resposta que cita uma alternativa não permitida gera `FEEDBACK_PENDING`.
- **CA-15.7** Resposta com a chave `text` em um item, ou sem o envelope `feedbacks`, é aceita; resposta com `resultado` fora dos três valores não é (valores nunca são corrigidos).
- **CA-15.8** JSON malformado na primeira tentativa e válido na segunda: 2 `VlmCall` registradas e feedback gravado sem `FEEDBACK_PENDING`.
- **CA-15.6** Alterar a marcação de uma questão na revisão marca o parágrafo como desatualizado; regenerar substitui só os parágrafos `LLM`.

## Dúvidas abertas
(nenhuma)

## Notas de implementação
- Migração `V5__question_feedback.sql` cria `question_feedback` (única por `(answer_sheet_id, question_number)`, `source` `LLM`|`TEACHER`, `stale`, `vlm_call_id`, `tone`) e adiciona `feedback_attempts` e `feedback_next_attempt_at` (com índice parcial) em `answer_sheet` para retentativa em segundo plano.
- `DeterministicFeedbackBuilder` monta em tempo de exibição o bloco determinístico por questão, rotulando `"Correta"` exclusivamente na alternativa oficial (`CA-15.1`).
- `FeedbackPromptRenderer` renderiza `prompts/feedback_v1.template.txt` byte a byte idêntico ao experimento (`CA-15.2`, verificado contra `prompt_feedback_v1_exemplo.rendered.txt` e SHA-256 de `hashes.json`).
- `FeedbackVlmOutputParser` implementa o extrator tolerante (normaliza apenas estrutura: array sem envelope `feedbacks` e chave `text` → `texto`, nunca valores) e valida contra `schemas/esquema_feedback.json` e questões `1..10` sem repetição (`CA-15.7`).
- `FeedbackCoherenceChecker` replica as regras e expressões regulares de `edufeed/coerencia.py` (`marcada`/`correta`/`resultado`, letras citadas permitidas e consistência de afirmação de acerto/erro); itens incoerentes têm o parágrafo gravado, mas recebem `ReviewFlag` `FEEDBACK_PENDING` na questão (`CA-15.4`, `CA-15.5`).
- `SheetFeedbackService` + `SimulatedVlmProvider` (`CA-15.3`): executa até 2 novas tentativas imediatas em JSON inválido registrando cada tentativa em `vlm_call` (`CA-15.8`); em falha persistente ou indisponibilidade (`503`/`429`/rede), mantém a folha em `AWAITING_REVIEW` com `FEEDBACK_PENDING` e agenda nova tentativa em segundo plano processada por `SheetQueueWorker`; marca `QuestionFeedback.stale = true` ao alterar marcação e preserva parágrafos `TEACHER` na regeneração (`CA-15.6`).
