"""Degradação sintética parametrizada (RF22), na ordem de uma câmera real:
perspectiva e composição sobre o fundo -> iluminação e sombra -> desfoque ->
ruído -> redução de resolução -> compressão JPEG.
"""
from __future__ import annotations

import math

import cv2
import numpy as np

from . import config as C


def _u(rng, faixa):
    return float(rng.uniform(*faixa))


def _fundo(rng, w, h) -> np.ndarray:
    """Mesa: cor de base + variação de baixa frequência + grão."""
    base = np.array(rng.choice([[120, 95, 70], [150, 125, 95], [95, 95, 100], [170, 165, 155]]), np.float32)
    peq = rng.normal(0, 18, (max(h // 64, 2), max(w // 64, 2), 1)).astype(np.float32)
    var = cv2.resize(peq, (w, h), interpolation=cv2.INTER_CUBIC)[..., None]
    grao = rng.normal(0, 4, (h, w, 1)).astype(np.float32)
    return np.clip(base[None, None, :] + var + grao, 0, 255)


def _perspectiva(rng, folha: np.ndarray, p: dict, params: dict):
    h, w = folha.shape[:2]
    ang = _u(rng, p["rotacao_graus"]) * rng.choice([-1, 1])
    frac = _u(rng, p["perspectiva_frac"])
    params["rotacao_graus"] = round(ang, 2)
    params["perspectiva_frac"] = round(frac, 4)

    src = np.float32([[0, 0], [w, 0], [w, h], [0, h]])
    # canto a canto: deslocamento aleatório proporcional ao lado (efeito trapézio)
    jit = rng.uniform(-frac, frac, (4, 2)) * np.array([w, h])
    # trapézio coerente: topo ou base "mais longe"
    if rng.random() < 0.5:
        jit[0, 0] += frac * w * 0.5; jit[1, 0] -= frac * w * 0.5
    else:
        jit[3, 0] += frac * w * 0.5; jit[2, 0] -= frac * w * 0.5
    dst = src + jit
    # rotação no plano em torno do centro
    c = dst.mean(axis=0)
    t = math.radians(ang)
    R = np.array([[math.cos(t), -math.sin(t)], [math.sin(t), math.cos(t)]])
    dst = (dst - c) @ R.T + c
    # tela que contém a folha + margem de mesa
    margem = 0.10 * max(w, h)
    mn = dst.min(axis=0) - margem
    mx = dst.max(axis=0) + margem
    dst = dst - mn
    W, H = int(mx[0] - mn[0]), int(mx[1] - mn[1])
    M = cv2.getPerspectiveTransform(src, dst.astype(np.float32))
    folha_w = cv2.warpPerspective(folha, M, (W, H), flags=cv2.INTER_LINEAR, borderValue=0)
    mask = cv2.warpPerspective(np.ones((h, w), np.float32), M, (W, H), flags=cv2.INTER_LINEAR, borderValue=0)
    fundo = _fundo(rng, W, H)
    # sombra de contato leve da folha sobre a mesa
    sombra = cv2.GaussianBlur(mask, (0, 0), 12)
    fundo = fundo * (1 - 0.25 * sombra[..., None])
    img = fundo * (1 - mask[..., None]) + folha_w * mask[..., None]
    return img, M, dst


def _corte(rng, img, M, dst, p, params):
    """Enquadramento. Na péssima, corta margens da folha sem tocar no conteúdo."""
    H, W = img.shape[:2]
    x0, y0, x1, y1 = C.caixa_conteudo()
    cont = cv2.perspectiveTransform(np.float32([[[x0, y0]], [[x1, y0]], [[x1, y1]], [[x0, y1]]]), M).reshape(-1, 2)
    cmin, cmax = cont.min(axis=0), cont.max(axis=0)
    fmin, fmax = dst.min(axis=0), dst.max(axis=0)
    if p["corte_margem"]:
        # janela entre a caixa do conteúdo e a da folha: corta parte da folha
        a = rng.uniform(0.0, 0.85, 4)
        l = cmin[0] - a[0] * (cmin[0] - fmin[0])
        t = cmin[1] - a[1] * (cmin[1] - fmin[1])
        r = cmax[0] + a[2] * (fmax[0] - cmax[0])
        b = cmax[1] + a[3] * (fmax[1] - cmax[1])
        params["corte"] = "margens"
    else:
        # foto enquadrando a folha inteira, com um pouco de mesa
        pad = rng.uniform(0.02, 0.08, 4) * max(W, H)
        l, t = fmin[0] - pad[0], fmin[1] - pad[1]
        r, b = fmax[0] + pad[2], fmax[1] + pad[3]
        params["corte"] = "nenhum"
    l, t = math.floor(max(l, 0)), math.floor(max(t, 0))
    r, b = math.ceil(min(r, W)), math.ceil(min(b, H))
    params["conteudo_intacto"] = bool(cmin[0] >= l and cmin[1] >= t and cmax[0] <= r and cmax[1] <= b)
    return img[t:b, l:r]


def _iluminacao(rng, img, p, params):
    """Campo de luz calculado em 1/8 da resolução e ampliado (suave por natureza)."""
    H, W = img.shape[:2]
    f = 8
    h, w = max(H // f, 2), max(W // f, 2)
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    # gradiente linear multiplicativo
    g = _u(rng, p["gradiente"])
    ang = rng.uniform(0, 2 * np.pi)
    proj = (xx / w - 0.5) * math.cos(ang) + (yy / h - 0.5) * math.sin(ang)
    campo = 1 - g * (proj - proj.min()) / (np.ptp(proj) + 1e-6)
    params["gradiente"] = round(g, 3)
    # sombra (semiplano com máscara)
    if p["sombra"]:
        fator = _u(rng, p["sombra"]["fator"])
        a2 = rng.uniform(0, 2 * np.pi)
        corte = rng.uniform(-0.25, 0.15)
        s = (xx / w - 0.5) * math.cos(a2) + (yy / h - 0.5) * math.sin(a2) - corte
        m = (s > 0).astype(np.float32)
        if p["sombra"]["suave"]:
            m = cv2.GaussianBlur(m, (0, 0), 0.06 * max(h, w))
        else:  # borda dura, mas sem serrilhado ao ampliar o campo
            m = cv2.GaussianBlur(m, (0, 0), 0.8)
        campo = campo * (1 - (1 - fator) * m)
        params["sombra_fator"] = round(fator, 3)
        params["sombra_suave"] = p["sombra"]["suave"]
    campo = cv2.resize(campo.astype(np.float32), (W, H), interpolation=cv2.INTER_LINEAR)
    out = img * campo[..., None]
    # brilho estourado (reflexo)
    if p["brilho_estourado"]:
        cx, cy = rng.uniform(0.2, 0.8) * w, rng.uniform(0.2, 0.8) * h
        raio = rng.uniform(0.15, 0.25) * max(w, h)
        forca = rng.uniform(80, 130)
        spot = np.exp(-(((xx - cx) ** 2 + (yy - cy) ** 2) / (2 * (raio / 2) ** 2))).astype(np.float32)
        spot = cv2.resize(spot, (W, H), interpolation=cv2.INTER_LINEAR)
        out = out + forca * spot[..., None]
        params["brilho"] = {"x": round(cx / w, 3), "y": round(cy / h, 3), "raio_frac": round(raio / max(w, h), 3),
                            "forca": round(forca, 1)}
    return np.clip(out, 0, 255)


def _desfoque(rng, img, p, params):
    usar_mov = p["blur_movimento_px"] is not None and rng.random() < 0.5
    if usar_mov:
        n = int(rng.integers(p["blur_movimento_px"][0], p["blur_movimento_px"][1] + 1))
        ang = rng.uniform(0, 180)
        k = np.zeros((n, n), np.float32)
        k[n // 2, :] = 1
        R = cv2.getRotationMatrix2D((n / 2 - 0.5, n / 2 - 0.5), ang, 1.0)
        k = cv2.warpAffine(k, R, (n, n))
        k /= k.sum()
        params["desfoque"] = {"tipo": "movimento", "px": n, "angulo": round(ang, 1)}
        return cv2.filter2D(img, -1, k)
    s = _u(rng, p["blur_gauss_sigma"])
    params["desfoque"] = {"tipo": "gaussiano", "sigma": round(s, 3)}
    return cv2.GaussianBlur(img, (0, 0), s) if s > 0.05 else img


def degradar(folha_rgb: np.ndarray, nivel: str, rng: np.random.Generator,
             perfil: dict | None = None) -> tuple[bytes, dict]:
    """Recebe a folha limpa (RGB uint8) e devolve (JPEG, parâmetros sorteados).
    `perfil` substitui as faixas do nível (usado na ablação)."""
    p = perfil if perfil is not None else C.DEGRADACAO[nivel]
    params: dict = {"nivel": nivel}
    img, M, dst = _perspectiva(rng, folha_rgb.astype(np.float32), p, params)
    img = _corte(rng, img, M, dst, p, params)
    img = _iluminacao(rng, img, p, params)
    img = _desfoque(rng, img, p, params)
    std = _u(rng, p["ruido_std"])
    params["ruido_std"] = round(std, 2)
    img = np.clip(img + rng.normal(0, std, img.shape).astype(np.float32), 0, 255)
    alvo = int(rng.integers(p["lado_maior_px"][0], p["lado_maior_px"][1] + 1))
    h, w = img.shape[:2]
    esc = alvo / max(h, w)
    img = cv2.resize(img, (max(int(w * esc), 1), max(int(h * esc), 1)), interpolation=cv2.INTER_AREA)
    params["lado_maior_px"] = alvo
    q = int(rng.integers(p["jpeg_qualidade"][0], p["jpeg_qualidade"][1] + 1))
    params["jpeg_qualidade"] = q
    ok, buf = cv2.imencode(".jpg", cv2.cvtColor(img.astype(np.uint8), cv2.COLOR_RGB2BGR), [cv2.IMWRITE_JPEG_QUALITY, q])
    assert ok
    return buf.tobytes(), params
