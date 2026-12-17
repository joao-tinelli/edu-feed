"""Decomposição da coerência do feedback: coerência real ≈ acurácia da leitura × fidelidade.

Lê resultados/coerencia/coerencia_por_questao.csv e grava resultados/coerencia/coer_resumo.csv
com, por fonte (modelo de leitura ou controle) e nível: leitura_certa, fidelidade
(só questões com feedback), real e o produto leitura × fidelidade.

Uso: python -m edufeed.decomposicao_feedback [--entrada ...] [--saida ...]
"""
import argparse

import pandas as pd


def resumir(d: pd.DataFrame) -> pd.DataFrame:
    g = d.groupby(["fonte", "nivel"])
    r = pd.DataFrame({
        "leitura_certa": g["leitura_certa"].mean(),
        "fidelidade": d[d["status"] != "sem_leitura"].groupby(["fonte", "nivel"])["fidelidade"].mean(),
        "real": g["real_ok"].mean(),
    }).reset_index()
    r["produto"] = r["leitura_certa"] * r["fidelidade"]
    return r


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--entrada", default="resultados/coerencia/coerencia_por_questao.csv")
    ap.add_argument("--saida", default="resultados/coerencia/coer_resumo.csv")
    args = ap.parse_args()
    r = resumir(pd.read_csv(args.entrada))
    r.to_csv(args.saida, index=False)
    print(r.round(3).to_string(index=False))
    print("diferença máxima |real - produto|:", round(float((r["real"] - r["produto"]).abs().max()), 4))


if __name__ == "__main__":
    main()
