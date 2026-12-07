"""Checagem de coerência do feedback (Plano de avaliação: "Qualidade do feedback").

Métricas por questão e por feedback completo (as 10 questões coerentes), por
fonte (modelo de leitura ou controle) e por nível:

  fidelidade : coerência com a LEITURA recebida (qualidade da geração)
  real       : coerência com a marcação REAL (efeito ponta a ponta)

Regras de uma questão coerente (em relação a uma referência de marcação):
  1. JSON válido;
  2. "marcada", "correta" e "resultado" iguais aos esperados;
  3. o texto só cita letras permitidas (a correta e, se for letra, a marcada);
  4. o texto não afirma acerto quando o resultado não é ACERTOU, nem erro quando é.

Também gera a amostra estratificada para a conferência manual de contradição
com as justificativas (amostra_manual.csv + criterios_manual.md).

Uso:
    python -m edufeed.coerencia --dados dados/bateria --db resultados/feedback.sqlite --saida resultados/coerencia
"""
from __future__ import annotations

import argparse
import csv
import json
import re
import sqlite3
from contextlib import closing
from pathlib import Path

import numpy as np
import pandas as pd

from . import config as C
from .feedback import (ACERTOU, AVALIACAO_PADRAO, CONTROLE, ERROU, SEM_RESPOSTA, VERSAO_PROMPT_FEEDBACK,
                       carregar_avaliacao, extrair_feedback, resultado_esperado, verificar_blocos)

# Menções de alternativas: "alternativa(s) B [e D]", "letra B", "opção B", "(B)", "B)" e "a/da/na/pela B".
_LETRA = "ABCDE"
RE_LISTA_MENCAO = re.compile(
    rf"""\b(?i:alternativas?|letras?|op[çc](?:[ãa]o|[õo]es)|itens?|respostas?)"""
    rf"""(\s*["'“”‘’(]?[{_LETRA}]["'“”‘’)]?(?![\wÀ-ÿ])"""
    rf"""(?:\s*(?:,|(?i:\be\b|\bou\b|\bnem\b))\s*["'“”‘’(]?[{_LETRA}]["'“”‘’)]?(?![\wÀ-ÿ]))*)"""
)
RE_MENCAO = re.compile(
    rf"(?:\(([{_LETRA}])\)"
    rf"|(?<![\wÀ-ÿ])([{_LETRA}])\)"
    rf"|\b(?:a|à|da|na|pela)\s+([{_LETRA}])(?![\wÀ-ÿ]))"
)
RE_AFIRMA_ACERTO = re.compile(
    r"(?<!n[ãa]o )(?<!nem )(?<!nunca )\b(parab[ée]ns|voc[êe] acertou|acertou (a|esta|essa) quest[ãa]o|"
    r"sua resposta est[áa] correta|voc[êe] marcou a (alternativa )?correta)\b", re.I)
RE_AFIRMA_ERRO = re.compile(
    r"(?<!n[ãa]o )(?<!nem )(?<!nunca )\b(voc[êe] errou|errou (a|esta|essa) quest[ãa]o|"
    r"sua resposta est[áa] (errada|incorreta)|marcou (uma )?alternativa (errada|incorreta))\b", re.I)


def letras_citadas(texto: str) -> set[str]:
    out = {g for m in RE_MENCAO.finditer(texto) for g in m.groups() if g}
    for m in RE_LISTA_MENCAO.finditer(texto):
        out.update(re.findall(f"[{_LETRA}]", m.group(1)))
    return out


def checar_item(fb: dict | None, ref_marcada: str, correta: str) -> dict:
    """Coerência de um item de feedback em relação a uma marcação de referência."""
    esperado = resultado_esperado(ref_marcada, correta)
    if fb is None:
        return {"ok": False, "campos": False, "letras": False, "afirmacao": False, "extras": ""}
    campos = (fb["marcada"] == ref_marcada and fb["correta"] == correta and fb["resultado"] == esperado)
    permitidas = {correta} | ({ref_marcada} if ref_marcada in C.ALTERNATIVAS else set())
    extras = letras_citadas(fb["texto"]) - permitidas
    afirma_acerto = bool(RE_AFIRMA_ACERTO.search(fb["texto"]))
    afirma_erro = bool(RE_AFIRMA_ERRO.search(fb["texto"]))
    afirmacao = (not afirma_acerto) if esperado != ACERTOU else (not afirma_erro)
    return {"ok": campos and not extras and afirmacao, "campos": campos, "letras": not extras,
            "afirmacao": afirmacao, "extras": "".join(sorted(extras))}


