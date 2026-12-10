# Spec 11 — Turmas e alunos

**Requisitos:** RF06, RF01 (convite do aluno). **Depende de:** spec 10.

## Objetivo
O professor gerencia suas turmas e os alunos de cada turma (nome e RA) e gera o código de convite de cada aluno.

## Regras
- Turma pertence a um professor; só ele a vê e edita. Excluir turma só se não houver avaliações.
- Aluno: nome (obrigatório) e RA de exatamente 7 dígitos; RA único no sistema (ver Dúvidas abertas da spec 02). Editar o RA de um aluno que já tem folhas associadas exige confirmação e reassocia as folhas não publicadas.
- Importação CSV: separador `;`, colunas `nome;ra`, com cabeçalho; relatório de linhas aceitas e rejeitadas (motivo por linha); nada é gravado se o arquivo inteiro for inválido.
- Convite do aluno: gerado sob demanda; gerar de novo invalida o anterior não usado; aluno já vinculado não recebe convite novo.

## Telas
- Lista de turmas (nome, período, nº de alunos, nº de avaliações) + criar/editar.
- Detalhe da turma: tabela de alunos (nome, RA, situação da conta: sem convite / convite pendente / vinculado), cadastro individual, importação CSV, botão "Gerar convite" com o código para copiar e a opção "Copiar todos os convites pendentes" (lista nome → código).

## Critérios de aceitação
- **CA-11.1** Professor A não vê nem altera turmas e alunos do professor B (404).
- **CA-11.2** RA com 6 ou 8 dígitos, ou com letras, é rejeitado com mensagem em português; RA repetido retorna 409.
- **CA-11.3** Importação de um CSV com 3 linhas válidas e 1 inválida grava as 3 e informa a linha inválida e o motivo.
- **CA-11.4** Gerar convite duas vezes invalida o primeiro código.
- **CA-11.5** Após o aluno usar o convite, a situação na tabela passa para "vinculado".

## Fora do escopo
Matrícula do mesmo aluno em várias turmas; envio de convite por e-mail.

## Dúvidas abertas
(nenhuma)

## Notas de implementação
- Reaproveita o esquema `V1` (`classroom`, `student`, `invite`). Toda busca ou mutação de turma e aluno filtra pelo `teacher_id` autenticado, retornando `404` quando inexistente ou pertencente a outro professor (`CA-11.1`).
- Importação CSV (`POST /api/classrooms/{id}/students/import`, `multipart/form-data`) valida UTF-8 (com remoção de BOM opcional) e cabeçalho `nome;ra`; grava linhas válidas e devolve relatório por linha rejeitada (`CA-11.3`), rejeitando com `400` sem gravar nada quando o cabeçalho/arquivo ou todas as linhas são inválidos.
- Portas `ClassroomAssessmentPort` e `StudentSheetAssociationPort` permitem que os módulos das Specs 12 e 13/14 conectem a contagem de avaliações (bloqueio de exclusão de turma) e a reassociação de folhas não publicadas na alteração confirmada de RA sem acoplamento circular.
- Regeneração de convite (`POST /api/students/{id}/invite`) marca convites pendentes anteriores com `revoked_at` (`410 INVITE_EXPIRED`, `CA-11.4`) e bloqueia emissão quando o aluno já possui conta vinculada (`409 STUDENT_ALREADY_LINKED`, `CA-11.5`).
