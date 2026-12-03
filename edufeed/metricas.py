"""Métricas do experimento (RF24): matriz de confusão, métricas por classe,
acerto do RA, bootstrap por gabarito, McNemar exato no nível da folha,
bootstrap pareado por marcação e correção de Holm.

Uso:
    python -m edufeed.metricas --dados dados/piloto --db resultados/piloto.sqlite --saida resultados/piloto
"""
from __future__ import annotations

import argparse
import itertools
import json
import sqlite3
from pathlib import Path

import numpy as np
import pandas as pd
from scipy.stats import binomtest

from . import config as C
from .esquema import VERSAO_PROMPT, extrair_json

COLUNAS_MATRIZ = C.CLASSES + [C.SEM_LEITURA]


# ---------------------------------------------------------------------------
# Carga
# ---------------------------------------------------------------------------
def carregar(dados: Path, db: Path, versao_prompt: str = VERSAO_PROMPT,
             rotular: bool = False) -> tuple[pd.DataFrame, pd.DataFrame]:
    man = pd.read_csv(dados / "manifest.csv", dtype={"ra": str})
    con = sqlite3.connect(db)
    # só leituras que o modelo devolveu; falhas de API (503, 429, rede) não são
    # erros de leitura e ficam fora das métricas (ver disponibilidade())
    ch = pd.read_sql_query(
        "SELECT * FROM chamadas WHERE versao_prompt=? AND status='concluida' ORDER BY id",
        con, params=(versao_prompt,))
    ch = ch.groupby(["imagem_id", "modelo"]).tail(1)
    if rotular:  # compara versões de prompt como se fossem "modelos"
        ch["modelo"] = ch["modelo"] + "@" + versao_prompt
    turma = set(man["ra"])

    marc, folhas = [], []
    for _, c in ch.iterrows():
        g = man[man["imagem_id"] == c["imagem_id"]].iloc[0]
        reais = json.loads(g["classes"])
        # reprocessa a saída bruta com o validador atual (o banco guarda o texto original)
        leitura = extrair_json(c["saida_texto"])[0]
        lidos = {r["questao"]: r for r in leitura["respostas"]} if leitura else {}
        ra_lido = leitura["ra"] if leitura else None
        confs = []
        acertos = 0
        for q, real in enumerate(reais, 1):
            r = lidos.get(q)
            lido = r["marcacao"] if r else C.SEM_LEITURA
            conf = r["confianca"] if r else np.nan
            confs.append(conf)
            acertos += lido == real
            marc.append({"modelo": c["modelo"], "imagem_id": c["imagem_id"], "gabarito_id": g["gabarito_id"],
                         "nivel": g["nivel"], "questao": q, "real": real, "lido": lido, "confianca": conf,
                         "subtipo": json.loads(g["subtipos"])[q - 1], "acerto": lido == real})
        ra_ok = ra_lido == g["ra"]
        dig_ok = sum(a == b for a, b in zip(ra_lido or "", g["ra"]))
        folha_ok = ra_ok and acertos == C.N_QUESTOES
        folhas.append({
            "modelo": c["modelo"], "imagem_id": c["imagem_id"], "gabarito_id": g["gabarito_id"], "nivel": g["nivel"],
            "status": c["status"], "json_valido": bool(leitura), "ra_real": g["ra"], "ra_lido": ra_lido,
            "ra_ok": ra_ok, "ra_digitos_ok": dig_ok, "acertos": acertos, "folha_ok": folha_ok,
            "ra_conf": leitura["ra_confianca"] if leitura else np.nan,
            "conf_min": np.nanmin(confs) if leitura else np.nan,
            "lidos_especiais": sum(1 for q in lidos.values() if q["marcacao"] in (C.MULTIPLA, C.ILEGIVEL)),
            "latencia_ms": c["latencia_ms"], "tokens_entrada": c["tokens_entrada"], "tokens_saida": c["tokens_saida"],
            "tokens_raciocinio": c["tokens_raciocinio"], "custo_equivalente_usd": c["custo_equivalente_usd"],
            "model_version": c["model_version"], "turma": turma,
        })
    m, f = pd.DataFrame(marc), pd.DataFrame(folhas)
    if f.empty:
        return m, f
    # fila de revisão (RF13), por modelo e nível
    dup = f.groupby(["modelo", "nivel", "ra_lido"])["imagem_id"].transform("count") > 1
    f["ra_formato_ok"] = f["ra_lido"].fillna("").str.fullmatch(rf"[0-9]{{{C.N_DIGITOS_RA}}}")
    f["revisao"] = (~f["json_valido"]) | ~f["ra_formato_ok"] \
        | ~f.apply(lambda r: r["ra_lido"] in r["turma"], axis=1) | dup | (f["lidos_especiais"] > 0) \
        | (f["conf_min"] < C.LIMIAR_CONFIANCA_REVISAO) | (f["ra_conf"] < C.LIMIAR_CONFIANCA_REVISAO)
    f["tem_erro"] = ~f["folha_ok"]
    return m, f.drop(columns=["turma"])


