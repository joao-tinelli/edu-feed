---
name: backend-spring
description: Convenções do back-end Spring Boot da EduFeed (pacotes por funcionalidade, JPA, Flyway, segurança, erros, testes com Testcontainers). Use ao criar ou alterar qualquer código em plataforma/backend.
---

# Back-end Spring Boot

## Organização
- Pacote raiz `br.edu.utfpr.edufeed`; um pacote por funcionalidade (`auth`, `classroom`, `assessment`, `sheet`, `reading`, `feedback`, `review`, `dashboard`, `experiment`, `vlm`, `storage`, `common`).
- Dentro de cada um: `domain` (entidades JPA e enums), `repository`, `service` (regras e transações), `web` (controllers e DTOs). Controllers não acessam repositórios diretamente.
- DTOs são `record`s Java; nunca exponha entidades JPA na API. Valide entrada com Bean Validation (`@Valid`, `@NotNull`, `@Pattern`...).

## Persistência
- Cada mudança de esquema é uma migração Flyway nova (`V<n>__descricao.sql`), em SQL puro, com restrições explícitas (`NOT NULL`, `UNIQUE`, `CHECK`, chaves estrangeiras com `ON DELETE` pensado). `spring.jpa.hibernate.ddl-auto=validate`.
- Enums persistidos como texto (`@Enumerated(EnumType.STRING)`) com `CHECK` no banco.
- IDs `bigint` gerados por identidade; datas `timestamptz` em UTC (`Instant` no Java).
- JSON (parâmetros, saída bruta) em colunas `jsonb` ou `text`, conforme `specs/02-modelo-de-dados.md`.

## Segurança
- Spring Security stateless com JWT Bearer (segredo em `JWT_SECRET`, expiração configurável, padrão 8 h). Senhas com BCrypt.
- Autorização por papel na rota (`TEACHER`, `STUDENT`, `ADMIN`) **e** por posse no serviço (o professor dono da turma; o aluno dono do registro). Escreva testes de acesso negado (403/404) para cada endpoint novo.
- Usuário `ADMIN` inicial criado na subida a partir de `ADMIN_EMAIL`/`ADMIN_PASSWORD`, só se não existir.
- Nunca registre em log senha, token, chave de API ou conteúdo de imagem.

## Erros
- `@RestControllerAdvice` único em `common` convertendo exceções em `ProblemDetail` (RFC 7807) com `title` e `detail` em português e um `code` estável (ex.: `ASSESSMENT_NOT_READY`).
- 400 validação, 401 sem autenticação, 403 sem permissão de papel, 404 recurso inexistente **ou de outro dono** (não revele existência), 409 conflito de estado (ex.: publicar sem revisão).

## Testes
- Unitários (JUnit 5 + Mockito) para regras puras: nota, sinais de revisão, bloco determinístico, renderização de prompt, validação de JSON.
- Integração com `@SpringBootTest` + Testcontainers PostgreSQL para repositórios, migrações e endpoints (MockMvc ou `WebTestClient`).
- Fixtures em `src/test/resources/fixtures/` copiadas de `specs/fixtures/` (há um teste que confere se as cópias são idênticas, ver `integracao-vlm`).
- O VLM é sempre substituído por um provedor simulado ou `MockWebServer`; nenhum teste faz rede externa.
- JaCoCo: cobertura de linhas ≥ 70% no back-end (falha o `verify` abaixo disso).
