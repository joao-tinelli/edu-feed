# EduFeed — experimento de leitura de gabaritos (scripts)

Gerador de gabaritos sintéticos com ground truth, cliente VLM (Gemini API, tier gratuito) e métricas. Configuração atual: **gerador 1.2.1**, **prompt `leitura_v2`**, modelos `gemma-4-31b-it`, `gemma-4-26b-a4b-it`, `gemini-3.5-flash-lite` e `gemini-3.1-flash-lite`.

## ▶ Próximo passo: congelamento e bateria

**1. Congelar o código** (uma vez):

```bash
git init            # se ainda não fez
git add -A && git commit -m "Congelamento do experimento: gerador 1.2.1, prompt leitura_v2"
git tag congelamento-v1
```

**2. Gerar e verificar o conjunto da bateria** (semente 20270101, 200 gabaritos, 600 imagens; ~25 min cada comando):

```bash
python -m edufeed.gerador --conjunto bateria --n 200 --saida dados/bateria
python -m edufeed.inspecao dados/bateria
python -m edufeed.verificar dados/bateria --todos
```

Olhe as grades em `dados/bateria/inspecao/` antes de seguir. O `verificar` deve terminar com "todas idênticas".

**3. Rodar a bateria**: um processo por modelo, todos em paralelo, para que a espera da cota diária de um modelo não trave os outros. Pode levar vários dias por causa dos 503 dos Gemma; se algo parar, é só rodar de novo o mesmo comando (o que já foi lido é pulado).

```bash
export GEMINI_API_KEY="sua-chave"
mkdir -p logs
for M in gemini-3.5-flash-lite gemini-3.1-flash-lite gemma-4-26b-a4b-it gemma-4-31b-it; do
  nohup python -m edufeed.cliente_vlm --dados dados/bateria --modelos $M \
    --db resultados/bateria.sqlite --rodadas 3000 --intervalo-min 5 --esperar-virada \
    > logs/bateria_$M.log 2>&1 &
done
```

Os quatro processos gravam no mesmo banco (SQLite em modo WAL). Para ver o andamento: `tail -f logs/bateria_gemma-4-31b-it.log`. O computador precisa ficar ligado e sem suspender durante a execução.

Para acompanhar sem parar a execução, em outro terminal:

```bash
python -m edufeed.metricas --dados dados/bateria --db resultados/bateria.sqlite --saida resultados/bateria
```

(A tabela "Disponibilidade da API" mostra quantas imagens cada modelo já concluiu.) A partir daqui, **não gere de novo `dados/bateria`** nem mude o código sem criar uma nova versão.

## ▶ Em paralelo: avaliação fictícia e feedback

**1. Revisar a avaliação fictícia** em `avaliacao/avaliacao_ficticia_v1.json` (versão legível no projeto: "Avaliação fictícia v1"). As alternativas corretas precisam continuar sendo 1C 2E 3E 4A 5E 6E 7B 8D 9C 10A (gabarito oficial da bateria); o script confere isso. Para ver como fica o bloco determinístico de uma questão:

```bash
python -m edufeed.feedback --exemplo-bloco 3
```

**2. Gerar o feedback** (Gemma 4 31B, uma chamada por gabarito; 600 por modelo de leitura + 200 de controle). Recomendado começar **depois que a bateria do Gemma 31B terminar**, porque os dois disputam a mesma cota (RPM, TPM e RPD) do 31B. Pode ser rodado várias vezes: a cada rodada ele pega as leituras novas e pula o que já foi feito.

```bash
nohup python -m edufeed.feedback --dados dados/bateria --leituras resultados/bateria.sqlite \
  --db resultados/feedback.sqlite --rodadas 3000 --intervalo-min 5 --esperar-virada \
  > logs/feedback.log 2>&1 &
```

**3. Checar a coerência**:

```bash
python -m edufeed.coerencia --dados dados/bateria --db resultados/feedback.sqlite --saida resultados/coerencia
```

Gera `resumo.md` (fidelidade à leitura e coerência com a marcação real, por fonte e nível), `coerencia.csv`, `coerencia_por_questao.csv`, a amostra de 100 parágrafos para conferência manual (`amostra_manual.csv`, embaralhada) e o critério (`criterios_manual.md`). Depois de preencher a coluna `contradiz_justificativa_S_N`:

```bash
python -m edufeed.coerencia --dados dados/bateria --db resultados/feedback.sqlite --saida resultados/coerencia \
  --conferencia resultados/coerencia/amostra_manual.csv
```

Teste sem API: `--gerador sim-feedback` (injeta erros de propósito para mostrar que a checagem os detecta).

## ⚠ Regras para não perder resultados

1. **Não gere de novo um conjunto que já foi lido.** As leituras ficam no banco ligadas ao `imagem_id`; se as imagens e o `manifest.csv` forem recriados, as leituras antigas passam a ser comparadas com outro gabarito de referência. Para um conjunto novo, use outra pasta (`--saida`).
2. **Rode só o "Próximo passo".** O restante do README é referência.
3. **Versione o código com git** (`git init`, um commit a cada mudança, uma tag no congelamento, por exemplo `git tag congelamento-v1`). É isso que permite dizer no TCC exatamente com que código cada resultado foi gerado.

## Uso geral

### Instalação

Python 3.11 ou mais novo.

```bash
python -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
```

### Gerar um conjunto

