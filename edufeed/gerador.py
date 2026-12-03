"""Gerador de gabaritos sintéticos com ground truth (RF21, RF22).

Uso:
    python -m edufeed.gerador --conjunto piloto --n 30 --saida dados/piloto
    python -m edufeed.gerador --conjunto bateria --n 200 --saida dados/bateria
"""
from __future__ import annotations

import argparse
import csv
import hashlib
import json
from pathlib import Path

import numpy as np
from PIL import Image

from . import config as C
from .degradacao import degradar
from .folha import Tinta, centro_questao, centro_ra, folha_base

MAX_TENTATIVAS_MARCA = 40


# ---------------------------------------------------------------------------
# Sorteio do conteúdo (antes de qualquer imagem)
# ---------------------------------------------------------------------------
def sortear_conteudo(n: int, rng: np.random.Generator) -> tuple[list[str], list[dict]]:
    gabarito_oficial = [str(rng.choice(C.ALTERNATIVAS)) for _ in range(C.N_QUESTOES)]

    # lista na ordem do sorteio (um set teria ordem dependente do PYTHONHASHSEED,
    # o que tornava a atribuição RA -> gabarito irreprodutível até a versão 1.2.0)
    ras_l: list[str] = []
    while len(ras_l) < n:
        ra = "".join(str(d) for d in rng.integers(0, 10, C.N_DIGITOS_RA))
        if ra not in ras_l:
            ras_l.append(ra)

    # classes especiais com contagens exatas no conjunto
    total = n * C.N_QUESTOES
    rotulos = np.array(["UNICA"] * total, dtype=object)
    pos = rng.permutation(total)
    i = 0
    for classe, prop in C.PROPORCOES.items():
        k = int(round(prop * total))
        rotulos[pos[i:i + k]] = classe
        i += k
    idx_ileg = np.where(rotulos == C.ILEGIVEL)[0]
    subtipos = np.empty(total, dtype=object)
    sub_ciclo = [C.SUBTIPOS_ILEGIVEL[j % len(C.SUBTIPOS_ILEGIVEL)] for j in range(len(idx_ileg))]
    rng.shuffle(sub_ciclo)
    subtipos[idx_ileg] = sub_ciclo

    alunos = []
    for g in range(n):
        hab = float(rng.beta(*C.HABILIDADE_BETA))
        questoes = []
        for q in range(C.N_QUESTOES):
            k = g * C.N_QUESTOES + q
            rot = rotulos[k]
            correta = gabarito_oficial[q]
            if rot == "UNICA":
                if rng.random() < hab:
                    classe = correta
                else:
                    classe = str(rng.choice([a for a in C.ALTERNATIVAS if a != correta]))
                questoes.append({"classe": classe, "subtipo": None, "alvo": [classe]})
            elif rot == C.MULTIPLA:
                qtd = 2 if rng.random() < 0.85 else 3
                alvo = sorted(rng.choice(C.ALTERNATIVAS, qtd, replace=False).tolist())
                questoes.append({"classe": C.MULTIPLA, "subtipo": None, "alvo": alvo})
            elif rot == C.BRANCO:
                questoes.append({"classe": C.BRANCO, "subtipo": None, "alvo": []})
            else:
                questoes.append({"classe": C.ILEGIVEL, "subtipo": subtipos[k],
                                 "alvo": [str(rng.choice(C.ALTERNATIVAS))]})
        alunos.append({"gabarito_id": f"G{g + 1:03d}", "ra": ras_l[g], "habilidade": round(hab, 4),
                       "questoes": questoes})
    return gabarito_oficial, alunos


# ---------------------------------------------------------------------------
# Desenho de uma questão com validação da regra da classe
# ---------------------------------------------------------------------------
def _classe_pelas_fracoes(fr: list[float]) -> str | None:
    marcadas = [i for i, f in enumerate(fr) if f >= C.LIMIAR_MARCADA]
    vazias = [i for i, f in enumerate(fr) if f < C.LIMIAR_VAZIA]
    if len(vazias) == len(fr):
        return C.BRANCO
    if len(marcadas) == 1 and len(vazias) == len(fr) - 1:
        return C.ALTERNATIVAS[marcadas[0]]
    if len(marcadas) >= 2 and len(marcadas) + len(vazias) == len(fr):
        return C.MULTIPLA
    return None  # nenhuma regra => ilegível