# ---------------------------------------------------------------------------
# Métricas
# ---------------------------------------------------------------------------
def matriz_confusao(m: pd.DataFrame) -> pd.DataFrame:
    mat = pd.crosstab(pd.Categorical(m["real"], C.CLASSES), pd.Categorical(m["lido"], COLUNAS_MATRIZ),
                      rownames=["real"], colnames=["lido"], dropna=False)
    return mat


def por_classe(m: pd.DataFrame) -> pd.DataFrame:
    linhas = []
    for cl in C.CLASSES:
        tp = ((m["real"] == cl) & (m["lido"] == cl)).sum()
        sup = (m["real"] == cl).sum()
        prev = (m["lido"] == cl).sum()
        p = tp / prev if prev else np.nan
        r = tp / sup if sup else np.nan
        f1 = 2 * p * r / (p + r) if (p == p and r == r and p + r) else (0.0 if sup else np.nan)
        linhas.append({"classe": cl, "suporte": sup, "precisao": p, "recall": r, "f1": f1})
    return pd.DataFrame(linhas)


def _boot_ic(valores_por_gabarito: np.ndarray, pesos: np.ndarray | None, rng, B: int):
    n = len(valores_por_gabarito)
    if n == 0:
        return np.nan, np.nan
    idx = rng.integers(0, n, (B, n))
    if pesos is None:
        est = valores_por_gabarito[idx].mean(axis=1)
    else:
        est = valores_por_gabarito[idx].sum(axis=1) / pesos[idx].sum(axis=1)
    return float(np.percentile(est, 2.5)), float(np.percentile(est, 97.5))


def resumo(m: pd.DataFrame, f: pd.DataFrame, B: int, rng) -> tuple[pd.DataFrame, pd.DataFrame]:
    linhas, classes = [], []
    for (mod, niv), fs in f.groupby(["modelo", "nivel"]):
        ms = m[(m["modelo"] == mod) & (m["nivel"] == niv)]
        pc = por_classe(ms)
        pc.insert(0, "nivel", niv); pc.insert(0, "modelo", mod)
        classes.append(pc)
        ac_g = ms.groupby("gabarito_id")["acerto"].sum().to_numpy(float)
        n_g = ms.groupby("gabarito_id")["acerto"].count().to_numpy(float)
        presentes = pc[pc["suporte"] > 0]
        erros = fs["tem_erro"]
        linhas.append({
            "modelo": mod, "nivel": niv, "n_folhas": len(fs),
            "acuracia": ms["acerto"].mean(), "acuracia_ic": _boot_ic(ac_g, n_g, rng, B),
            "acuracia_balanceada": presentes["recall"].mean(), "f1_macro": presentes["f1"].mean(),
            "ra_digito": fs["ra_digitos_ok"].sum() / (C.N_DIGITOS_RA * len(fs)),
            "ra_completo": fs["ra_ok"].mean(), "ra_completo_ic": _boot_ic(fs["ra_ok"].to_numpy(float), None, rng, B),
            "folha_completa": fs["folha_ok"].mean(),
            "json_invalido": 1 - fs["json_valido"].mean(),
            "taxa_revisao": fs["revisao"].mean(),
            "fila_captura_erros": (fs["revisao"] & erros).sum() / erros.sum() if erros.sum() else np.nan,
            "fila_precisao": (fs["revisao"] & erros).sum() / fs["revisao"].sum() if fs["revisao"].sum() else np.nan,
            "latencia_p50_ms": fs["latencia_ms"].median(), "latencia_p90_ms": fs["latencia_ms"].quantile(0.9),
            "tokens_entrada_medio": fs["tokens_entrada"].mean(), "tokens_saida_medio": fs["tokens_saida"].mean(),
            "tokens_raciocinio_medio": fs["tokens_raciocinio"].mean(),
            "custo_equivalente_total_usd": fs["custo_equivalente_usd"].sum(min_count=1),
            "model_versions": ";".join(sorted({str(v) for v in fs["model_version"].dropna()})),
        })
    return pd.DataFrame(linhas), pd.concat(classes, ignore_index=True)


