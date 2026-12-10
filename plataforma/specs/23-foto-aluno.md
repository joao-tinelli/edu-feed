# Spec 23 — Foto do gabarito para o aluno (C)

**Requisitos:** RF28. **Depende de:** spec 18.

## Objetivo
Mostrar ao aluno a foto da própria folha junto ao resultado publicado.

## Regras
- `GET /api/sheets/{id}/image` para `STUDENT` só se a folha estiver `PUBLISHED` e pertencer ao aluno autenticado; caso contrário, 404.
- Resposta com `Cache-Control: private, no-store`; a imagem não é exposta por URL pública nem por caminho de arquivo.

## Critérios de aceitação
- **CA-23.1** O aluno vê a foto da própria folha publicada, com zoom.
- **CA-23.2** O aluno recebe 404 para a foto de outro aluno e para a própria folha ainda não publicada.

## Dúvidas abertas
(nenhuma)
