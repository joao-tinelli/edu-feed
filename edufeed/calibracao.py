"""Calibração da confiança declarada pelos VLMs (bateria).

Lê resultados/bateria/marcacoes.csv e grava resultados/bateria/calibracao_resumo.csv com,
por modelo e nível: n, confiança média, acurácia, excesso de confiança, ECE (6 faixas),
AUROC da confiança para detectar erro, fração com confiança >= 0,95, acurácia nessa faixa
e fração dos erros lidos com confiança >= 0,9.

Uso: python -m edufeed.calibracao [--entrada resultados/bateria/marcacoes.csv]
                                  [--saida resultados/bateria/calibracao_resumo.csv]
"""
import argparse

import numpy as np
import pandas as pd
from scipy.stats import rankdata

FAIXAS = [0, 0.5, 0.7, 0.8, 0.9, 0.95, 1.0001]  # [0;0,5), [0,5;0,7), ..., [0,95;1]


def auroc(erro: np.ndarray, escore: np.ndarray) -> float:
    """AUROC (Mann-Whitney) de `escore` para separar erro (1) de acerto (0)."""
    pos, neg = escore[erro == 1], escore[erro == 0]
    if len(pos) == 0 or len(neg) == 0:
        return float("nan")
    r = rankdata(np.concatenate([pos, neg]))
    return (r[: len(pos)].sum() - len(pos) * (len(pos) + 1) / 2) / (len(pos) * len(neg))


def ece(conf: np.ndarray, acerto: np.ndarray) -> float:
    b = np.digitize(conf, FAIXAS) - 1
    total = 0.0
    for k in range(len(FAIXAS) - 1):
        m = b == k
        if m.any():
            total += abs(conf[m].mean() - acerto[m].mean()) * m.sum()
    return total / len(conf)


def resumir(marcacoes: pd.DataFrame) -> pd.DataFrame:
    m = marcacoes.dropna(subset=["confianca"])
    linhas = []
    for (modelo, nivel), g in m.groupby(["modelo", "nivel"]):
        c = g["confianca"].to_numpy(dtype=float)
        a = g["acerto"].astype(int).to_numpy()
        alta = c >= 0.95
        linhas.append(dict(
            modelo=modelo, nivel=nivel, n=len(c),
            conf_media=c.mean(), acuracia=a.mean(), excesso=c.mean() - a.mean(),
            ece=ece(c, a), auroc_erro=auroc(1 - a, 1 - c),
            frac_conf_ge_095=alta.mean(),
            acc_conf_ge_095=a[alta].mean() if alta.any() else float("nan"),
            erros_com_conf_ge_09=((a == 0) & (c >= 0.9)).sum() / max((a == 0).sum(), 1),
        ))
    return pd.DataFrame(linhas)


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--entrada", default="resultados/bateria/marcacoes.csv")
    ap.add_argument("--saida", default="resultados/bateria/calibracao_resumo.csv")
    args = ap.parse_args()
    r = resumir(pd.read_csv(args.entrada))
    r.to_csv(args.saida, index=False)
    print(r.round(3).to_string(index=False))


if __name__ == "__main__":
    main()
