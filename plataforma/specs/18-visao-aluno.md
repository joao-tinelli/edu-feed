# Spec 18 — Resultados do aluno

**Requisitos:** RF26, RNF05. **Depende de:** spec 16.

## Objetivo
O aluno vê as próprias avaliações publicadas e, em cada uma, por questão: enunciado, marcação considerada, alternativa correta, nota e feedback (bloco determinístico + parágrafo).

## Regras
- Só folhas `PUBLISHED` cujo `student.user_id` é o usuário autenticado. Qualquer outra folha retorna 404.
- A marcação mostrada é a **vigente** (`SheetAnswer`, já revisada), não a leitura original do VLM.
- O parágrafo mostrado é o vigente. Folhas publicadas nunca têm parágrafo desatualizado, porque a revisão (spec 16) exige resolvê-lo antes.

## Telas
- Lista: avaliações publicadas (título, turma, data, nota).
- Detalhe: nota em destaque; para cada questão, um cartão com o enunciado, "Sua resposta" (ou o motivo de não ter sido considerada), "Correta", o parágrafo personalizado e, recolhível, a análise de cada alternativa (bloco determinístico).

## Critérios de aceitação
- **CA-18.1** Aluno A não acessa a folha do aluno B (404), nem por ID direto.
- **CA-18.2** Folha revisada mas não publicada não aparece para o aluno.
- **CA-18.3** A marcação exibida é a corrigida pelo professor quando houve correção.
- **CA-18.4** O bloco determinístico exibido marca "Correta" só na alternativa oficial.

## Dúvidas abertas
(nenhuma)