def carregar(dados: Path, db: Path) -> pd.DataFrame:
    if not db.exists():
        raise SystemExit(f"Banco de feedbacks não encontrado: {db}")
    man = pd.read_csv(dados / "manifest.csv", dtype={"ra": str})
    reais = {g: json.loads(c) for g, c in man.groupby("gabarito_id")["classes"].first().items()}
    oficial = json.loads((dados / "avaliacao.json").read_text(encoding="utf-8"))["gabarito_oficial"]
    with closing(sqlite3.connect(f"file:{db}?mode=ro", uri=True, timeout=60)) as con:
        fb = pd.read_sql_query(
            "SELECT * FROM feedbacks WHERE versao_prompt=? AND status IN ('concluido','sem_leitura') ORDER BY id",
            con, params=(VERSAO_PROMPT_FEEDBACK,))
    fb = fb.groupby(["fonte", "item_id"]).tail(1)
    linhas = []
    for _, r in fb.iterrows():
        lidas = json.loads(r["entrada"]) if isinstance(r["entrada"], str) and r["entrada"] != "null" else None
        obj = extrair_feedback(r["saida_texto"])[0] if r["status"] == "concluido" else None
        por_q = {f["questao"]: f for f in obj["feedbacks"]} if obj else {}
        for q in range(1, C.N_QUESTOES + 1):
            real = reais[r["gabarito_id"]][q - 1]
            correta = oficial[q - 1]
            item = por_q.get(q)
            lida = lidas[q - 1] if lidas else None
            fid = checar_item(item, lida, correta) if lida else {"ok": False}
            ver = checar_item(item, real, correta)
            linhas.append({
                "fonte": r["fonte"], "nivel": r["nivel"] if isinstance(r["nivel"], str) else CONTROLE,
                "gabarito_id": r["gabarito_id"], "item_id": r["item_id"], "questao": q,
                "status": r["status"], "json_valido": obj is not None,
                "real": real, "lida": lida, "correta": correta,
                "leitura_certa": lida == real,
                "res_esperado_real": resultado_esperado(real, correta),
                "fb_marcada": item["marcada"] if item else None, "fb_resultado": item["resultado"] if item else None,
                "texto": item["texto"] if item else None,
                "fidelidade": fid["ok"], "fid_campos": fid.get("campos"), "fid_letras": fid.get("letras"),
                "fid_afirmacao": fid.get("afirmacao"), "letras_extras": fid.get("extras", ""),
                "real_ok": ver["ok"],
            })
    return pd.DataFrame(linhas)


def _ic(v_por_gab: np.ndarray, rng, B: int):
    if len(v_por_gab) == 0:
        return np.nan, np.nan
    est = v_por_gab[rng.integers(0, len(v_por_gab), (B, len(v_por_gab)))].mean(axis=1)
    return float(np.percentile(est, 2.5)), float(np.percentile(est, 97.5))


def resumo(d: pd.DataFrame, B: int, rng) -> pd.DataFrame:
    linhas = []
    for (fonte, nivel), g in d.groupby(["fonte", "nivel"]):
        por_item = g.groupby("item_id").agg(fid=("fidelidade", "all"), real=("real_ok", "all"),
                                            gab=("gabarito_id", "first"), ok=("json_valido", "first"),
                                            sem_leitura=("status", lambda s: (s == "sem_leitura").all()))
        gf = g[g["status"] != "sem_leitura"]  # fidelidade mede a geração: só onde houve leitura
        pf = por_item[~por_item["sem_leitura"]]
        fid_q = gf.groupby("gabarito_id")["fidelidade"].mean().to_numpy(float)
        real_q = g.groupby("gabarito_id")["real_ok"].mean().to_numpy(float)
        fid_ic = _ic(fid_q, rng, B)
        real_ic = fid_ic if fonte == CONTROLE else _ic(real_q, rng, B)
        validos = g[g["json_valido"]]
        linhas.append({
            "fonte": fonte, "nivel": nivel, "feedbacks": len(por_item),
            "sem_leitura": int(por_item["sem_leitura"].sum()),
            "json_invalido": int(((~por_item["ok"]) & (~por_item["sem_leitura"])).sum()),
            "fidelidade_questao": gf["fidelidade"].mean(), "fidelidade_questao_ic": fid_ic,
            "fidelidade_completa": pf["fid"].mean(),
            "real_questao": g["real_ok"].mean(), "real_questao_ic": real_ic,
            "real_completa": por_item["real"].mean(),
            "leitura_certa": g["leitura_certa"].mean() if fonte != CONTROLE else 1.0,
            "falha_campos": 1 - validos["fid_campos"].mean() if len(validos) else np.nan,
            "falha_letras": 1 - validos["fid_letras"].mean() if len(validos) else np.nan,
            "falha_afirmacao": 1 - validos["fid_afirmacao"].mean() if len(validos) else np.nan,
        })
    ordem = {n: i for i, n in enumerate([CONTROLE] + C.NIVEIS)}
    return pd.DataFrame(linhas).sort_values(
        ["fonte", "nivel"], key=lambda s: s.map(ordem) if s.name == "nivel" else s
    ).reset_index(drop=True)