def holm(p: np.ndarray) -> np.ndarray:
    p = np.asarray(p, float)
    ok = ~np.isnan(p)
    pv = p[ok]
    ordem = np.argsort(pv)
    k = len(pv)
    adj = np.empty(k)
    acum = 0.0
    for i, j in enumerate(ordem):
        acum = max(acum, min((k - i) * pv[j], 1.0))
        adj[j] = acum
    out = np.full_like(p, np.nan)
    out[ok] = adj
    return out


def comparacoes(m: pd.DataFrame, f: pd.DataFrame, B: int, rng) -> pd.DataFrame:
    linhas = []
    modelos = sorted(f["modelo"].unique())
    niveis = [n for n in C.NIVEIS if n in set(f["nivel"])] + sorted(set(f["nivel"]) - set(C.NIVEIS))
    for niv in niveis:
        for m1, m2 in itertools.combinations(modelos, 2):
            f1 = f[(f["modelo"] == m1) & (f["nivel"] == niv)].set_index("gabarito_id")
            f2 = f[(f["modelo"] == m2) & (f["nivel"] == niv)].set_index("gabarito_id")
            comuns = f1.index.intersection(f2.index)
            if len(comuns) == 0:
                continue
            # McNemar exato no nível da folha
            for met in ("ra_ok", "folha_ok"):
                a, b = f1.loc[comuns, met].astype(bool), f2.loc[comuns, met].astype(bool)
                n10, n01 = int((a & ~b).sum()), int((~a & b).sum())
                p = binomtest(n10, n10 + n01, 0.5).pvalue if n10 + n01 else 1.0
                linhas.append({"nivel": niv, "modelo_1": m1, "modelo_2": m2, "metrica": met, "teste": "McNemar exato",
                               "n": len(comuns), "diferenca": a.mean() - b.mean(), "ic_inf": np.nan, "ic_sup": np.nan,
                               "so_1_acerta": n10, "so_2_acerta": n01, "p": p})
            # bootstrap pareado por gabarito na acurácia das marcações
            d = (f1.loc[comuns, "acertos"].to_numpy(float) - f2.loc[comuns, "acertos"].to_numpy(float)) / C.N_QUESTOES
            idx = rng.integers(0, len(d), (B, len(d)))
            est = d[idx].mean(axis=1)
            p = max(1.0 / B, min(1.0, 2 * min((est <= 0).mean(), (est >= 0).mean()))) if d.any() else 1.0  # piso 1/B
            linhas.append({"nivel": niv, "modelo_1": m1, "modelo_2": m2, "metrica": "acuracia_marcacao",
                           "teste": "bootstrap pareado", "n": len(comuns), "diferenca": d.mean(),
                           "ic_inf": np.percentile(est, 2.5), "ic_sup": np.percentile(est, 97.5),
                           "so_1_acerta": np.nan, "so_2_acerta": np.nan, "p": p})
    df = pd.DataFrame(linhas)
    if not df.empty:
        df["p_holm"] = holm(df["p"].to_numpy())
    return df


def contra_referencia(f: pd.DataFrame, ref: str, B: int, rng) -> pd.DataFrame:
    """Ablação: cada nível contra o nível de referência, dentro do mesmo modelo,
    pareado por gabarito (bootstrap da diferença)."""
    linhas = []
    for mod, fm in f.groupby("modelo"):
        r = fm[fm["nivel"] == ref].set_index("gabarito_id")
        if r.empty:
            continue
        for niv, fn in fm[fm["nivel"] != ref].groupby("nivel"):
            fn = fn.set_index("gabarito_id")
            comuns = r.index.intersection(fn.index)
            if len(comuns) == 0:
                continue
            for met, den in (("acertos", C.N_QUESTOES), ("ra_digitos_ok", C.N_DIGITOS_RA)):
                d = (fn.loc[comuns, met].to_numpy(float) - r.loc[comuns, met].to_numpy(float)) / den
                est = d[rng.integers(0, len(d), (B, len(d)))].mean(axis=1)
                p = max(1.0 / B, min(1.0, 2 * min((est <= 0).mean(), (est >= 0).mean()))) if d.any() else 1.0
                linhas.append({"modelo": mod, "nivel": niv, "referencia": ref,
                               "metrica": "acuracia_marcacao" if met == "acertos" else "ra_digito",
                               "n": len(comuns), "valor_ref": r.loc[comuns, met].mean() / den,
                               "valor": fn.loc[comuns, met].mean() / den, "diferenca": d.mean(),
                               "ic_inf": np.percentile(est, 2.5), "ic_sup": np.percentile(est, 97.5), "p": p})
    return pd.DataFrame(linhas)


