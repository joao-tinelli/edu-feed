"""Configuração central do piloto EduFeed (RNF09).

Tudo o que define o layout do gabarito, as classes, a degradação e os modelos
fica aqui. Os demais módulos derivam seus valores destas constantes.
"""
from __future__ import annotations

VERSAO_GERADOR = "1.2.1"  # 1.2.1: atribuição RA -> gabarito reproduzível; 1.1: RA em linhas e resoluções maiores; 1.2: RA maior e sem guias, rotação recalibrada

# ---------------------------------------------------------------------------
# Layout do gabarito (fixo no MVP)
# ---------------------------------------------------------------------------
N_QUESTOES = 10
ALTERNATIVAS = ["A", "B", "C", "D", "E"]
N_DIGITOS_RA = 7
DIGITOS = [str(d) for d in range(10)]

# Classes de marcação (linhas/colunas da matriz de confusão)
BRANCO, MULTIPLA, ILEGIVEL = "BRANCO", "MULTIPLA", "ILEGIVEL"
CLASSES = ALTERNATIVAS + [BRANCO, MULTIPLA, ILEGIVEL]
SEM_LEITURA = "SEM_LEITURA"  # JSON inválido ou questão ausente na resposta

# ---------------------------------------------------------------------------
# Sementes: o piloto NUNCA usa a semente da bateria
# ---------------------------------------------------------------------------
SEMENTE_PILOTO = 20261130
SEMENTE_BATERIA = 20270101  # congelar na fase 2

# ---------------------------------------------------------------------------
# Definição operacional das classes (fração de preenchimento = tinta média
# dentro da bolha, de 0 a 1). Ver "Definição operacional das classes".
# ---------------------------------------------------------------------------
LIMIAR_MARCADA = 0.60      # >= isto: bolha marcada
LIMIAR_VAZIA = 0.10        # <  isto: bolha vazia
FAIXA_INTERMEDIARIA = (0.25, 0.45)  # marca parcial ou fraca (ilegível)

# Proporções das classes especiais (contagens exatas no conjunto)
PROPORCOES = {BRANCO: 0.06, MULTIPLA: 0.07, ILEGIVEL: 0.07}
SUBTIPOS_ILEGIVEL = ["parcial", "fraca", "rasura", "borrao"]

# Habilidade do aluno ~ Beta(a, b): chance de acertar cada questão
HABILIDADE_BETA = (3.0, 2.0)  # média 0,6

# ---------------------------------------------------------------------------
# Folha (A4 a 300 dpi) — coordenadas em pixels da folha limpa
# ---------------------------------------------------------------------------
FOLHA_W, FOLHA_H = 2480, 3508
MARGEM_FIDUCIAL = 120
LADO_FIDUCIAL = 80

# Bloco do RA. "linhas" (v2): uma linha por posição do RA, quadrados 0 a 9 na
# horizontal, como as questões. "grade" (v1): colunas por posição, dígitos na
# vertical — no piloto de 01/12/2026 os modelos não leram o RA nesse formato.
LAYOUT_RA = "linhas"
RA_GUIAS = False  # 1.1: dígitos-guia cinza dentro dos quadrados; 1.2: sem guias (cabeçalho acima e abaixo)
if LAYOUT_RA == "linhas":
    RA_DX, RA_DY = 165, 128          # entre dígitos (0..9) / entre posições (1º..7º)
    RA_X0 = FOLHA_W // 2 - int(4.5 * RA_DX) + 60   # centro do quadrado do dígito 0
    RA_Y0 = 790                      # centro da linha do 1º dígito
    RA_LADO = 84
else:
    RA_X0, RA_Y0 = 960, 760
    RA_DX, RA_DY = 130, 98
    RA_LADO = 66

Q_X0, Q_Y0 = 955, 2020           # centro da bolha (questão 1, alternativa A)
Q_DX, Q_DY = 190, 135
Q_RAIO = 40

# Região que nunca pode ser cortada (RA + questões), com folga
def caixa_conteudo(pad: int = 60) -> tuple[int, int, int, int]:
    if LAYOUT_RA == "linhas":
        ra_x0, ra_x1 = RA_X0 - 230, RA_X0 + 9 * RA_DX + 80
        ra_y0 = RA_Y0 - 160
    else:
        ra_x0, ra_x1 = RA_X0 - 260, RA_X0 + (N_DIGITOS_RA - 1) * RA_DX + 80
        ra_y0 = RA_Y0 - 140
    x0 = min(ra_x0, Q_X0 - 260)
    x1 = max(ra_x1, Q_X0 + (len(ALTERNATIVAS) - 1) * Q_DX + 80)
    y1 = Q_Y0 + (N_QUESTOES - 1) * Q_DY + 60
    return x0 - pad, ra_y0 - pad, x1 + pad, y1 + pad

