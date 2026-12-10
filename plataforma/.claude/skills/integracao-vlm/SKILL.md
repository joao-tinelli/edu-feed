---
name: integracao-vlm
description: Como a plataforma EduFeed chama a Gemini API (leitura de gabaritos, feedback e rascunho de justificativas) com os mesmos prompts e esquemas do experimento, tratamento de 503/429, registro de cada chamada (RF05) e testes sem rede. Use em qualquer código do pacote vlm, reading ou feedback.
---

# Integração com o VLM (Gemini API)

O experimento do TCC (raiz do repositório, **não altere**) já validou prompts, esquemas e o tratamento de erros. A plataforma reimplementa o mesmo comportamento em Java. Referência de comportamento: `../edufeed/cliente_vlm.py`, `../edufeed/esquema.py` e `../edufeed/feedback.py` (só leitura).

## Interface
```java
public interface VlmProvider {
    VlmResponse generate(VlmRequest request); // request: model, prompt, imagem opcional (JPEG), purpose
}
```
Implementações: `GeminiApiProvider` (REST) e `SimulatedVlmProvider` (testes e desenvolvimento sem chave; ativado por `edufeed.vlm.provider=simulated`). O modelo de cada finalidade vem de configuração (`specs/01-arquitetura.md`).

## Chamada REST
- `POST https://generativelanguage.googleapis.com/v1beta/models/{modelo}:generateContent`, cabeçalho `x-goog-api-key: ${GEMINI_API_KEY}`.
- Corpo: `contents[0].parts` = [imagem (se houver), texto]; a imagem vai **antes** do texto: `{"inline_data":{"mime_type":"image/jpeg","data":"<base64>"}}`, com `"media_resolution":{"level":"media_resolution_high"}` só nos modelos Gemini (não nos Gemma).
- `generationConfig`: `maxOutputTokens` 4096 e `thinkingConfig.thinkingLevel` = `minimal`; **não envie temperatura** (padrão do provedor, decisão do experimento).
- Resposta: texto = concatenação de `candidates[0].content.parts[*].text` cujas partes não tenham `thought=true`; registre `modelVersion`, `responseId` e `usageMetadata` (`promptTokenCount`, `candidatesTokenCount`, `thoughtsTokenCount`).

## Prompts e esquemas (iguais ao experimento)
- Copie para `backend/src/main/resources/prompts/` os templates `specs/fixtures/leitura_v2.template.txt` e `feedback_v1.template.txt`, e para `resources/schemas/` os esquemas `esquema_leitura.json` e `esquema_feedback.json`.
- Renderização: sintaxe `str.format` do Python (`{nome}` vira o valor; `{{` e `}}` viram `{` e `}`). Valores exatos em `specs/fixtures/layout_1.2.json`.
- **Teste golden obrigatório:** o prompt de leitura renderizado é idêntico, byte a byte, a `prompt_leitura_v2_layout_1.2.rendered.txt` (SHA-256 em `hashes.json`); o de feedback, para as marcações de `hashes.json`, é idêntico a `prompt_feedback_v1_exemplo.rendered.txt`. Outro teste confere que as cópias em `resources/` são idênticas às de `specs/fixtures/`.
- Registre em cada `VlmCall` a versão do prompt (`leitura_v2`, `feedback_v1`) e os 16 primeiros caracteres hexadecimais do SHA-256 do texto renderizado (como no experimento).

## Interpretação da resposta
- Extrair JSON: se houver cerca de bloco de código (```json ... ```), usar o conteúdo; senão, do primeiro `{` ao último `}`.
- Validar contra o esquema; checar que as questões são exatamente 1..10 sem repetição. Falhou → `jsonValid=false`, a folha vai para revisão com sinal `JSON_INVALID` (não repetir a chamada: é um resultado).
- O formato do RA (7 dígitos) é validado **à parte**: RA fora do formato não descarta as marcações; gera sinal `RA_INVALID`.

## Erros e cotas
- **503, 500, 502, 504 e falha de rede = indisponibilidade:** a folha volta para `UNAVAILABLE` e é tentada de novo depois (espera crescente: 30 s, 90 s, 240 s; depois, próxima passada do agendador). Não conta como falha.
- **429:** se a mensagem contiver `PerDay`, cota diária esgotada: pausar o modelo até a meia-noite do horário do Pacífico (`America/Los_Angeles`); senão, respeitar `RetryInfo.retryDelay` (formato como `"4s"` ou `"4h54m6s"`) ou esperar 60 s.
- **Outros 4xx:** erro de configuração; status `FAILED`, mensagem clara para o administrador, sem novas tentativas.
- Limitador por modelo com margem de 10% sobre RPM, TPM e RPD (cotas em `layout_1.2.json`), contando as requisições do dia no banco.
- Toda tentativa gera um registro em `vlm_call` (RF05), inclusive 503 e 429.

## Testes
- `SimulatedVlmProvider` devolvendo JSON válido, JSON inválido, RA com 8 dígitos e respostas com cerca de código.
- `MockWebServer` para o `GeminiApiProvider`: corpo enviado (imagem antes do texto, sem temperatura), parsing de `usageMetadata`, 503, 429 com e sem `PerDay`, `retryDelay` com horas e minutos.
- Teste de integração da leitura com as imagens de `specs/fixtures/imagens/` usando o simulado (a API real nunca é chamada nos testes).
