"""Piloto de ablação: qual fator da "foto ruim" derruba a leitura?

Parte das folhas limpas do piloto (mesmos gabaritos e ground truth) e gera
variantes em que cada fator da foto ruim é aplicado SOZINHO sobre a foto boa,
mais uma varredura só de rotação. Os resultados entram nas métricas como
"níveis" (um por variante).

Uso:
    python -m edufeed.ablacao --piloto dados/piloto --saida dados/ablacao
"""
from __future__ import annotations

import argparse
import copy
import csv
import hashlib
import json
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from . import config as C
from .degradacao import degradar
from .folha import FONTE

SEMENTE_ABLACAO = 20261202
VERSAO_ABLACAO = "1.0.0"

# Perfis congelados como no piloto 3 (gerador 1.1.0): a "ruim" daquela versão tinha
# rotação de 5° a 12°. Não seguem mudanças posteriores de config.py.
BOA = copy.deepcopy(C.DEGRADACAO["boa"])
BOA["rotacao_graus"] = (0.0, 3.0)
RUIM = copy.deepcopy(C.DEGRADACAO["ruim"])
RUIM["rotacao_graus"] = (5.0, 12.0)


def _boa_com(**chaves_da_ruim) -> dict:
    p = copy.deepcopy(BOA)
    for k in chaves_da_ruim:
        p[k] = copy.deepcopy(RUIM[k])
    return p


def _ruim_com_geometria_boa() -> dict:
    p = copy.deepcopy(RUIM)
    p["rotacao_graus"] = BOA["rotacao_graus"]
    p["perspectiva_frac"] = BOA["perspectiva_frac"]
    return p


def _rotacao_fixa(graus: float) -> dict:
    p = copy.deepcopy(BOA)
    p["rotacao_graus"] = (graus, graus)
    return p


# nome da variante -> (descrição, perfil de degradação)
VARIANTES: dict[str, tuple[str, dict]] = {
    "a0_base":               ("foto boa (referência)", copy.deepcopy(BOA)),
    "a1_geometria":          ("boa + rotação e perspectiva da ruim", _boa_com(rotacao_graus=1, perspectiva_frac=1)),
    "a2_desfoque":           ("boa + desfoque da ruim", _boa_com(blur_gauss_sigma=1, blur_movimento_px=1)),
    "a3_ruido_jpeg":         ("boa + ruído e JPEG da ruim", _boa_com(ruido_std=1, jpeg_qualidade=1)),
    "a4_iluminacao":         ("boa + gradiente e sombra da ruim", _boa_com(gradiente=1, sombra=1)),
    "a5_resolucao":          ("boa + resolução da ruim", _boa_com(lado_maior_px=1)),
    "a6_ruim_sem_geometria": ("ruim com rotação e perspectiva da boa", _ruim_com_geometria_boa()),
    "a7_ruim":               ("ruim completa (referência)", copy.deepcopy(RUIM)),
    "r03_rotacao":           ("boa com rotação de 3°", _rotacao_fixa(3.0)),
    "r06_rotacao":           ("boa com rotação de 6°", _rotacao_fixa(6.0)),
    "r09_rotacao":           ("boa com rotação de 9°", _rotacao_fixa(9.0)),
    "r12_rotacao":           ("boa com rotação de 12°", _rotacao_fixa(12.0)),
}


def gerar(piloto: Path, saida: Path, gabaritos: list[str]):
    with open(piloto / "manifest.csv", encoding="utf-8") as f:
        base = {l["gabarito_id"]: l for l in csv.DictReader(f) if l["nivel"] == "boa"}
    (saida / "imagens").mkdir(parents=True, exist_ok=True)
    (saida / "variantes.json").write_text(json.dumps(
        {"semente": SEMENTE_ABLACAO, "versao_ablacao": VERSAO_ABLACAO, "versao_gerador": C.VERSAO_GERADOR,
         "variantes": {k: {"descricao": d, "perfil": p} for k, (d, p) in VARIANTES.items()}},
        ensure_ascii=False, indent=2, default=list), encoding="utf-8")
    linhas = []
    for gid in gabaritos:
        g = base[gid]
        limpa = np.asarray(Image.open(piloto / "limpas" / f"{gid}.png").convert("RGB"))
        for iv, (nome, (_, perfil)) in enumerate(VARIANTES.items()):
            rng = np.random.default_rng([SEMENTE_ABLACAO, int(gid[1:]), iv])
            jpg, params = degradar(limpa, nome, rng, perfil=perfil)
            img_id = f"{gid}_{nome}"
            arq = f"imagens/{img_id}.jpg"
            (saida / arq).write_bytes(jpg)
            linha = dict(g)
            linha.update({"imagem_id": img_id, "nivel": nome, "arquivo": arq,
                          "sha256": hashlib.sha256(jpg).hexdigest(),
                          "params": json.dumps(params, ensure_ascii=False), "semente": SEMENTE_ABLACAO})
            linhas.append(linha)
        print(f"{gid} ok", flush=True)
    # ordem intercalada: todas as variantes de um gabarito em sequência
    with open(saida / "manifest.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=list(linhas[0].keys()))
        w.writeheader()
        w.writerows(linhas)
    _grade(saida, linhas, gabaritos[0])
    print(f"{len(linhas)} imagens em {saida}")


def _grade(saida: Path, linhas: list[dict], gid: str, cols: int = 4, lado: int = 420):
    sel = [l for l in linhas if l["gabarito_id"] == gid]
    rows = (len(sel) + cols - 1) // cols
    grade = Image.new("RGB", (cols * lado, rows * (lado + 34)), (255, 255, 255))
    d = ImageDraw.Draw(grade)
    fonte = ImageFont.truetype(FONTE, 22)
    for i, l in enumerate(sel):
        im = Image.open(saida / l["arquivo"]).convert("RGB")
        im.thumbnail((lado - 10, lado - 10))
        x, y = (i % cols) * lado, (i // cols) * (lado + 34)
        grade.paste(im, (x + 5, y + 5))
        d.text((x + 5, y + lado + 2), l["nivel"], font=fonte, fill=(0, 0, 0))
    grade.save(saida / f"grade_{gid}.jpg", quality=85)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--piloto", type=Path, default=Path("dados/piloto"))
    ap.add_argument("--saida", type=Path, default=Path("dados/ablacao"))
    ap.add_argument("--lista", type=Path, help="gabaritos (padrão: os 6 de piloto_api.txt)")
    a = ap.parse_args()
    lista = a.lista or (a.piloto / "piloto_api.txt")
    ids = sorted({l.strip().split("_")[0] for l in lista.read_text().splitlines() if l.strip()})
    gerar(a.piloto, a.saida, ids)


if __name__ == "__main__":
    main()