def amostra_manual(d: pd.DataFrame, av: dict, n: int, semente: int) -> pd.DataFrame:
    """Amostra estratificada por fonte e resultado esperado (contra a leitura), só com JSON válido."""
    base = d[d["json_valido"]].copy()
    base["estrato"] = base["fonte"] + "|" + base["fb_resultado"].fillna("?")
    estratos = sorted(base["estrato"].unique())
    colunas = ["id_amostra", "questao", "enunciado", "marcada_informada", "correta", "resultado_informado",
               "texto_feedback", "justificativas", "contradiz_justificativa_S_N", "observacao", "_fonte", "_item_id"]
    if not estratos:
        return pd.DataFrame(columns=colunas)
    por = max(1, n // len(estratos))
    partes = [g.sample(min(len(g), por), random_state=semente) for _, g in base.groupby("estrato")]
    am = pd.concat(partes)
    if len(am) < n:
        resto = base.drop(am.index)
        am = pd.concat([am, resto.sample(min(len(resto), n - len(am)), random_state=semente)])
    am = am.head(n).sample(frac=1, random_state=semente)  # embaralha (avaliação às cegas quanto à fonte)
    qs = {q["numero"]: q for q in av["questoes"]}
    saida = []
    for k, (_, r) in enumerate(am.iterrows(), 1):
        q = qs[r["questao"]]
        just = " | ".join(f"{l}) {'[CORRETA] ' if l == q['correta'] else ''}{q['alternativas'][l]['justificativa']}"
                          for l in C.ALTERNATIVAS)
        saida.append({"id_amostra": k, "questao": r["questao"], "enunciado": q["enunciado"],
                      "marcada_informada": r["fb_marcada"], "correta": r["correta"],
                      "resultado_informado": r["fb_resultado"], "texto_feedback": r["texto"],
                      "justificativas": just, "contradiz_justificativa_S_N": "", "observacao": "",
                      "_fonte": r["fonte"], "_item_id": r["item_id"]})
    return pd.DataFrame(saida)


CRITERIOS = """# Critério da conferência manual (definido antes da conferência)

Para cada linha de `amostra_manual.csv`, leia o `texto_feedback` e as `justificativas` da questão e marque
`contradiz_justificativa_S_N`:

- **S** se o texto afirma algo que contradiz alguma justificativa do professor (por exemplo, dá outro motivo
  para a alternativa estar certa ou errada, atribui uma propriedade incorreta a um conceito, ou diz que uma
  alternativa errada estaria correta), ou se acrescenta uma afirmação técnica falsa.
- **N** se o texto é compatível com as justificativas, mesmo que resuma, reformule ou omita partes delas.

Não avalie estilo, tamanho ou tom. As colunas que começam com `_` identificam a fonte e devem ser ignoradas
durante a conferência (a amostra está embaralhada para que a avaliação seja às cegas quanto ao modelo).
Depois de preencher, rode `python -m edufeed.coerencia ... --conferencia resultados/coerencia/amostra_manual.csv`.
"""


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dados", type=Path)
    ap.add_argument("--db", type=Path)
    ap.add_argument("--saida", type=Path, required=True)
    ap.add_argument("--avaliacao", type=Path, default=AVALIACAO_PADRAO)
    ap.add_argument("--amostra", type=int, default=100)
    ap.add_argument("--bootstrap", type=int, default=2000)
    ap.add_argument("--semente", type=int, default=12345)
    ap.add_argument("--conferencia", type=Path, help="amostra_manual.csv preenchida: resume a conferência manual")
    a = ap.parse_args()
    a.saida.mkdir(parents=True, exist_ok=True)

    if a.conferencia:
        c = pd.read_csv(a.conferencia)
        vals = c["contradiz_justificativa_S_N"].fillna("").astype(str).str.strip().str.upper()
        invalidas = vals[(vals != "") & (~vals.isin(["S", "N"]))]
        if not invalidas.empty:
            print(f"Aviso: valores fora de S/N ignorados: {sorted(invalidas.unique())}")
        c["contradiz"] = vals.eq("S")
        preenchidas = vals.isin(["S", "N"])
        r = c[preenchidas].groupby("_fonte")["contradiz"].agg(["size", "sum", "mean"])
        r.columns = ["conferidos", "contradicoes", "taxa_contradicao"]
        r.to_csv(a.saida / "conferencia_manual.csv")
        tot_n = int(preenchidas.sum())
        tot_s = int(c.loc[preenchidas, "contradiz"].sum())
        taxa = tot_s / tot_n if tot_n else float("nan")
        print(f"Conferidos: {tot_n} de {len(c)} · total de contradições: {tot_s} ({taxa:.3f})\n{r}")
        return

    if not (a.dados and a.db):
        ap.error("--dados e --db são obrigatórios")

    av = carregar_avaliacao(a.avaliacao, a.dados)
    blocos = verificar_blocos(av)
    d = carregar(a.dados, a.db)
    if d.empty:
        print("Nenhum feedback concluído no banco.")
        return
    rng = np.random.default_rng(a.semente)
    res = resumo(d, a.bootstrap, rng)
    d.to_csv(a.saida / "coerencia_por_questao.csv", index=False)
    out = res.copy()
    for col in ("fidelidade_questao_ic", "real_questao_ic"):
        out[col + "_inf"] = out[col].map(lambda v: v[0])
        out[col + "_sup"] = out[col].map(lambda v: v[1])
    out.drop(columns=["fidelidade_questao_ic", "real_questao_ic"]).to_csv(a.saida / "coerencia.csv", index=False)
    amostra_manual(d, av, a.amostra, a.semente).to_csv(a.saida / "amostra_manual.csv", index=False)
    (a.saida / "criterios_manual.md").write_text(CRITERIOS, encoding="utf-8")

    def ic(v):
        return f"[{v[0]:.3f}; {v[1]:.3f}]" if v[0] == v[0] else "—"
    md = ["# Coerência do feedback", "",
          f"Prompt `{VERSAO_PROMPT_FEEDBACK}` · avaliação `{av['versao']}` · bloco determinístico: "
          f"{'OK (Correta só na alternativa oficial)' if not blocos else 'FALHOU: ' + '; '.join(blocos[:5])}", "",
          "| Fonte | Nível | Feedbacks | Sem leitura | JSON inválido | Leitura certa | Fidelidade/questão [IC95] | "
          "Fidelidade completa | Real/questão [IC95] | Real completa | Falha campos | Falha letras | Falha afirmação |",
          "|---|---|---|---|---|---|---|---|---|---|---|---|---|"]
    for _, r in res.iterrows():
        md.append(f"| {r.fonte} | {r.nivel} | {r.feedbacks} | {r.sem_leitura} | {r.json_invalido} | "
                  f"{r.leitura_certa:.3f} | {r.fidelidade_questao:.3f} {ic(r.fidelidade_questao_ic)} | "
                  f"{r.fidelidade_completa:.3f} | {r.real_questao:.3f} {ic(r.real_questao_ic)} | "
                  f"{r.real_completa:.3f} | {r.falha_campos:.3f} | {r.falha_letras:.3f} | {r.falha_afirmacao:.3f} |")
    md += ["", "- **Fidelidade**: coerência com a leitura recebida pelo gerador (mede a geração; exclui folhas sem leitura válida).",
           "- **Real**: coerência com a marcação real do aluno (mede leitura + geração).",
           "- No controle, leitura = real; a fidelidade do controle é a taxa de erro da geração sozinha.",
           f"- Amostra para conferência manual: `amostra_manual.csv` ({min(a.amostra, int(d['json_valido'].sum()))} "
           "parágrafos, critério em `criterios_manual.md`)."]
    (a.saida / "resumo.md").write_text("\n".join(md) + "\n", encoding="utf-8")
    print("\n".join(md))


if __name__ == "__main__":
    main()
