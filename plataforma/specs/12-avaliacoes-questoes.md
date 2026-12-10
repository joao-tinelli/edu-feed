# Spec 12 — Avaliações, questões e justificativas

**Requisitos:** RF07, RF08, RNF09. **Depende de:** spec 11; para o rascunho por LLM, do pacote `vlm` (spec 13, parte "cliente VLM"; pode ser implementado com o provedor simulado e ligado ao real depois).

## Objetivo
O professor cria uma avaliação no layout fixo (10 questões, alternativas A–E, RA de 7 dígitos), informa enunciado, texto de cada alternativa, a alternativa correta e a justificativa de cada alternativa. Pode pedir ao LLM um rascunho das justificativas, que só vale depois de aprovado.

## Regras
- Número de questões (10), alternativas (A–E) e dígitos do RA (7) vêm da configuração central (`layout_1.2.json`), não são editáveis.
- Avaliação nasce `DRAFT`. `READY` exige: 10 questões com enunciado; 5 alternativas com texto; alternativa correta definida; 5 justificativas **aprovadas** por questão. Uma avaliação `READY` só volta a `DRAFT` se ainda não tiver folhas enviadas.
- **Rascunho por LLM (RF08):** para uma questão, envia enunciado, alternativas e a correta ao modelo `VLM_DRAFT_MODEL`, pedindo um JSON com as 5 justificativas no padrão "A alternativa está correta/errada porque ...". Grava como `DRAFT_LLM` e registra a chamada (`purpose=JUSTIFICATION_DRAFT`). Editar à mão uma justificativa a torna `APPROVED` só quando o professor clica em aprovar a questão.
- O prompt do rascunho é novo (não existe no experimento): crie `prompts/justificativas_v1.txt` em `resources`, versionado, com saída JSON validada por esquema próprio; mantenha o mesmo estilo de regras do `feedback_v1`.
- A folha de respostas em branco é o arquivo `fixtures/folha_respostas_layout_1.2.pdf` servido pela API (o professor escreve o nome da avaliação à mão no campo do cabeçalho).
- **Dados de exemplo:** um comando ou perfil de desenvolvimento (`seed`) cria uma turma e a avaliação de `fixtures/avaliacao_ficticia_v1.json` já `READY`, para testes e demonstração.

## Telas
- Lista de avaliações da turma (título, data, status, nº de folhas).
- Editor da avaliação: 10 cartões de questão (enunciado; alternativas A–E com texto e justificativa; seletor da correta; botões "Gerar rascunho das justificativas" e "Aprovar justificativas"); indicador do que falta para ficar pronta; botão "Marcar como pronta"; botão "Baixar folha de respostas".

## Critérios de aceitação
- **CA-12.1** Não é possível criar questão 11 nem alternativa F (validação no serviço).
- **CA-12.2** "Marcar como pronta" falha com a lista do que falta enquanto houver justificativa não aprovada ou campo vazio.
- **CA-12.3** O rascunho do LLM preenche as 5 justificativas como `DRAFT_LLM`, registra a `VlmCall` e não muda o status da avaliação; com o provedor simulado, o teste roda sem rede.
- **CA-12.4** JSON inválido do LLM no rascunho mostra erro amigável e não apaga justificativas já escritas.
- **CA-12.5** O seed cria a avaliação fictícia com gabarito `C E E A E E B D C A` e 50 justificativas aprovadas.
- **CA-12.6** O PDF baixado é idêntico (SHA-256) a `fixtures/folha_respostas_layout_1.2.pdf`.

## Fora do escopo
Questões com número de alternativas diferente; imagens no enunciado; banco de questões reutilizáveis.

## Dúvidas abertas
(nenhuma)
