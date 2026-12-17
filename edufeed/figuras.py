"""Figuras do capítulo de resultados (EduFeed). Gera PNG (300 dpi) e PDF em ./saida."""
import json
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
from matplotlib.colors import LinearSegmentedColormap

OUT = Path("saida"); OUT.mkdir(exist_ok=True)
INK, INK2, GRID, BASE = "#191919", "#666666", "#e7e7e7", "#c2c2c2"
MODELOS = ["gemini-3.1-flash-lite", "gemini-3.5-flash-lite", "gemma-4-26b-a4b-it", "gemma-4-31b-it"]
ROTULO = {"gemini-3.1-flash-lite": "Gemini 3.1 Flash-Lite", "gemini-3.5-flash-lite": "Gemini 3.5 Flash-Lite",
          "gemma-4-26b-a4b-it": "Gemma 4 26B A4B", "gemma-4-31b-it": "Gemma 4 31B"}
COR = dict(zip(MODELOS, ["#257de0", "#f47230", "#00b894", "#f2a600"]))  # slots 1-4, ordem fixa
NIVEIS = ["boa", "ruim", "pessima"]
NIVEL_ROT = {"boa": "Boa", "ruim": "Ruim", "pessima": "Péssima"}
CLASSES = ["A", "B", "C", "D", "E", "BRANCO", "MULTIPLA", "ILEGIVEL"]
CLASSE_ROT = {"BRANCO": "Em branco", "MULTIPLA": "Múltipla", "ILEGIVEL": "Ilegível", "SEM_LEITURA": "Sem leitura"}

plt.rcParams.update({
    "font.family": "DejaVu Sans", "font.size": 9, "text.color": INK, "axes.labelcolor": INK2,
    "axes.edgecolor": BASE, "axes.linewidth": 0.8, "xtick.color": INK2, "ytick.color": INK2,
    "axes.spines.top": False, "axes.spines.right": False, "axes.grid": True, "axes.grid.axis": "y",
    "grid.color": GRID, "grid.linewidth": 0.6, "axes.axisbelow": True, "legend.frameon": False,
    "legend.fontsize": 8, "figure.dpi": 100, "savefig.dpi": 300, "savefig.bbox": "tight",
})


def salvar(fig, nome):
    fig.savefig(OUT / f"{nome}.png"); fig.savefig(OUT / f"{nome}.pdf"); plt.close(fig)


def virgula(v, casas=2):
    return f"{v:.{casas}f}".replace(".", ",")


met = pd.read_csv("metricas.csv")
mar = pd.read_csv("marcacoes.csv")


def barras_por_nivel(col, ic_inf, ic_sup, titulo_y, nome, ylim=(0, 1.08)):
    fig, ax = plt.subplots(figsize=(6.3, 3.0))
    w, gap = 0.19, 0.02
    x = np.arange(len(NIVEIS))
    for i, mod in enumerate(MODELOS):
        sub = met[met.modelo == mod].set_index("nivel").loc[NIVEIS]
        pos = x + (i - 1.5) * (w + gap)
        v = sub[col].values
        err = [v - sub[ic_inf].values, sub[ic_sup].values - v]
        ax.bar(pos, v, w, color=COR[mod], label=ROTULO[mod], zorder=2)
        ax.errorbar(pos, v, yerr=err, fmt="none", ecolor=INK, elinewidth=0.8, capsize=2, zorder=3)
        for p, val, hi in zip(pos, v, sub[ic_sup].values):
            ax.text(p, hi + 0.015, virgula(val), ha="center", va="bottom", fontsize=6.5, color=INK, rotation=90)
    ax.set_xticks(x, [NIVEL_ROT[n] for n in NIVEIS]); ax.set_xlabel("Qualidade da foto")
    ax.set_ylabel(titulo_y); ax.set_ylim(*ylim)
    ax.yaxis.set_major_formatter(lambda v, _: virgula(v, 1))
    ax.legend(ncol=4, loc="upper center", bbox_to_anchor=(0.5, -0.2))
    salvar(fig, nome)


# F1 e F2
barras_por_nivel("acuracia", "acuracia_ic_inf", "acuracia_ic_sup", "Acurácia das marcações", "fig01_acuracia_marcacoes")
barras_por_nivel("ra_completo", "ra_completo_ic_inf", "ra_completo_ic_sup", "Acerto do RA completo", "fig02_ra_completo")