def disponibilidade(db: Path, versao_prompt: str = VERSAO_PROMPT) -> pd.DataFrame:
    """Requisições por modelo e resultado HTTP (inclui 503 e 429)."""
    con = sqlite3.connect(db)
    d = pd.read_sql_query(
        "SELECT modelo, COUNT(*) AS requisicoes, SUM(http_status=200) AS ok_200, SUM(http_status=503) AS e503,"
        " SUM(http_status=429) AS e429, SUM(http_status IS NULL) AS rede,"
        " SUM(http_status NOT IN (200,429,503)) AS outros,"
        " COUNT(DISTINCT CASE WHEN status='concluida' THEN imagem_id END) AS imagens_concluidas"
        " FROM chamadas WHERE versao_prompt=? GROUP BY modelo", con, params=(versao_prompt,))
    d["taxa_503"] = d["e503"] / d["requisicoes"]
    return d


def calibracao(m: pd.DataFrame) -> pd.DataFrame:
    faixas = [0, 0.5, 0.7, 0.8, 0.9, 0.95, 1.0001]
    mm = m.dropna(subset=["confianca"]).copy()
    mm["faixa"] = pd.cut(mm["confianca"], faixas, right=False)
    return (mm.groupby(["modelo", "faixa"], observed=True)
              .agg(n=("acerto", "size"), confianca_media=("confianca", "mean"), acuracia=("acerto", "mean"))
              .reset_index())


