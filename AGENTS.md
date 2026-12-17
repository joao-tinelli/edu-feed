# AGENTS.md — repositório EduFeed (TCC)

Este repositório tem duas partes:

| Pasta | O que é | Pode alterar? |
| --- | --- | --- |
| raiz (`edufeed/`, `prompts/`, `avaliacao/`, `dados/`, `resultados/`, `README.md`) | Experimento do TCC (scripts Python), **congelado** na tag `congelamento-v1` | **Não.** |
| `plataforma/` | Plataforma web EduFeed (Spring Boot + React) | Sim, seguindo `plataforma/AGENTS.md` |

## Regras obrigatórias

1. **Nunca altere, mova, apague ou formate arquivos fora de `plataforma/`.** O código, os prompts, os dados e os resultados do experimento são evidência do TCC. Única exceção: criar e manter `.github/workflows/plataforma.yml` (integração contínua da plataforma). Se uma tarefa parecer exigir qualquer outra mudança fora de `plataforma/`, pare e pergunte ao autor.
2. Nunca rode os scripts do experimento que gravam em `dados/` ou `resultados/` (por exemplo `edufeed.gerador`, `edufeed.cliente_vlm`, `edufeed.feedback`). Ler esses arquivos é permitido.
3. Nunca faça commit de chaves de API, senhas, arquivos `.env` ou bancos `.sqlite`.
4. Todo trabalho na plataforma começa lendo `plataforma/AGENTS.md`.