# F3 recall por classe na foto boa
boa = mar[mar.nivel == "boa"]
grupos = [("Alternativa única\n(A–E)", list("ABCDE")), ("Em branco", ["BRANCO"]), ("Múltipla", ["MULTIPLA"]), ("Ilegível", ["ILEGIVEL"])]
fig, ax = plt.subplots(figsize=(6.3, 3.0))
w, gap = 0.19, 0.02
x = np.arange(len(grupos))
for i, mod in enumerate(MODELOS):
    sub = boa[boa.modelo == mod]
    v = [sub[sub.real.isin(cl)].acerto.mean() for _, cl in grupos]
    pos = x + (i - 1.5) * (w + gap)
    ax.bar(pos, v, w, color=COR[mod], label=ROTULO[mod], zorder=2)
    for p, val in zip(pos, v):
        ax.text(p, val + 0.015, virgula(val), ha="center", va="bottom", fontsize=6.5, rotation=90)
ax.set_xticks(x, [g for g, _ in grupos]); ax.set_ylabel("Recall (foto boa)"); ax.set_ylim(0, 1.12)
ax.yaxis.set_major_formatter(lambda v, _: virgula(v, 1))
ax.legend(ncol=4, loc="upper center", bbox_to_anchor=(0.5, -0.22))
salvar(fig, "fig03_recall_por_classe_boa")

# F4 matrizes de confusão normalizadas por linha (boa e péssima)
cmap = LinearSegmentedColormap.from_list("azul", ["#ffffff", "#cce3fd", "#84b9f3", "#338ced", "#1b64be", "#0e3d7e"])
colunas = CLASSES + ["SEM_LEITURA"]
fig, axes = plt.subplots(2, 4, figsize=(12.6, 6.6))
for r_, niv in enumerate(["boa", "pessima"]):
    for c_, mod in enumerate(MODELOS):
        ax = axes[r_, c_]
        sub = mar[(mar.modelo == mod) & (mar.nivel == niv)]
        tab = pd.crosstab(pd.Categorical(sub.real, CLASSES), pd.Categorical(sub.lido, colunas), dropna=False)
        tab = tab.reindex(index=CLASSES, columns=colunas, fill_value=0)
        prop = tab.div(tab.sum(axis=1), axis=0).values
        ax.imshow(prop, cmap=cmap, vmin=0, vmax=1)
        for i in range(prop.shape[0]):
            for j in range(prop.shape[1]):
                if prop[i, j] >= 0.005:
                    ax.text(j, i, f"{prop[i, j] * 100:.0f}", ha="center", va="center", fontsize=6,
                            color="#ffffff" if prop[i, j] > 0.55 else INK)
        rot = [CLASSE_ROT.get(c, c) for c in colunas]
        ax.set_xticks(range(len(colunas)), rot, rotation=60, ha="right", fontsize=6.5)
        ax.set_yticks(range(len(CLASSES)), [CLASSE_ROT.get(c, c) for c in CLASSES], fontsize=6.5)
        ax.grid(False); ax.tick_params(length=0)
        for s in ax.spines.values(): s.set_visible(False)
        ax.set_title(f"{ROTULO[mod]} — foto {NIVEL_ROT[niv].lower()}", fontsize=8, color=INK)
        if c_ == 0: ax.set_ylabel("Classe real", fontsize=7.5)
        if r_ == 1: ax.set_xlabel("Classe lida", fontsize=7.5)
fig.text(0.5, -0.01, "Valores em % de cada linha (classe real).", ha="center", fontsize=7.5, color=INK2)
fig.tight_layout()
salvar(fig, "fig04_matrizes_confusao")

# F5 diagrama de confiabilidade
bins = [0, 0.5, 0.7, 0.8, 0.9, 0.95, 1.0001]
cal = pd.read_csv("calibracao_resumo.csv")
fig, axes = plt.subplots(1, 3, figsize=(9.5, 3.3), sharey=True)
marc = mar.dropna(subset=["confianca"])
for k, niv in enumerate(NIVEIS):
    ax = axes[k]
    ax.plot([0.5, 1], [0.5, 1], ls="--", lw=1, color=BASE, zorder=1)
    ax.grid(True, axis="both")
    for mod in MODELOS:
        sub = marc[(marc.modelo == mod) & (marc.nivel == niv)]
        b = pd.cut(sub.confianca, bins, right=False)
        g = sub.groupby(b, observed=True).agg(c=("confianca", "mean"), a=("acerto", "mean"), n=("acerto", "size"))
        g = g[g.n >= 10]
        ece = cal[(cal.modelo == mod) & (cal.nivel == niv)].ece.iloc[0]
        ax.plot(g.c, g.a, "-o", lw=2, ms=4.5, color=COR[mod], label=ROTULO[mod],
                markeredgecolor="#ffffff", markeredgewidth=1, zorder=3)
    ax.set_xlim(0.48, 1.02); ax.set_ylim(0, 1.02)
    eces = " · ".join(f"{virgula(cal[(cal.modelo == m) & (cal.nivel == niv)].ece.iloc[0])}" for m in MODELOS)
    ax.set_title(f"Foto {NIVEL_ROT[niv].lower()}", fontsize=9)
    ax.text(0.03, 0.04, f"ECE: {eces}", transform=ax.transAxes, ha="left", va="bottom", fontsize=6.5, color=INK2)
    ax.set_xlabel("Confiança declarada (média da faixa)")
    ax.xaxis.set_major_formatter(lambda v, _: virgula(v, 1)); ax.yaxis.set_major_formatter(lambda v, _: virgula(v, 1))
