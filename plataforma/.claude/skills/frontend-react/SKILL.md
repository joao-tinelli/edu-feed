---
name: frontend-react
description: Convenções do front-end React + TypeScript da EduFeed (estrutura, MUI, TanStack Query, formulários, rotas protegidas, textos em pt-BR, testes). Use ao criar ou alterar qualquer código em plataforma/frontend.
---

# Front-end React

## Estrutura
- `src/api/`: cliente HTTP único (fetch com o token Bearer, tratamento de `ProblemDetail`) e funções tipadas por recurso; tipos espelhando os DTOs da API em `src/api/types.ts`.
- `src/features/<funcionalidade>/`: componentes, hooks (`useQuery`/`useMutation`) e esquemas zod daquela funcionalidade.
- `src/pages/`: uma página por rota; `src/routes/`: definição de rotas e guarda por papel (`TEACHER`, `STUDENT`, `ADMIN`).
- Estado do servidor só via TanStack Query (nada de Redux/Zustand). Token em memória + `sessionStorage`; logout limpa os dois.

## Interface
- MUI com um tema único em `src/theme/`; layout responsivo (RNF06) testado em 360 px e 1280 px de largura.
- **Todos os textos em português do Brasil**, centralizados em `src/utils/mensagens.ts` (sem biblioteca de i18n no MVP).
- Formulários com react-hook-form + zod; mensagens de validação em português; botões desabilitados durante o envio.
- Erros da API exibidos a partir do `detail` do `ProblemDetail`; nunca mostrar stack trace ou mensagem técnica crua.
- Estados de carregamento e de lista vazia em todas as telas.
- Acessibilidade básica: rótulos em todos os campos, foco visível, contraste do tema padrão do MUI, imagens com `alt`.

## Telas que exigem cuidado
- **Revisão (spec 16):** foto e leitura lado a lado (RNF06), com zoom na foto; questões com sinal de revisão destacadas; edição por questão; atalhos de teclado para A–E e próximo item são bem-vindos.
- **Status de processamento (spec 13):** atualização periódica (polling a cada 5 s enquanto houver itens na fila), sem recarregar a página.

## Testes
- Vitest + Testing Library para componentes com lógica (formulários, guarda de rotas, tela de revisão). Mock da API com MSW ou funções simuladas.
- `npm run lint` (ESLint + TypeScript estrito) sem avisos.
