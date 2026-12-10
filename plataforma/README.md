# Plataforma EduFeed

Aplicação web da plataforma **EduFeed** (TCC de Ciência da Computação — UTFPR) para leitura automatizada de folhas de respostas (gabaritos) via modelos de visão e linguagem (VLM), revisão docente obrigatória e geração de feedback pedagógico por questão.

Os scripts Python e resultados do experimento científico permanecem congelados na raiz do repositório; todo o código da aplicação web reside nesta pasta (`plataforma/`).

## Stack

- **Back-end:** Java 21, Spring Boot 3, Spring Security (JWT + BCrypt), Spring Data JPA, Flyway, PostgreSQL 16, springdoc-openapi, Testcontainers e JaCoCo.
- **Front-end:** React, TypeScript (estrito), Vite, Material UI (MUI), React Router, TanStack Query, react-hook-form + zod, ESLint e Vitest.
- **Infraestrutura local:** Docker Compose (`db`, `backend`, `frontend` com nginx e volume `imagens`).

## Subir tudo com Docker Compose

A partir de `plataforma/`:

```bash
cp .env.example .env
# Preencha DB_PASSWORD, JWT_SECRET (>= 32 bytes), ADMIN_EMAIL e ADMIN_PASSWORD em .env.
# Para testar sem chave da Gemini API, mantenha VLM_PROVIDER=simulated.
docker compose up --build
```

Serviços disponíveis:

- Front-end (nginx): `http://localhost` (porta configurável via `FRONTEND_PORT`)
- Back-end (API REST e health): `http://localhost:8080/actuator/health`
- Documentação OpenAPI / Swagger UI: `http://localhost:8080/swagger-ui.html`

Para encerrar:

```bash
docker compose down
```

## Desenvolvimento local

### Back-end

Requer Java 21 (e Docker ativo para os testes de integração com Testcontainers):

```bash
# Subir apenas o PostgreSQL quando quiser rodar a aplicação localmente
docker compose up -d db

# Compilar, rodar testes unitários e de integração e checar cobertura JaCoCo
cd backend && ./mvnw verify

# Executar o servidor em modo de desenvolvimento (http://localhost:8080)
cd backend && ./mvnw spring-boot:run
```

### Front-end

Requer Node.js 22+:

```bash
# Instalar dependências e iniciar servidor Vite com proxy /api -> localhost:8080
cd frontend && npm ci && npm run dev   # http://localhost:5173

# Verificações (lint estrito, testes Vitest e build de produção)
cd frontend && npm run lint && npm run test && npm run build
```

## Variáveis de ambiente

Consulte [`.env.example`](.env.example) e [`specs/01-arquitetura.md`](specs/01-arquitetura.md) para a lista completa de variáveis (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `GEMINI_API_KEY`, `VLM_PROVIDER`, `VLM_READER_MODEL`, `VLM_FEEDBACK_MODEL`, `VLM_DRAFT_MODEL`, `IMAGE_DIR`, `UPLOAD_MAX_MB` e `REVIEW_CONFIDENCE_THRESHOLD`).