```bash
python -m edufeed.gerador --conjunto bateria --n 200 --saida dados/bateria   # ~25 min
python -m edufeed.inspecao dados/bateria                                     # grades para inspeção visual
python -m edufeed.verificar dados/bateria                                    # reprodutibilidade (regera e compara hashes)
```

Saídas: `avaliacao.json` (semente, versão e gabarito oficial), `gabaritos.csv` (ground truth), `manifest.csv` (uma linha por imagem: RA, classes, frações de preenchimento medidas, parâmetros da degradação e SHA-256), `imagens/`, `limpas/`. O `verificar` regera os primeiros gabaritos (ou todos, com `--todos`) e confere se RA, classes e hash de cada imagem são idênticos.

### Ler as imagens

```bash
python -m edufeed.cliente_vlm --dados <pasta> [--lista arquivo_com_ids.txt] --modelos <m1,m2> \
  --db <banco.sqlite> [--prompt leitura_v2] [--rodadas N --intervalo-min M] [--esperar-virada]
```

- Respeita RPM, TPM e RPD com margem de 10%. Interrompeu? Rode de novo: o que já foi concluído (mesma imagem, modelo e versão do prompt) é pulado.
- JSON inválido não é repetido: é um resultado medido. RA com formato errado não invalida as marcações.
- **Erro 503** ("high demand"): falta de capacidade do servidor gratuito; conta na cota diária. O cliente espera 30 s, 90 s e 240 s, pausa o modelo depois de 3 imagens seguidas com 503 e tenta na rodada seguinte; em modelos com cota ≤ 50 por dia, pausa no primeiro 503. O 503 não entra nas métricas e aparece na tabela "Disponibilidade da API".
- Sem API, para testar: `--modelos sim-forte,sim-fraco`.

### Métricas

```bash
python -m edufeed.metricas --dados <pasta> --db <banco.sqlite> --saida <pasta_resultados> \
  [--prompts leitura_v2[,leitura_v3]] [--referencia <nível>]
```

`resumo.md` traz disponibilidade, tabela por modelo e nível, matrizes de confusão e comparações pareadas (McNemar exato no nível da folha, bootstrap pareado por marcação, Holm). Com mais de um prompt, cada combinação vira `modelo@versão`. Com `--referencia`, acrescenta a comparação de cada nível contra o de referência no mesmo modelo (usado na ablação). Cerca de 14% das marcações são múltiplas ou ilegíveis por construção, então a taxa de revisão alta é esperada; o que importa é `fila_captura_erros`.

### Bateria (depois do congelamento)

```bash
python -m edufeed.gerador --conjunto bateria --n 200 --saida dados/bateria
python -m edufeed.cliente_vlm --dados dados/bateria \
  --modelos gemma-4-31b-it,gemma-4-26b-a4b-it,gemini-3.5-flash-lite,gemini-3.1-flash-lite \
  --db resultados/bateria.sqlite --rodadas 300 --intervalo-min 5 --esperar-virada
```

O Gemini 3.1 Flash-Lite pode ser desligado pelo Google a partir de 07/05/2027.

## Estrutura

```
edufeed/
  config.py       configuração central (layout, classes, degradação, modelos e cotas)
  folha.py        renderização da folha e das marcações (fração de preenchimento medida)
  degradacao.py   perspectiva, corte, luz, desfoque, ruído, resolução, JPEG
  gerador.py      sorteio do conteúdo, ground truth, imagens e manifest.csv
  verificar.py    verificação de reprodutibilidade de um conjunto
  inspecao.py     grades para inspeção visual
  ablacao.py      variantes do piloto 3 (perfis congelados como no gerador 1.1.0)
  esquema.py      prompt e esquema JSON; extração e validação da resposta
  cliente_vlm.py  provedores (Gemini API e simulado), limitador de cota, SQLite
  metricas.py     matriz de confusão, métricas, bootstrap, McNemar, Holm, calibração
  feedback.py     bloco determinístico + parágrafos por LLM (uma chamada por gabarito)
  coerencia.py    checagem de coerência do feedback e amostra para conferência manual
avaliacao/        avaliação fictícia (enunciados, gabarito e justificativas)
prompts/          leitura_v1 (RA em grade), leitura_v2 (em uso), leitura_v3 (descartado), feedback_v1
dados/piloto_v12/ conjunto dos pilotos 4 e 5 (gerador 1.2.0; não gerar de novo)
```

## Histórico dos pilotos

| Piloto | Conjunto | O que testou | Decisão |
| --- | --- | --- | --- |
| 1 | `dados/piloto` (gerador 1.0.0) | 4 modelos, prompt v1 | RA em linhas; resoluções maiores; tratamento do 503 |
| 2 e 2b | `dados/piloto` (1.1.0) | prompt v2; 3.8 Flash e 3.1 Flash-Lite | 3.8 Flash trocado pelo 3.1 Flash-Lite |
| 3 | `dados/ablacao` (1.1.0) | cada fator da foto ruim isolado | rotação recalibrada; RA 1.2 |
| 4 | `dados/piloto_v12` (1.2.0) | layout 1.2; prompt v2 × v3 | layout 1.2 aprovado; prompt v2 mantido |
| 5 | `dados/piloto_v12` | Gemma com a configuração final | configuração congelada (temperatura padrão nos Gemma) |

Até a versão 1.2.0, a atribuição de RA a cada gabarito mudava a cada execução do gerador (as marcações e as imagens de um mesmo conjunto sempre foram consistentes entre si). Corrigido na 1.2.1; por isso os conjuntos antigos não devem ser gerados de novo.
