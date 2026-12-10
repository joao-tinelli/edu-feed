# Spec 22 — Tom do parágrafo de feedback (C)

**Requisitos:** RF20. **Depende de:** spec 15.

## Objetivo
Permitir ao professor escolher o tom do parágrafo personalizado — padrão, mais direto ou mais detalhado — por avaliação, sem alterar o bloco determinístico.

## Regras
- Configuração na avaliação (`DEFAULT`, `DIRECT`, `DETAILED`), padrão `DEFAULT`.
- `DEFAULT` usa exatamente o prompt `feedback_v1` (o validado no experimento; o teste golden continua valendo).
- `DIRECT` e `DETAILED` usam um prompt novo `feedback_v1_tom` que só acrescenta uma instrução de tom ("1 a 2 frases, objetivas" / "3 a 5 frases, com uma sugestão concreta de estudo") e mantém todas as regras e o formato JSON; versão registrada em `VlmCall.prompt_version`.
- A checagem de coerência (spec 15) vale para todos os tons.
- Mudar o tom não regenera automaticamente: o professor usa "Regenerar feedback".

## Critérios de aceitação
- **CA-22.1** Com tom `DEFAULT`, o prompt enviado é idêntico ao golden de `feedback_v1`.
- **CA-22.2** Com `DIRECT`, o prompt difere apenas pela instrução de tom e a chamada registra `feedback_v1_tom`.
- **CA-22.3** O bloco determinístico é idêntico nos três tons.

## Dúvidas abertas
(nenhuma)
