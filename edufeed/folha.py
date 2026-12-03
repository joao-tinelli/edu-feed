"""Renderização da folha limpa e das marcações (tinta) com fração medida."""
from __future__ import annotations

import math

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from . import config as C

FONTE = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
FONTE_B = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"


def _fonte(tam: int, negrito: bool = False):
    try:
        return ImageFont.truetype(FONTE_B if negrito else FONTE, tam)
    except OSError:
        return ImageFont.load_default()


def centro_ra(posicao: int, digito: int) -> tuple[int, int]:
    """Centro do quadrado do dígito `digito` na posição `posicao` (0 = 1º dígito) do RA."""
    if C.LAYOUT_RA == "linhas":
        return C.RA_X0 + digito * C.RA_DX, C.RA_Y0 + posicao * C.RA_DY
    return C.RA_X0 + posicao * C.RA_DX, C.RA_Y0 + digito * C.RA_DY


def centro_questao(questao: int, alt: int) -> tuple[int, int]:
    return C.Q_X0 + alt * C.Q_DX, C.Q_Y0 + questao * C.Q_DY


def folha_base(titulo_avaliacao: str = "Avaliação fictícia — piloto") -> Image.Image:
    """Folha impressa, sem marcações."""
    img = Image.new("RGB", (C.FOLHA_W, C.FOLHA_H), (250, 250, 247))
    d = ImageDraw.Draw(img)
    m, l = C.MARGEM_FIDUCIAL, C.LADO_FIDUCIAL
    for x, y in [(m, m), (C.FOLHA_W - m - l, m), (m, C.FOLHA_H - m - l), (C.FOLHA_W - m - l, C.FOLHA_H - m - l)]:
        d.rectangle([x, y, x + l, y + l], fill=(15, 15, 15))

    d.text((C.FOLHA_W // 2, 300), "EduFeed — Folha de Respostas", font=_fonte(80, True), fill=(20, 20, 20), anchor="mm")
    d.text((C.FOLHA_W // 2, 410), titulo_avaliacao, font=_fonte(48), fill=(40, 40, 40), anchor="mm")
    d.text((C.FOLHA_W // 2, 490), "Preencha completamente o quadrado ou círculo. Use caneta preta ou azul.",
           font=_fonte(38), fill=(60, 60, 60), anchor="mm")

    # Bloco do RA
    f_lbl, f_peq = _fonte(44, True), _fonte(34)
    h = C.RA_LADO // 2
    if C.LAYOUT_RA == "linhas":
        d.text((C.RA_X0 - 230, C.RA_Y0 - C.RA_DY // 2 - 30), "RA",
               font=f_lbl, fill=(20, 20, 20), anchor="lm")
        y_rodape = C.RA_Y0 + (C.N_DIGITOS_RA - 1) * C.RA_DY + C.RA_DY // 2 + 38
        for dig in range(10):
            x, _ = centro_ra(0, dig)
            d.text((x, C.RA_Y0 - C.RA_DY // 2 - 30), str(dig), font=f_peq, fill=(60, 60, 60), anchor="mm")
            if not C.RA_GUIAS:  # cabeçalho repetido abaixo do bloco
                d.text((x, y_rodape), str(dig), font=f_peq, fill=(60, 60, 60), anchor="mm")
        for pos in range(C.N_DIGITOS_RA):
            _, y = centro_ra(pos, 0)
            if pos % 2 == 0:
                d.rectangle([C.RA_X0 - 200, y - C.RA_DY // 2, C.RA_X0 + 9 * C.RA_DX + 60, y + C.RA_DY // 2],
                            fill=(238, 238, 234))
            d.text((C.RA_X0 - 120, y), f"{pos + 1}º", font=_fonte(40, True), fill=(30, 30, 30), anchor="mm")
            for dig in range(10):
                x, _ = centro_ra(pos, dig)
                d.rectangle([x - h, y - h, x + h, y + h], outline=(70, 70, 70), width=4, fill=(252, 252, 250))
                if C.RA_GUIAS:
                    d.text((x, y), str(dig), font=_fonte(30), fill=(175, 175, 175), anchor="mm")
    else:
        d.text((C.RA_X0 - 330, C.RA_Y0 - 120), "RA", font=f_lbl, fill=(20, 20, 20), anchor="lm")
        x_esq = C.RA_X0 - 110
        x_dir = C.RA_X0 + (C.N_DIGITOS_RA - 1) * C.RA_DX + 80
        d.rectangle([x_esq, C.RA_Y0 - 150, x_dir, C.RA_Y0 + 9 * C.RA_DY + 70], outline=(60, 60, 60), width=4)
        for col in range(C.N_DIGITOS_RA):
            cx, _ = centro_ra(col, 0)
            d.text((cx, C.RA_Y0 - 95), f"{col + 1}º", font=f_peq, fill=(90, 90, 90), anchor="mm")
            for dig in range(10):
                x, y = centro_ra(col, dig)
                d.rectangle([x - h, y - h, x + h, y + h], outline=(70, 70, 70), width=4)
                d.text((x, y), str(dig), font=_fonte(30), fill=(175, 175, 175), anchor="mm")
        for dig in range(10):
            _, y = centro_ra(0, dig)
            d.text((C.RA_X0 - 70, y), str(dig), font=f_peq, fill=(60, 60, 60), anchor="mm")

    # Bloco das questões
    d.text((C.Q_X0 - 330, C.Q_Y0 - 130), "Respostas", font=f_lbl, fill=(20, 20, 20), anchor="lm")
    r = C.Q_RAIO
    for q in range(C.N_QUESTOES):
        _, y = centro_questao(q, 0)
        if q % 2 == 0:
            d.rectangle([C.Q_X0 - 280, y - C.Q_DY // 2, C.Q_X0 + 4 * C.Q_DX + 90, y + C.Q_DY // 2], fill=(238, 238, 234))
        d.text((C.Q_X0 - 170, y), f"{q + 1:02d}", font=_fonte(46, True), fill=(30, 30, 30), anchor="mm")
        for a, letra in enumerate(C.ALTERNATIVAS):
            x, _ = centro_questao(q, a)
            d.ellipse([x - r, y - r, x + r, y + r], outline=(60, 60, 60), width=4, fill=(252, 252, 250))
            d.text((x, y), letra, font=_fonte(36), fill=(160, 160, 160), anchor="mm")
    return img


# ---------------------------------------------------------------------------
# Tinta: camada alfa (0..1) com o mesmo tamanho da folha
# ---------------------------------------------------------------------------
class Tinta:
    def __init__(self, rng: np.random.Generator):
        self.rng = rng
        self.alfa = np.zeros((C.FOLHA_H, C.FOLHA_W), dtype=np.float32)
        # lápis (cinza) ou caneta (azul/preta), sorteado por folha
        tipo = rng.choice(["lapis", "caneta_preta", "caneta_azul"], p=[0.4, 0.3, 0.3])
        self.tipo = str(tipo)
        self.cor = {"lapis": (75, 75, 80), "caneta_preta": (25, 25, 30), "caneta_azul": (25, 40, 110)}[self.tipo]

    # -- primitivas ---------------------------------------------------------
    def _blob(self, cx: float, cy: float, raio: float, intensidade: float, quadrado: bool = False):
        """Mancha preenchida de borda irregular (rabisco de preenchimento)."""
        rng = self.rng
        pad = int(raio * 1.4) + 4
        x0, y0 = int(cx) - pad, int(cy) - pad
        yy, xx = np.mgrid[y0:y0 + 2 * pad, x0:x0 + 2 * pad].astype(np.float32)
        dx, dy = xx - cx, yy - cy
        if quadrado:
            ang = np.arctan2(dy, dx)
            dist = np.maximum(np.abs(dx), np.abs(dy))
        else:
            ang = np.arctan2(dy, dx)
            dist = np.hypot(dx, dy)
        fases = rng.uniform(0, 2 * np.pi, 3)
        borda = raio * (1 + 0.06 * np.sin(3 * ang + fases[0]) + 0.04 * np.sin(5 * ang + fases[1])
                        + 0.03 * np.sin(8 * ang + fases[2]))
        dentro = np.clip((borda - dist) / 2.0 + 0.5, 0, 1)
        textura = 1.0
        if self.tipo == "lapis":
            textura = rng.uniform(0.88, 1.0, dentro.shape).astype(np.float32)
        val = dentro * intensidade * textura
        self._somar(x0, y0, val)

    def _linha(self, p0, p1, espessura: float, intensidade: float):
        x0 = int(min(p0[0], p1[0]) - espessura - 2)
        y0 = int(min(p0[1], p1[1]) - espessura - 2)
        x1 = int(max(p0[0], p1[0]) + espessura + 2)
        y1 = int(max(p0[1], p1[1]) + espessura + 2)
        yy, xx = np.mgrid[y0:y1, x0:x1].astype(np.float32)
        ax, ay = p0
        bx, by = p1
        vx, vy = bx - ax, by - ay
        t = np.clip(((xx - ax) * vx + (yy - ay) * vy) / (vx * vx + vy * vy + 1e-6), 0, 1)
        dist = np.hypot(xx - (ax + t * vx), yy - (ay + t * vy))
        val = np.clip((espessura / 2 - dist) / 1.5 + 0.5, 0, 1) * intensidade
        self._somar(x0, y0, val)

    def _somar(self, x0: int, y0: int, val: np.ndarray):
        h, w = val.shape
        ys, xs = max(y0, 0), max(x0, 0)
        ye, xe = min(y0 + h, C.FOLHA_H), min(x0 + w, C.FOLHA_W)
        reg = self.alfa[ys:ye, xs:xe]
        v = val[ys - y0:ye - y0, xs - x0:xe - x0]
        # composição "over": 1 - (1-a)(1-b)
        self.alfa[ys:ye, xs:xe] = 1 - (1 - reg) * (1 - v)

    # -- marcações ----------------------------------------------------------
    def intensidade_cheia(self) -> float:
        return float(self.rng.uniform(0.80, 0.92) if self.tipo == "lapis" else self.rng.uniform(0.92, 1.0))

    def preencher(self, cx, cy, raio, quadrado=False):
        """Preenchimento completo (fração >= 0,60)."""
        f_area = self.rng.uniform(0.80, 1.0)
        self._blob(cx + self.rng.normal(0, 2), cy + self.rng.normal(0, 2),
                   raio * math.sqrt(f_area) * 1.05, self.intensidade_cheia(), quadrado)

    def parcial(self, cx, cy, raio):
        """Marca que cobre só parte da bolha (fração 0,25 a 0,45)."""
        f_area = self.rng.uniform(0.34, 0.50)
        r = raio * math.sqrt(f_area)
        ang = self.rng.uniform(0, 2 * np.pi)
        desl = raio - r
        self._blob(cx + desl * math.cos(ang) * 0.8, cy + desl * math.sin(ang) * 0.8, r, self.intensidade_cheia())

    def fraca(self, cx, cy, raio):
        """Preenchimento completo, mas muito claro (fração 0,25 a 0,45)."""
        self._blob(cx, cy, raio * 1.02, float(self.rng.uniform(0.30, 0.44)))

    def rasura(self, cx, cy, raio):
        """Resíduo de borracha + X por cima, saindo da bolha."""
        self._blob(cx, cy, raio * 0.95, float(self.rng.uniform(0.18, 0.28)))
        e = raio * self.rng.uniform(1.15, 1.35)
        esp = self.rng.uniform(7, 11)
        it = self.intensidade_cheia()
        self._linha((cx - e, cy - e), (cx + e, cy + e), esp, it)
        self._linha((cx - e, cy + e), (cx + e, cy - e), esp, it)

    def borrao(self, cx1, cy, cx2, raio):
        """Mancha alongada entre duas bolhas vizinhas."""
        meio = (cx1 + cx2) / 2
        semi = (cx2 - cx1) / 2 + raio * 0.35
        pad = int(semi + raio) + 4
        x0, y0 = int(meio) - pad, int(cy) - pad
        yy, xx = np.mgrid[y0:y0 + 2 * pad, x0:x0 + 2 * pad].astype(np.float32)
        d = ((xx - meio) / semi) ** 2 + ((yy - cy) / (raio * 0.55)) ** 2
        val = np.clip((1 - d) * 3, 0, 1) * float(self.rng.uniform(0.45, 0.65))
        self._somar(x0, y0, val)

    def ponto_solto(self, cx, cy, raio):
        """Pequena sujeira dentro de uma bolha em branco (fração < 0,05)."""
        a = self.rng.uniform(0, 2 * np.pi)
        self._blob(cx + raio * 0.5 * math.cos(a), cy + raio * 0.5 * math.sin(a), raio * 0.12, 0.6)

    # -- medição ------------------------------------------------------------
    def fracao_circulo(self, cx, cy, raio) -> float:
        r = int(raio) - 4  # interior, sem a borda impressa
        yy, xx = np.mgrid[-r:r + 1, -r:r + 1]
        mask = xx ** 2 + yy ** 2 <= r * r
        reg = self.alfa[int(cy) - r:int(cy) + r + 1, int(cx) - r:int(cx) + r + 1]
        return float(reg[mask].mean())

    def fracao_quadrado(self, cx, cy, lado) -> float:
        h = int(lado // 2) - 4
        reg = self.alfa[int(cy) - h:int(cy) + h + 1, int(cx) - h:int(cx) + h + 1]
        return float(reg.mean())

    def aplicar(self, folha: Image.Image) -> Image.Image:
        base = np.asarray(folha, dtype=np.float32)
        a = self.alfa[..., None]
        cor = np.array(self.cor, dtype=np.float32)[None, None, :]
        out = base * (1 - a) + cor * a
        return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8))
