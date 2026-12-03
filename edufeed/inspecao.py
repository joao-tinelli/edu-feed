"""Grades de inspeção visual (antes de gerar a bateria).

Gera, na pasta do conjunto:
  inspecao/grade_<nivel>.jpg   -> miniaturas das imagens de cada nível
  inspecao/casos_especiais.jpg -> recortes das questões em branco, múltiplas e
                                  ilegíveis (folha limpa), com a fração medida

Uso: python -m edufeed.inspecao dados/piloto
"""
from __future__ import annotations

import csv
import json
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

from . import config as C
from .folha import FONTE, centro_questao


def _f(t):
    return ImageFont.truetype(FONTE, t)


def grade_nivel(pasta: Path, linhas: list[dict], nivel: str, cols: int = 6, lado: int = 330):
    sel = [l for l in linhas if l["nivel"] == nivel][:30]
    rows = (len(sel) + cols - 1) // cols
    grade = Image.new("RGB", (cols * lado, rows * (lado + 30)), (255, 255, 255))
    d = ImageDraw.Draw(grade)
    for i, l in enumerate(sel):
        im = Image.open(pasta / l["arquivo"]).convert("RGB")
        im.thumbnail((lado - 10, lado - 10))
        x, y = (i % cols) * lado, (i // cols) * (lado + 30)
        grade.paste(im, (x + 5, y + 5))
        d.text((x + 5, y + lado), l["imagem_id"], font=_f(20), fill=(0, 0, 0))
    grade.save(pasta / "inspecao" / f"grade_{nivel}.jpg", quality=85)


def casos_especiais(pasta: Path, linhas: list[dict], max_casos: int = 60):
    casos = []
    for l in linhas:
        if l["nivel"] != "boa":
            continue
        classes, subs, fr = json.loads(l["classes"]), json.loads(l["subtipos"]), json.loads(l["fracoes"])
        for q, cl in enumerate(classes):
            if cl in (C.BRANCO, C.MULTIPLA, C.ILEGIVEL):
                casos.append((l["gabarito_id"], q, cl, subs[q], fr[q]))
    casos.sort(key=lambda c: (c[2], str(c[3])))
    casos = casos[:max_casos]
    w_rec, h_rec = 1000, 120
    out = Image.new("RGB", (w_rec + 520, len(casos) * (h_rec + 10) + 10), (255, 255, 255))
    d = ImageDraw.Draw(out)
    cache: dict[str, Image.Image] = {}
    for i, (gid, q, cl, sub, fr) in enumerate(casos):
        if gid not in cache:
            cache[gid] = Image.open(pasta / "limpas" / f"{gid}.png").convert("RGB")
        x0, y = centro_questao(q, 0)
        rec = cache[gid].crop((x0 - 230, y - 65, x0 + 4 * C.Q_DX + 80, y + 65)).resize((w_rec, h_rec))
        yy = 10 + i * (h_rec + 10)
        out.paste(rec, (0, yy))
        rot = f"{gid} Q{q + 1:02d}  {cl}{'/' + sub if sub else ''}"
        d.text((w_rec + 15, yy + 15), rot, font=_f(24), fill=(0, 0, 0))
        d.text((w_rec + 15, yy + 55), "fr: " + " ".join(f"{v:.2f}" for v in fr), font=_f(22), fill=(80, 80, 80))
    out.save(pasta / "inspecao" / "casos_especiais.jpg", quality=85)


def main(pasta: Path):
    (pasta / "inspecao").mkdir(exist_ok=True)
    with open(pasta / "manifest.csv", encoding="utf-8") as f:
        linhas = list(csv.DictReader(f))
    for n in C.NIVEIS:
        grade_nivel(pasta, linhas, n)
    if (pasta / "limpas").exists():
        casos_especiais(pasta, linhas)
    print("Inspeção gerada em", pasta / "inspecao")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