axes[0].set_ylabel("Acurácia observada")
fig.legend(*axes[0].get_legend_handles_labels(), ncol=4, loc="lower center", bbox_to_anchor=(0.5, -0.1), fontsize=7.5)
fig.text(0.5, -0.15, "Linha tracejada: calibração perfeita. Faixas com menos de 10 marcações omitidas. "
         "ECE na ordem da legenda.",
         ha="center", fontsize=7.5, color=INK2)
fig.tight_layout()
salvar(fig, "fig05_calibracao")

# F6 disponibilidade
disp = pd.read_csv("disponibilidade.csv").set_index("modelo").loc[MODELOS]
fig, ax = plt.subplots(figsize=(6.3, 2.4))
y = np.arange(len(MODELOS))[::-1]
req_img = disp.requisicoes / disp.imagens_concluidas
ax.barh(y, req_img, 0.55, color=[COR[m] for m in MODELOS], zorder=2)
for yy, m, v in zip(y, MODELOS, req_img):
    pct = disp.loc[m, "e503"] / disp.loc[m, "requisicoes"]
    ax.text(v + 0.05, yy, f"{virgula(v)} requisições por imagem · {pct * 100:.0f}% de 503", va="center", fontsize=7.5)
ax.set_yticks(y, [ROTULO[m] for m in MODELOS]); ax.set_xlim(0, 6.6)
ax.grid(True, axis="x"); ax.grid(False, axis="y")
ax.set_xlabel("Requisições por imagem lida (tier gratuito)")
ax.xaxis.set_major_formatter(lambda v, _: virgula(v, 0))
salvar(fig, "fig06_disponibilidade")

# F7 decomposição do feedback: real ≈ leitura × fidelidade
coer = pd.read_csv("coer_resumo.csv")
fig, ax = plt.subplots(figsize=(4.6, 4.2))
ax.plot([0.4, 1], [0.4, 1], ls="--", lw=1, color=BASE, zorder=1)
ax.grid(True, axis="both")
marcador = {"boa": "o", "ruim": "s", "pessima": "^"}
for _, r in coer.iterrows():
    if r.fonte == "controle":
        ax.scatter(r.produto, r.real, s=55, marker="D", color=INK2, edgecolor="#ffffff", linewidth=1.5, zorder=3)
        ax.annotate("Controle (gabarito real)", (r.produto, r.real), xytext=(-10, 0), textcoords="offset points",
                    ha="right", va="center", fontsize=7, color=INK2)
    else:
        ax.scatter(r.produto, r.real, s=50, marker=marcador[r.nivel], color=COR[r.fonte],
                   edgecolor="#ffffff", linewidth=1.5, zorder=3)
from matplotlib.lines import Line2D
h = [Line2D([], [], ls="", marker="o", color=COR[m], ms=6, label=ROTULO[m]) for m in MODELOS]
h += [Line2D([], [], ls="", marker=marcador[n], color=INK2, ms=6, label=f"Foto {NIVEL_ROT[n].lower()}") for n in NIVEIS]
ax.legend(handles=h, loc="upper left", fontsize=6.8)
ax.set_xlim(0.4, 1); ax.set_ylim(0.4, 1)
ax.set_xlabel("Acurácia da leitura × fidelidade da geração")
ax.set_ylabel("Coerência com a marcação real (por questão)")
ax.xaxis.set_major_formatter(lambda v, _: virgula(v, 1)); ax.yaxis.set_major_formatter(lambda v, _: virgula(v, 1))
fig.text(0.5, -0.03, "Linha tracejada: coerência real = leitura × geração. Na foto boa, Gemini 3.1 (0,883) fica sob o Gemma 31B (0,883).", ha="center", fontsize=7.5, color=INK2)
salvar(fig, "fig07_feedback_decomposicao")

