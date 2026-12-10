# Spec 00 — Visão geral da plataforma EduFeed

Fonte: Documento de Concepção v5.4 (projeto "TCC do João") e resultados da bateria de leitura (07/12/2026).

## Objetivo

Plataforma web em que o **professor** cadastra turmas, alunos e avaliações; envia fotos das folhas de respostas; o sistema lê cada folha com um VLM, calcula a nota e gera feedback pedagógico; o professor **revisa tudo** e publica; o **aluno** consulta nota e feedback.

## Perfis

| Perfil | Pode |
| --- | --- |
| Administrador (técnico) | Emitir convites de professor; ver o registro de chamadas ao VLM. Sem outras telas. |
| Professor | Turmas, alunos (com RA e convite), avaliações (questões, gabarito, justificativas), envio de fotos, revisão, publicação, painel, experimento. |
| Aluno | Ver as próprias avaliações publicadas, com nota e feedback (e, nos requisitos S/C, histórico e foto). |

## Fluxo principal

1. Administrador convida o professor → professor cria a conta pelo código do convite.
2. Professor cria a turma e cadastra os alunos (nome e RA) → o sistema gera um código de convite por aluno → aluno cria a conta com o código (já vinculado ao RA).
3. Professor cria a avaliação no layout fixo (10 questões, A–E, RA de 7 dígitos), com enunciado, alternativa correta e justificativa de cada alternativa (pode pedir rascunho das justificativas ao LLM e aprová-lo). Baixa a folha de respostas em branco (PDF) para imprimir.
4. Professor envia as fotos em lote → cada foto entra na fila → o VLM lê RA e marcações → o sistema associa o aluno pelo RA, calcula a nota, sinaliza itens duvidosos e gera o feedback.
5. Professor revisa cada folha (foto ao lado da leitura), corrige o que precisar e publica.
6. Aluno vê nota, marcação lida, alternativa correta e feedback por questão.

## Escopo por prioridade (MoSCoW)

| Faixa | Requisitos | Specs |
| --- | --- | --- |
| MVP (M) | RF01–RF17, RF21–RF24, RF26 | 10 a 19 |
| Importantes (S) | RF25, RF18, RF27 | 20, 21 |
| Desejáveis (C) | RF19, RF20, RF28 | 21, 22, 23 |

Requisitos não funcionais: RNF01–RNF10 (ver Documento de Concepção). Os mais relevantes para a implementação estão em `01-arquitetura.md` e no `AGENTS.md`.

## Decisões herdadas do experimento (não reabrir)

- Layout de folha 1.2 (`fixtures/folha_respostas_layout_1.2.pdf`); classes de marcação A–E, em branco, múltipla e ilegível com as definições operacionais do prompt.
- Prompt de leitura `leitura_v2` e de feedback `feedback_v1`, parâmetros padrão do provedor, raciocínio `minimal`.
- **Modelo de leitura padrão: Gemma 4 31B** (melhor leitura de RA e de folha inteira na bateria), configurável. Por ser lento e frequentemente indisponível no tier gratuito, o processamento é assíncrono e tolerante a 503.
- **Revisão integral antes da publicação:** na bateria, a fila de sinais deixou passar 20% a 30% das folhas com erro na foto boa; por isso a revisão é obrigatória para todas as folhas, e os sinais servem para priorizar e destacar.
- Fora do escopo: OCR e pré-processamento de imagem; outros layouts; dados reais de alunos (LGPD); envio de e-mail (os códigos de convite são copiados e entregues pelo professor).

## Glossário

Ver `AGENTS.md`, seção 5.