def _desenhar_questao(tinta: Tinta, q: int, spec: dict) -> list[float]:
    r = C.Q_RAIO
    cent = [centro_questao(q, a) for a in range(len(C.ALTERNATIVAS))]
    classe, sub = spec["classe"], spec["subtipo"]
    if classe == C.BRANCO:
        if tinta.rng.random() < 0.3:
            a = int(tinta.rng.integers(0, len(C.ALTERNATIVAS)))
            tinta.ponto_solto(*cent[a], r)
    elif classe in (C.MULTIPLA, *C.ALTERNATIVAS):
        for letra in spec["alvo"]:
            tinta.preencher(*cent[C.ALTERNATIVAS.index(letra)], r)
    else:
        a = C.ALTERNATIVAS.index(spec["alvo"][0])
        if sub == "parcial":
            tinta.parcial(*cent[a], r)
        elif sub == "fraca":
            tinta.fraca(*cent[a], r)
        elif sub == "rasura":
            tinta.rasura(*cent[a], r)
        else:  # borrão entre a e um vizinho
            b = a + 1 if a < len(C.ALTERNATIVAS) - 1 else a - 1
            x1, x2 = sorted([cent[a][0], cent[b][0]])
            tinta.borrao(x1, cent[a][1], x2, r)
    return [round(tinta.fracao_circulo(*c, r), 4) for c in cent]


def _valido(spec: dict, fr: list[float]) -> bool:
    obtida = _classe_pelas_fracoes(fr)
    if spec["classe"] != C.ILEGIVEL:
        return obtida == spec["classe"]
    if obtida is not None:
        return False
    lo, hi = C.FAIXA_INTERMEDIARIA
    if spec["subtipo"] in ("parcial", "fraca"):
        return lo <= max(fr) <= hi
    return any(C.LIMIAR_VAZIA <= f < C.LIMIAR_MARCADA for f in fr)


def renderizar_folha(aluno: dict, rng: np.random.Generator) -> tuple[np.ndarray, dict]:
    base = folha_base()
    tinta = Tinta(rng)
    fr_q = []
    for q, spec in enumerate(aluno["questoes"]):
        for tent in range(MAX_TENTATIVAS_MARCA):
            backup = tinta.alfa.copy()
            fr = _desenhar_questao(tinta, q, spec)
            if _valido(spec, fr):
                break
            tinta.alfa = backup
        else:
            raise RuntimeError(f"{aluno['gabarito_id']} Q{q + 1}: não atingiu a regra de {spec}")
        fr_q.append(fr)
    fr_ra = []
    for col, dig in enumerate(aluno["ra"]):
        cx, cy = centro_ra(col, int(dig))
        for tent in range(MAX_TENTATIVAS_MARCA):
            backup = tinta.alfa.copy()
            tinta.preencher(cx, cy, C.RA_LADO / 2, quadrado=True)
            f = tinta.fracao_quadrado(cx, cy, C.RA_LADO)
            if f >= C.LIMIAR_MARCADA:
                break
            tinta.alfa = backup
        fr_ra.append(round(f, 4))
    img = tinta.aplicar(base)
    return np.asarray(img), {"tinta": tinta.tipo, "fracoes_questoes": fr_q, "fracoes_ra": fr_ra}