# F8 ablação: varredura de rotação (piloto 3, gerador 1.1, 6 gabaritos). Valores = referência a0 + diferença
# publicadas no Registro dos pilotos (arredondadas a 2 casas).
rot = [0, 3, 6, 9, 12]
base = {"gemini-3.1-flash-lite": {"marc": 0.87, "ra": 0.98}, "gemini-3.5-flash-lite": {"marc": 0.88, "ra": 0.90}}
delta_rot = {"gemini-3.1-flash-lite": {"marc": [0, .02, -.02, -.07, -.23], "ra": [0, -.12, -.19, -.29, -.55]},
             "gemini-3.5-flash-lite": {"marc": [0, -.02, -.02, -.18, -.43], "ra": [0, -.12, -.17, -.33, -.41]}}
fig, axes = plt.subplots(1, 2, figsize=(6.3, 2.8), sharey=True)
for ax, chave, tit in zip(axes, ["marc", "ra"], ["Acurácia das marcações", "Acerto do RA por dígito"]):
    for mod in delta_rot:
        v = [base[mod][chave] + d for d in delta_rot[mod][chave]]
        ax.plot(rot, v, "-o", lw=2, ms=5, color=COR[mod], label=ROTULO[mod],
                markeredgecolor="#ffffff", markeredgewidth=1, zorder=3)
    ax.set_xticks(rot, [f"{r}°" for r in rot]); ax.set_xlabel("Rotação aplicada à foto boa")
    ax.set_title(tit, fontsize=9); ax.set_ylim(0.3, 1.02); ax.grid(True, axis="both")
    ax.yaxis.set_major_formatter(lambda v, _: virgula(v, 1))
axes[0].legend(loc="lower left", fontsize=7)
fig.text(0.5, -0.06, "Piloto 3 (ablação, layout 1.1), 6 gabaritos por ponto: valor da foto boa sem rotação "
         "somado à diferença pareada.", ha="center", fontsize=7, color=INK2)
fig.tight_layout()
salvar(fig, "fig08_ablacao_rotacao")

# F9 ablação: um fator da foto ruim por vez (diferença contra a foto boa; * = IC95 exclui 0)
fat = ["a1_geometria", "a2_desfoque", "a3_ruido_jpeg", "a4_iluminacao", "a5_resolucao", "a6_ruim_sem_geometria", "a7_ruim"]
fat_rot = ["Geometria (rotação\n5–12° + perspectiva)", "Desfoque", "Ruído + JPEG", "Iluminação", "Resolução",
           "Ruim sem geometria", "Ruim completa"]
d = {"gemini-3.1-flash-lite": {"marc": [(-.17,1),(.02,0),(-.17,0),(.02,0),(0,0),(-.03,0),(-.33,1)],
                               "ra": [(-.29,1),(-.07,0),(-.26,0),(0,0),(0,0),(-.33,1),(-.48,1)]},
     "gemini-3.5-flash-lite": {"marc": [(-.23,1),(0,0),(-.02,0),(-.02,0),(-.05,1),(-.03,0),(-.48,1)],
                               "ra": [(-.19,1),(0,0),(-.31,1),(.07,0),(.07,0),(-.33,1),(-.71,1)]}}
fig, axes = plt.subplots(1, 2, figsize=(7.2, 3.4), sharey=True)
y = np.arange(len(fat))[::-1]
for ax, chave, tit in zip(axes, ["marc", "ra"], ["Marcações", "RA por dígito"]):
    ax.axvline(0, color=BASE, lw=1, zorder=1)
    for k, mod in enumerate(d):
        off = 0.14 if k == 0 else -0.14
        for yy, (v, sig) in zip(y, d[mod][chave]):
            ax.scatter(v, yy + off, s=42, color=COR[mod] if sig else "#ffffff", edgecolor=COR[mod],
                       linewidth=1.6, zorder=3)
    ax.set_yticks(y, fat_rot, fontsize=7.5); ax.set_title(tit, fontsize=9)
    ax.set_xlim(-0.8, 0.15); ax.grid(True, axis="x"); ax.grid(False, axis="y")
    ax.set_xlabel("Diferença contra a foto boa")
    ax.xaxis.set_major_formatter(lambda v, _: virgula(v, 1))
from matplotlib.lines import Line2D
h = [Line2D([], [], ls="", marker="o", color=COR[m], ms=6, label=ROTULO[m]) for m in d]
h += [Line2D([], [], ls="", marker="o", markerfacecolor="#ffffff", markeredgecolor=INK2, ms=6, label="IC95 inclui 0"),
      Line2D([], [], ls="", marker="o", color=INK2, ms=6, label="IC95 exclui 0")]
fig.legend(handles=h, ncol=4, loc="lower center", bbox_to_anchor=(0.5, -0.08), fontsize=7)
fig.tight_layout(rect=(0, 0.05, 1, 1))
salvar(fig, "fig09_ablacao_fatores")
print("ok")