# ---------------------------------------------------------------------------
def _fmt_ic(v):
    return f"[{v[0]:.3f}; {v[1]:.3f}]" if isinstance(v, tuple) and v[0] == v[0] else "—"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dados", type=Path, required=True)
    ap.add_argument("--db", type=Path, required=True)
    ap.add_argument("--saida", type=Path, required=True)
    ap.add_argument("--bootstrap", type=int, default=2000)
    ap.add_argument("--semente", type=int, default=12345)
    ap.add_argument("--prompts", default=VERSAO_PROMPT,
                    help="versões de prompt separadas por vírgula; com mais de uma, o modelo vira modelo@versão")
    ap.add_argument("--referencia", help="ablação: compara cada nível com este (ex.: a0_base)")
    a = ap.parse_args()
    rng = np.random.default_rng(a.semente)
    a.saida.mkdir(parents=True, exist_ok=True)

    versoes = [v.strip() for v in a.prompts.split(",")]
    rot = len(versoes) > 1
    disp = pd.concat([disponibilidade(a.db, v).assign(modelo=lambda d, v=v: d["modelo"] + ("@" + v if rot else ""))
                      for v in versoes], ignore_index=True)
    a.saida.mkdir(parents=True, exist_ok=True)
    disp.to_csv(a.saida / "disponibilidade.csv", index=False)
    partes = [carregar(a.dados, a.db, v, rot) for v in versoes]
    m = pd.concat([x[0] for x in partes], ignore_index=True)
    f = pd.concat([x[1] for x in partes], ignore_index=True)
    if f.empty:
        print("Nenhuma leitura concluída no banco.")
        return
    m.to_csv(a.saida / "marcacoes.csv", index=False)
    f.to_csv(a.saida / "folhas.csv", index=False)
    res, pc = resumo(m, f, a.bootstrap, rng)
    res_csv = res.copy()
    for col in ("acuracia_ic", "ra_completo_ic"):
        res_csv[col + "_inf"] = res_csv[col].map(lambda v: v[0])
        res_csv[col + "_sup"] = res_csv[col].map(lambda v: v[1])
    res_csv.drop(columns=["acuracia_ic", "ra_completo_ic"]).to_csv(a.saida / "metricas.csv", index=False)
    pc.to_csv(a.saida / "metricas_por_classe.csv", index=False)
    comp = comparacoes(m, f, a.bootstrap, rng)
    comp.to_csv(a.saida / "comparacoes.csv", index=False)
    calibracao(m).to_csv(a.saida / "calibracao.csv", index=False)

    md = ["# Resultados", "", f"Prompt: `{', '.join(versoes)}` · bootstrap B={a.bootstrap} (reamostragem por gabarito)", "",
          "## Disponibilidade da API", "", "| Modelo | Requisições | 200 | 503 | 429 | Rede | Outros | Imagens concluídas |",
          "|---|---|---|---|---|---|---|---|"]
    md += [f"| {r.modelo} | {r.requisicoes} | {r.ok_200} | {r.e503} | {r.e429} | {r.rede} | {r.outros} | "
           f"{r.imagens_concluidas} |" for _, r in disp.iterrows()]
    md += ["", "## Leitura (só imagens com resposta do modelo)", ""]
    md += ["| Modelo | Nível | Folhas | Acurácia [IC95] | Ac. bal. | F1 macro | RA dígito | RA completo [IC95] | "
           "Folha 100% | JSON inválido | Revisão | Fila capta erros | Lat. p90 (ms) | Tokens in/out/think |",
           "|---|---|---|---|---|---|---|---|---|---|---|---|---|---|"]
    ordem = {n: i for i, n in enumerate(C.NIVEIS + sorted(set(res['nivel']) - set(C.NIVEIS)))}
    for _, r in res.sort_values(["modelo", "nivel"], key=lambda s: s.map(ordem) if s.name == "nivel" else s).iterrows():
        md.append(f"| {r.modelo} | {r.nivel} | {r.n_folhas} | {r.acuracia:.3f} {_fmt_ic(r.acuracia_ic)} | "
                  f"{r.acuracia_balanceada:.3f} | {r.f1_macro:.3f} | {r.ra_digito:.3f} | "
                  f"{r.ra_completo:.3f} {_fmt_ic(r.ra_completo_ic)} | {r.folha_completa:.3f} | {r.json_invalido:.3f} | "
                  f"{r.taxa_revisao:.3f} | {r.fila_captura_erros:.3f} | {r.latencia_p90_ms:.0f} | "
                  f"{r.tokens_entrada_medio:.0f}/{r.tokens_saida_medio:.0f}/{r.tokens_raciocinio_medio:.0f} |")
    for (mod, niv), ms in m.groupby(["modelo", "nivel"]):
        mat = matriz_confusao(ms)
        mat.to_csv(a.saida / f"matriz_{mod}_{niv}.csv")
        md += ["", f"## Matriz de confusão — {mod} — {niv}", "", "| real \\ lido | " + " | ".join(mat.columns) + " |",
               "|---" * (len(mat.columns) + 1) + "|"]
        md += [f"| {idx} | " + " | ".join(str(v) for v in row) + " |" for idx, row in mat.iterrows()]
    if not comp.empty:
        md += ["", "## Comparações pareadas (p ajustado por Holm)", "",
               "| Nível | Modelo 1 | Modelo 2 | Métrica | Teste | Diferença | p | p Holm |", "|---|---|---|---|---|---|---|---|"]
        md += [f"| {r.nivel} | {r.modelo_1} | {r.modelo_2} | {r.metrica} | {r.teste} | {r.diferenca:+.3f} | "
               f"{r.p:.4f} | {r.p_holm:.4f} |" for _, r in comp.iterrows()]
    if a.referencia:
        ab = contra_referencia(f, a.referencia, a.bootstrap, rng)
        ab.to_csv(a.saida / "ablacao.csv", index=False)
        md += ["", f"## Ablação: diferença contra `{a.referencia}` (mesmo modelo, pareado por gabarito)", "",
               "| Modelo | Variante | Métrica | Referência | Variante | Diferença [IC95] | p |",
               "|---|---|---|---|---|---|---|"]
        md += [f"| {r.modelo} | {r.nivel} | {r.metrica} | {r.valor_ref:.3f} | {r.valor:.3f} | "
               f"{r.diferenca:+.3f} [{r.ic_inf:+.3f}; {r.ic_sup:+.3f}] | {r.p:.4f} |" for _, r in ab.iterrows()]
    (a.saida / "resumo.md").write_text("\n".join(md) + "\n", encoding="utf-8")
    print("\n".join(md[:14 + len(disp) + len(res)]))
    print(f"\nArquivos em {a.saida}")


if __name__ == "__main__":
    main()