# ---------------------------------------------------------------------------
# Degradação por nível (faixas sem sobreposição)
# ---------------------------------------------------------------------------
NIVEIS = ["boa", "ruim", "pessima"]
DEGRADACAO = {
    "boa": {
        "rotacao_graus": (0.0, 3.0),        # 1.2: ablação mostrou perda a partir de ~9°
        "perspectiva_frac": (0.0, 0.02),
        "corte_margem": False,
        "blur_gauss_sigma": (0.0, 0.5),
        "blur_movimento_px": None,
        "ruido_std": (0.0, 3.0),
        "jpeg_qualidade": (88, 92),
        "gradiente": (0.0, 0.08),
        "sombra": None,
        "brilho_estourado": False,
        "lado_maior_px": (2400, 3000),
    },
    "ruim": {
        "rotacao_graus": (3.5, 7.0),
        "perspectiva_frac": (0.03, 0.06),
        "corte_margem": False,
        "blur_gauss_sigma": (1.0, 2.0),
        "blur_movimento_px": (5, 9),
        "ruido_std": (5.0, 10.0),
        "jpeg_qualidade": (50, 70),
        "gradiente": (0.15, 0.30),
        "sombra": {"fator": (0.75, 0.85), "suave": True},
        "brilho_estourado": False,
        "lado_maior_px": (1400, 1700),
    },
    "pessima": {
        "rotacao_graus": (7.5, 12.0),
        "perspectiva_frac": (0.07, 0.12),
        "corte_margem": True,
        "blur_gauss_sigma": (2.5, 4.0),
        "blur_movimento_px": (11, 17),
        "ruido_std": (12.0, 20.0),
        "jpeg_qualidade": (20, 40),
        "gradiente": (0.30, 0.45),
        "sombra": {"fator": (0.50, 0.65), "suave": False},
        "brilho_estourado": True,
        "lado_maior_px": (900, 1100),
    },
}

# ---------------------------------------------------------------------------
# Modelos (IDs fixos, sem aliases) — cotas do tier gratuito em 30/11/2026
# temperatura=None => não envia (usa o padrão do provedor)
# preco_usd_m = (entrada, saida) por milhão de tokens no tier pago padrão,
# usado só para o "custo equivalente". None = não informado.
# ---------------------------------------------------------------------------
MODELOS = {
    "gemma-4-31b-it": {
        "rotulo": "Gemma 4 31B (densa)",
        "rpm": 30, "tpm": 16_000, "rpd": 14_400,
        "temperatura": None,          # decidir no piloto: None ou 0.0
        "thinking_level": "minimal",
        "media_resolution": None,
        "tokens_entrada_estimados": 1_300,
        "preco_usd_m": None,
    },
    "gemma-4-26b-a4b-it": {
        "rotulo": "Gemma 4 26B A4B (MoE)",
        "rpm": 30, "tpm": 16_000, "rpd": 14_400,
        "temperatura": None,
        "thinking_level": "minimal",
        "media_resolution": None,
        "tokens_entrada_estimados": 1_300,
        "preco_usd_m": None,
    },
    "gemini-3.5-flash-lite": {
        "rotulo": "Gemini 3.5 Flash-Lite",
        "rpm": 15, "tpm": 250_000, "rpd": 500,
        "temperatura": None,          # Gemini 3: manter padrão 1.0
        "thinking_level": "minimal",
        "media_resolution": "media_resolution_high",
        "tokens_entrada_estimados": 1_700,
        "preco_usd_m": None,          # preencher com a página de preços
    },
    "gemini-3.1-flash-lite": {
        "rotulo": "Gemini 3.1 Flash-Lite",
        "rpm": 15, "tpm": 250_000, "rpd": 500,
        "temperatura": None,          # Gemini 3: manter padrão 1.0
        "thinking_level": "minimal",
        "media_resolution": "media_resolution_high",
        "tokens_entrada_estimados": 1_800,
        "preco_usd_m": None,          # preencher com a página de preços
        # desligamento previsto a partir de 07/05/2027: concluir a bateria antes
    },
    # Fora do experimento desde o piloto 2 (02/12/2026): com 20 RPD e ~89% de
    # respostas 503 (que também consomem a cota), leu 2 de 18 imagens numa noite.
    "gemini-3.8-flash": {
        "rotulo": "Gemini 3.8 Flash",
        "rpm": 5, "tpm": 250_000, "rpd": 20,
        "temperatura": None,
        "thinking_level": "low",
        "media_resolution": "media_resolution_high",
        "tokens_entrada_estimados": 1_700,
        # padrão até 31/12/2026: (0.75, 3.75); a partir de 01/01/2027: (1.50, 7.50)
        "preco_usd_m": {"2026": (0.75, 3.75), "2027": (1.50, 7.50)},
    },
}
MARGEM_COTA = 0.10          # usa no máximo 90% de cada cota
MAX_TENTATIVAS = 3          # RNF03
MAX_TOKENS_SAIDA = 4096
LIMIAR_CONFIANCA_REVISAO = 0.70

API_URL = "https://generativelanguage.googleapis.com/v1beta/models/{modelo}:generateContent"