# ---------------------------------------------------------------------------
def gerar(conjunto: str, n: int, saida: Path, semente: int | None = None, salvar_limpa: bool = True,
          limite: int | None = None):
    semente = semente if semente is not None else (C.SEMENTE_PILOTO if conjunto == "piloto" else C.SEMENTE_BATERIA)
    rng = np.random.default_rng(semente)
    saida.mkdir(parents=True, exist_ok=True)
    (saida / "imagens").mkdir(exist_ok=True)
    if salvar_limpa:
        (saida / "limpas").mkdir(exist_ok=True)

    gabarito_oficial, alunos = sortear_conteudo(n, rng)
    # ground truth gravado antes de qualquer imagem
    (saida / "avaliacao.json").write_text(json.dumps({
        "conjunto": conjunto, "semente": semente, "versao_gerador": C.VERSAO_GERADOR,
        "n_gabaritos": n, "gabarito_oficial": gabarito_oficial,
    }, ensure_ascii=False, indent=2), encoding="utf-8")
    with open(saida / "gabaritos.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["gabarito_id", "ra", "habilidade", "classes", "subtipos", "alvos"])
        for a in alunos:
            w.writerow([a["gabarito_id"], a["ra"], a["habilidade"],
                        json.dumps([q["classe"] for q in a["questoes"]]),
                        json.dumps([q["subtipo"] for q in a["questoes"]]),
                        json.dumps([q["alvo"] for q in a["questoes"]])])

    linhas = []
    for a in (alunos if limite is None else alunos[:limite]):
        # um gerador por gabarito: recriar 1 folha não depende das anteriores
        rng_g = np.random.default_rng([semente, int(a["gabarito_id"][1:])])
        limpa, info = renderizar_folha(a, rng_g)
        if salvar_limpa:
            Image.fromarray(limpa).save(saida / "limpas" / f"{a['gabarito_id']}.png", optimize=True)
        for nivel in C.NIVEIS:
            rng_n = np.random.default_rng([semente, int(a["gabarito_id"][1:]), C.NIVEIS.index(nivel)])
            jpg, params = degradar(limpa, nivel, rng_n)
            if not params.get("conteudo_intacto", True):
                raise RuntimeError(f"{a['gabarito_id']} {nivel}: corte atingiu o conteúdo")
            img_id = f"{a['gabarito_id']}_{nivel}"
            arq = f"imagens/{img_id}.jpg"
            (saida / arq).write_bytes(jpg)
            linhas.append({
                "imagem_id": img_id, "gabarito_id": a["gabarito_id"], "nivel": nivel, "arquivo": arq,
                "sha256": hashlib.sha256(jpg).hexdigest(), "ra": a["ra"],
                "classes": json.dumps([q["classe"] for q in a["questoes"]]),
                "subtipos": json.dumps([q["subtipo"] for q in a["questoes"]]),
                "fracoes": json.dumps(info["fracoes_questoes"]),
                "fracoes_ra": json.dumps(info["fracoes_ra"]),
                "tinta": info["tinta"], "params": json.dumps(params, ensure_ascii=False),
                "semente": semente, "versao_gerador": C.VERSAO_GERADOR,
            })
        print(f"{a['gabarito_id']} ok ({info['tinta']})", flush=True)

    with open(saida / "manifest.csv", "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=list(linhas[0].keys()))
        w.writeheader()
        w.writerows(linhas)
    return gabarito_oficial, alunos, linhas


def selecionar_piloto_api(alunos: list[dict], k: int = 6) -> list[str]:
    """Escolhe k gabaritos cobrindo todas as classes e subtipos (guloso)."""
    alvo = set(C.CLASSES) | {f"sub:{s}" for s in C.SUBTIPOS_ILEGIVEL}
    def cob(a):
        s = {q["classe"] for q in a["questoes"]}
        s |= {f"sub:{q['subtipo']}" for q in a["questoes"] if q["subtipo"]}
        return s
    escolhidos, coberto = [], set()
    restantes = list(alunos)
    while len(escolhidos) < k and restantes:
        melhor = max(restantes, key=lambda a: (len((cob(a) & alvo) - coberto), -int(a["gabarito_id"][1:])))
        escolhidos.append(melhor["gabarito_id"])
        coberto |= cob(melhor)
        restantes.remove(melhor)
    return sorted(escolhidos)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--conjunto", choices=["piloto", "bateria"], required=True)
    ap.add_argument("--n", type=int, required=True)
    ap.add_argument("--saida", type=Path, required=True)
    ap.add_argument("--semente", type=int)
    ap.add_argument("--sem-limpas", action="store_true")
    ap.add_argument("--k-piloto-api", type=int, default=6)
    a = ap.parse_args()
    _, alunos, linhas = gerar(a.conjunto, a.n, a.saida, a.semente, not a.sem_limpas)
    if a.conjunto == "piloto":
        ids = selecionar_piloto_api(alunos, a.k_piloto_api)
        sel = [l["imagem_id"] for l in linhas if l["gabarito_id"] in ids]
        (a.saida / "piloto_api.txt").write_text("\n".join(sel) + "\n", encoding="utf-8")
        print(f"Piloto na API: {len(sel)} imagens de {ids}")


if __name__ == "__main__":
    main()
