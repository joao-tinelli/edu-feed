"""Verifica a reprodutibilidade de um conjunto gerado (RNF04).

Gera de novo, numa pasta temporária, os gabaritos indicados (com a semente e a
versão registradas em avaliacao.json) e compara RA, classes e o hash SHA-256
de cada imagem com o manifest.csv original.

Uso:
    python -m edufeed.verificar dados/bateria            # confere os 5 primeiros gabaritos
    python -m edufeed.verificar dados/bateria --todos
"""
from __future__ import annotations

import argparse
import csv
import json
import sys
import tempfile
from pathlib import Path

from . import config as C
from .gerador import gerar


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("pasta", type=Path)
    ap.add_argument("--n", type=int, default=5, help="quantos gabaritos conferir (do início)")
    ap.add_argument("--todos", action="store_true")
    a = ap.parse_args()

    av = json.loads((a.pasta / "avaliacao.json").read_text(encoding="utf-8"))
    if av["versao_gerador"] != C.VERSAO_GERADOR:
        sys.exit(f"Conjunto gerado com a versão {av['versao_gerador']}; o código atual é {C.VERSAO_GERADOR}.")
    with open(a.pasta / "manifest.csv", encoding="utf-8") as f:
        orig = {l["imagem_id"]: l for l in csv.DictReader(f)}

    # a geração de cada folha usa um gerador próprio por gabarito, mas o sorteio do
    # conteúdo depende do total: regera o conjunto inteiro sem salvar as limpas
    with tempfile.TemporaryDirectory() as tmp:
        _, _, linhas = gerar(av["conjunto"], av["n_gabaritos"], Path(tmp), av["semente"], salvar_limpa=False,
                             limite=None if a.todos else a.n)
    dif = []
    for l in linhas:
        o = orig.get(l["imagem_id"])
        campos = ("ra", "classes", "sha256")
        if o is None or any(o[c] != str(l[c]) for c in campos):
            dif.append(l["imagem_id"])
    print(f"Conferidas {len(linhas)} imagens: {'todas idênticas' if not dif else f'{len(dif)} diferentes: {dif[:10]}'}")
    sys.exit(1 if dif else 0)


if __name__ == "__main__":
    main()
