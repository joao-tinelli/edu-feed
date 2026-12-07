"""Feedback pedagógico (RF12) para o experimento (RF23).

Para cada leitura concluída de cada modelo de visão, e para o ground truth
(controle), monta o bloco determinístico por questão e pede ao modelo gerador
(Gemma 4 31B) os 10 parágrafos personalizados, numa única chamada por gabarito.

Uso:
    python -m edufeed.feedback --dados dados/bateria --leituras resultados/bateria.sqlite \
        --db resultados/feedback.sqlite --rodadas 3000 --intervalo-min 5 --esperar-virada

    # teste sem API:
    python -m edufeed.feedback ... --gerador sim-feedback
"""
from __future__ import annotations

import argparse
import csv
import json
import os
import random
import re
import sqlite3
import time
from contextlib import closing
from datetime import datetime, timezone
from pathlib import Path

import jsonschema

from . import config as C
from .cliente_vlm import (ESPERAS_INDISPONIVEL_S, INDISPONIVEL, GeminiAPI, Limitador, Resposta, dia_pacifico,
                          segundos_ate_virada)
from .esquema import extrair_json, hash_prompt

RAIZ = Path(__file__).resolve().parent.parent
VERSAO_PROMPT_FEEDBACK = "feedback_v1"
VERSAO_PROMPT_LEITURA = "leitura_v2"
GERADOR_PADRAO = "gemma-4-31b-it"
AVALIACAO_PADRAO = RAIZ / "avaliacao" / "avaliacao_ficticia_v1.json"
CONTROLE = "controle"
TOKENS_ESTIMADOS = 2_200

ACERTOU, ERROU, SEM_RESPOSTA = "ACERTOU", "ERROU", "SEM_RESPOSTA"
MOTIVO = {C.BRANCO: "em branco", C.MULTIPLA: "mais de uma alternativa marcada", C.ILEGIVEL: "marcação ilegível"}


# ---------------------------------------------------------------------------
# Avaliação e bloco determinístico
# ---------------------------------------------------------------------------
def carregar_avaliacao(caminho: Path, dados: Path | None = None) -> dict:
    av = json.loads(caminho.read_text(encoding="utf-8"))
    assert len(av["questoes"]) == C.N_QUESTOES, "número de questões diferente da configuração"
    assert [q["numero"] for q in av["questoes"]] == list(range(1, C.N_QUESTOES + 1)), "numeração das questões inválida"
    for q in av["questoes"]:
        assert set(q["alternativas"]) == set(C.ALTERNATIVAS), f"questão {q['numero']}: alternativas incompletas"
        assert q["correta"] in C.ALTERNATIVAS
    if dados is not None:
        oficial = json.loads((dados / "avaliacao.json").read_text(encoding="utf-8"))["gabarito_oficial"]
        cadastrada = [q["correta"] for q in av["questoes"]]
        if cadastrada != oficial:
            raise SystemExit(f"Gabarito da avaliação {cadastrada} difere do gabarito oficial do conjunto {oficial}.")
    return av


def resultado_esperado(marcada: str, correta: str) -> str:
    if marcada not in C.ALTERNATIVAS:
        return SEM_RESPOSTA
    return ACERTOU if marcada == correta else ERROU


def montar_bloco(questao: dict, marcada: str) -> str:
    """Parte determinística do feedback (RF12, parte 1)."""
    linhas = [f"Questão {questao['numero']}. {questao['enunciado']}"]
    if marcada in C.ALTERNATIVAS:
        linhas.append(f"Sua resposta: {marcada}.")
    else:
        linhas.append(f"Sua resposta não pôde ser considerada ({MOTIVO.get(marcada, 'sem leitura')}).")
    for letra in C.ALTERNATIVAS:
        alt = questao["alternativas"][letra]
        rotulo = "Correta" if letra == questao["correta"] else "Errada"
        destaque = " ← sua resposta" if letra == marcada else ""
        linhas.append(f"{letra}) {alt['texto']} — {rotulo}. {alt['justificativa']}{destaque}")
    return "\n".join(linhas)


def verificar_blocos(av: dict) -> list[str]:
    """Checagem do código: 'Correta' só na alternativa oficial, para toda marcação possível."""
    problemas = []
    for q in av["questoes"]:
        for marcada in C.CLASSES:
            bloco = montar_bloco(q, marcada)
            for letra in C.ALTERNATIVAS:
                linha = next(l for l in bloco.splitlines() if l.startswith(f"{letra}) "))
                certa = "— Correta." in linha
                if certa != (letra == q["correta"]):
                    problemas.append(f"Q{q['numero']} marcada={marcada} alternativa {letra}")
    return problemas


# ---------------------------------------------------------------------------
# Prompt e esquema
# ---------------------------------------------------------------------------
def _descricao_questao(q: dict, marcada: str) -> str:
    correta = q["correta"]
    res = resultado_esperado(marcada, correta)
    alt_c = q["alternativas"][correta]
    partes = [f"Questão {q['numero']}",
              f"Enunciado: {q['enunciado']}",
              f"Correta: {correta}) {alt_c['texto']} — justificativa: {alt_c['justificativa']}"]
    if res == SEM_RESPOSTA:
        partes += [f"Marcada: {marcada}", f"Situação: SEM_RESPOSTA ({MOTIVO.get(marcada, 'sem leitura')})"]
    else:
        partes.append(f"Situação: {res}")
        partes.append(f"Marcada: {marcada}")
        if res == ERROU:
            alt_m = q["alternativas"][marcada]
            partes.append(f"Justificativa da marcada: {marcada}) {alt_m['texto']} — {alt_m['justificativa']}")
    return "\n".join(partes)


def prompt_feedback(av: dict, marcadas: list[str], versao: str = VERSAO_PROMPT_FEEDBACK) -> str:
    modelo = (RAIZ / "prompts" / f"{versao}.txt").read_text(encoding="utf-8")
    questoes = "\n\n".join(_descricao_questao(q, m) for q, m in zip(av["questoes"], marcadas))
    return modelo.format(n_questoes=C.N_QUESTOES, questoes=questoes)


def esquema_feedback() -> dict:
    return {
        "type": "object", "additionalProperties": False, "required": ["feedbacks"],
        "properties": {"feedbacks": {
            "type": "array", "minItems": C.N_QUESTOES, "maxItems": C.N_QUESTOES,
            "items": {"type": "object", "additionalProperties": False,
                      "required": ["questao", "marcada", "correta", "resultado", "texto"],
                      "properties": {
                          "questao": {"type": "integer", "minimum": 1, "maximum": C.N_QUESTOES},
                          "marcada": {"type": "string"},
                          "correta": {"type": "string"},
                          "resultado": {"type": "string", "enum": [ACERTOU, ERROU, SEM_RESPOSTA]},
                          "texto": {"type": "string", "minLength": 1}}}}},
    }


def extrair_feedback(texto: str | None) -> tuple[dict | None, str | None]:
    if not texto:
        return None, "resposta vazia"
    bruto = texto.strip()
    m = re.search(r"```(?:json)?\s*(.*?)```", bruto, re.S | re.I)
    if m:
        bruto = m.group(1).strip()
    elif not (bruto.startswith("{") and bruto.endswith("}")):
        i, j = bruto.find("{"), bruto.rfind("}")
        if i >= 0 and j > i:
            bruto = bruto[i:j + 1]
    try:
        obj = json.loads(bruto)
        jsonschema.validate(obj, esquema_feedback())
    except (json.JSONDecodeError, jsonschema.ValidationError) as e:
        return None, str(e)[:300]
    if sorted(f["questao"] for f in obj["feedbacks"]) != list(range(1, C.N_QUESTOES + 1)):
        return None, "questões repetidas ou ausentes"
    return obj, None


# ---------------------------------------------------------------------------
# Itens a gerar: leituras dos modelos de visão + controle (ground truth)
# ---------------------------------------------------------------------------
def itens_pendentes(dados: Path, leituras: Path, fontes: list[str] | None) -> list[dict]:
    with open(dados / "manifest.csv", encoding="utf-8") as f:
        man = {l["imagem_id"]: l for l in csv.DictReader(f)}
    itens = []
    # controle: um por gabarito, a partir do ground truth
    vistos = set()
    for l in man.values():
        if l["gabarito_id"] not in vistos:
            vistos.add(l["gabarito_id"])
            itens.append({"fonte": CONTROLE, "item_id": l["gabarito_id"], "gabarito_id": l["gabarito_id"],
                          "nivel": None, "marcadas": json.loads(l["classes"]), "leitura_ok": True})
    if leituras.exists():
        with closing(sqlite3.connect(f"file:{leituras}?mode=ro", uri=True, timeout=60)) as con:
            rows = con.execute(
                "SELECT imagem_id, modelo, saida_texto FROM chamadas WHERE status='concluida' AND versao_prompt=? "
                "ORDER BY id", (VERSAO_PROMPT_LEITURA,)).fetchall()
        ultimas = {(i, m): t for i, m, t in rows}
        for (img, modelo), texto in ultimas.items():
            if img not in man:
                continue
            leitura, _ = extrair_json(texto)
            marcadas = None
            if leitura:
                por_q = {r["questao"]: r["marcacao"] for r in leitura["respostas"]}
                marcadas = [por_q[q] for q in range(1, C.N_QUESTOES + 1)]
            itens.append({"fonte": modelo, "item_id": img, "gabarito_id": man[img]["gabarito_id"],
                          "nivel": man[img]["nivel"], "marcadas": marcadas, "leitura_ok": leitura is not None})
    elif fontes != [CONTROLE]:
        print(f"   aviso: banco de leituras '{leituras}' não encontrado; apenas '{CONTROLE}' disponível.", flush=True)
    if fontes:
        itens = [i for i in itens if i["fonte"] in fontes]
    ordem_nivel = {n: k for k, n in enumerate([None] + C.NIVEIS)}
    itens.sort(key=lambda i: (i["gabarito_id"], ordem_nivel.get(i["nivel"], 9), i["fonte"]))
    return itens


# ---------------------------------------------------------------------------
# Registro
# ---------------------------------------------------------------------------
class RegistroFeedback:
    def __init__(self, caminho: Path):
        caminho.parent.mkdir(parents=True, exist_ok=True)
        self.con = sqlite3.connect(caminho, timeout=60)
        self.con.execute("PRAGMA journal_mode=WAL")
        self.con.executescript("""
        CREATE TABLE IF NOT EXISTS feedbacks (
            id INTEGER PRIMARY KEY,
            fonte TEXT, item_id TEXT, gabarito_id TEXT, nivel TEXT,
            gerador TEXT, model_version TEXT, versao_prompt TEXT, hash_prompt TEXT, versao_avaliacao TEXT,
            entrada TEXT, tentativa INTEGER, status TEXT, http_status INTEGER, erro TEXT,
            inicio_utc TEXT, dia_pacifico TEXT, latencia_ms INTEGER,
            tokens_entrada INTEGER, tokens_saida INTEGER, tokens_raciocinio INTEGER,
            saida_texto TEXT, json_valido INTEGER, erro_validacao TEXT
        );
        CREATE INDEX IF NOT EXISTS ix_fb ON feedbacks(fonte, item_id, versao_prompt, status);
        CREATE INDEX IF NOT EXISTS ix_fb_dia ON feedbacks(gerador, dia_pacifico);
        """)

    def concluido(self, fonte, item_id, versao) -> bool:
        return self.con.execute(
            "SELECT 1 FROM feedbacks WHERE fonte=? AND item_id=? AND versao_prompt=? "
            "AND status IN ('concluido','sem_leitura') LIMIT 1", (fonte, item_id, versao)).fetchone() is not None

    def requisicoes_no_dia(self, modelo, dia) -> int:
        return self.con.execute("SELECT COUNT(*) FROM feedbacks WHERE gerador=? AND dia_pacifico=? "
                                "AND http_status IS NOT NULL", (modelo, dia)).fetchone()[0]

    def gravar(self, **c):
        self.con.execute(f"INSERT INTO feedbacks ({','.join(c)}) VALUES ({','.join('?' * len(c))})", list(c.values()))
        self.con.commit()


# ---------------------------------------------------------------------------
# Gerador simulado (teste do pipeline e da checagem de coerência)
# ---------------------------------------------------------------------------
class SimuladoFeedback:
    nome, tier = "simulado", "local"

    def ler(self, modelo, _img, prompt, ctx) -> Resposta:
        rng = random.Random(f"{ctx['fonte']}|{ctx['item_id']}")
        av, marcadas = ctx["av"], ctx["marcadas"]
        itens = []
        for q, m in zip(av["questoes"], marcadas):
            c = q["correta"]
            res = resultado_esperado(m, c)
            if res == ACERTOU:
                txt = f"Você acertou: a alternativa {c} é a correta. {q['alternativas'][c]['justificativa']}"
            elif res == ERROU:
                txt = (f"A alternativa {m} está errada. {q['alternativas'][m]['justificativa']} "
                       f"A correta é a {c}; revise o conteúdo.")
            else:
                txt = f"Sua resposta não pôde ser considerada. A correta é a {c}; revise o conteúdo."
            if rng.random() < 0.04:  # erro injetado: cita uma letra que não deveria
                outra = rng.choice([a for a in C.ALTERNATIVAS if a not in (m, c)])
                txt += f" A alternativa {outra} também merece atenção."
            if rng.random() < 0.03 and res != ACERTOU:  # erro injetado: diz que acertou
                txt = "Parabéns, você acertou! " + txt
            itens.append({"questao": q["numero"], "marcada": m, "correta": c, "resultado": res, "texto": txt})
        return Resposta(ok=True, http_status=200, texto=json.dumps({"feedbacks": itens}, ensure_ascii=False),
                        model_version="sim-feedback-0", tokens_entrada=2000, tokens_saida=900, latencia_ms=50)


# ---------------------------------------------------------------------------
# Execução
# ---------------------------------------------------------------------------
def executar(dados: Path, leituras: Path, db_path: Path, gerador: str, avaliacao: Path,
             fontes: list[str] | None, rodadas: int, intervalo_min: float, esperar_virada: bool):
    av = carregar_avaliacao(avaliacao, dados)
    probs = verificar_blocos(av)
    if probs:
        raise SystemExit(f"Bloco determinístico inconsistente: {probs[:5]}")
    db = RegistroFeedback(db_path)
    sim = gerador.startswith("sim-")
    prov = SimuladoFeedback() if sim else GeminiAPI(os.environ["GEMINI_API_KEY"])
    lim = Limitador(gerador, db, tokens_estimados=TOKENS_ESTIMADOS)
    for rodada in range(1, rodadas + 1):
        itens = [i for i in itens_pendentes(dados, leituras, fontes)
                 if not db.concluido(i["fonte"], i["item_id"], VERSAO_PROMPT_FEEDBACK)]
        print(f"\n##### Rodada {rodada}/{rodadas} — {datetime.now():%d/%m %H:%M} — {len(itens)} pendentes", flush=True)
        if not itens:
            break
        seguidos, parar = 0, False
        for n, it in enumerate(itens, 1):
            if not sim and lim.restantes_hoje() <= 0:
                if not esperar_virada:
                    print("   cota diária atingida; retome após a meia-noite do Pacífico.", flush=True)
                    parar = True
                    break
                s = segundos_ate_virada()
                print(f"   cota diária atingida; aguardando {s / 3600:.1f} h até a virada.", flush=True)
                time.sleep(s)
            res = _processar(prov, gerador, it, av, lim, db, n, len(itens), sim)
            if res == "cota_dia" and esperar_virada:
                s = segundos_ate_virada()
                print(f"   servidor informou cota diária esgotada; aguardando {s / 3600:.1f} h até a virada.", flush=True)
                time.sleep(s)
                res = _processar(prov, gerador, it, av, lim, db, n, len(itens), sim)
            seguidos = seguidos + 1 if res == "indisponivel" else 0
            if res == "cota_dia":
                print("   servidor informou cota diária esgotada; retome após a meia-noite do Pacífico.", flush=True)
                parar = True
                break
            if res == "config":
                return
            if seguidos >= 3:
                print("   gerador indisponível (alta demanda); pausado até a próxima rodada.", flush=True)
                break
        restantes = sum(1 for i in itens_pendentes(dados, leituras, fontes)
                        if not db.concluido(i["fonte"], i["item_id"], VERSAO_PROMPT_FEEDBACK))
        if parar or restantes == 0 or rodada == rodadas:
            break
        print(f"\n{restantes} itens pendentes; próxima rodada em {intervalo_min:.0f} min.", flush=True)
        time.sleep(intervalo_min * 60)
    todos = itens_pendentes(dados, leituras, fontes)
    feitos = sum(1 for i in todos if db.concluido(i["fonte"], i["item_id"], VERSAO_PROMPT_FEEDBACK))
    print(f"\nSituação: {feitos}/{len(todos)} feedbacks concluídos.", flush=True)


def _processar(prov, gerador, it, av, lim, db, n, total, sim) -> str:
    base = dict(fonte=it["fonte"], item_id=it["item_id"], gabarito_id=it["gabarito_id"], nivel=it["nivel"],
                gerador=gerador, versao_prompt=VERSAO_PROMPT_FEEDBACK, versao_avaliacao=av["versao"],
                entrada=json.dumps(it["marcadas"]))
    if not it["leitura_ok"]:  # leitura com JSON inválido: não há o que personalizar
        db.gravar(**base, tentativa=0, status="sem_leitura",
                  inicio_utc=datetime.now(timezone.utc).isoformat(timespec="seconds"))
        print(f"   [{n}/{total}] {it['fonte']}:{it['item_id']}: sem leitura válida (pulado)", flush=True)
        return "ok"
    prompt = prompt_feedback(av, it["marcadas"])
    base["hash_prompt"] = hash_prompt(prompt)
    esperas = list(ESPERAS_INDISPONIVEL_S)
    tent = 0
    while True:
        tent += 1
        if not sim:
            lim.aguardar()
        inicio = datetime.now(timezone.utc).isoformat(timespec="seconds")
        r = prov.ler(gerador, None, prompt, {**it, "av": av})
        lim.atualizar_estimativa(r.tokens_entrada)
        obj, err = extrair_feedback(r.texto) if r.ok else (None, None)
        erro = r.erro or ""
        if r.ok:
            status, res = "concluido", "ok"
        elif r.http_status == 429 and "PerDay" in erro:
            status, res = "cota_dia", "cota_dia"
        elif r.http_status == 429:
            status, res = ("nova_tentativa", None) if tent < C.MAX_TENTATIVAS else ("falhou", "falhou")
        elif r.http_status in INDISPONIVEL:
            status, res = ("nova_tentativa", None) if esperas else ("indisponivel", "indisponivel")
        else:
            status, res = "falhou", "config"
        db.gravar(**base, model_version=r.model_version, tentativa=tent, status=status, http_status=r.http_status,
                  erro=r.erro, inicio_utc=inicio, dia_pacifico=dia_pacifico(), latencia_ms=r.latencia_ms,
                  tokens_entrada=r.tokens_entrada, tokens_saida=r.tokens_saida, tokens_raciocinio=r.tokens_raciocinio,
                  saida_texto=r.texto, json_valido=None if not r.ok else int(obj is not None), erro_validacao=err)
        marca = "ok" if obj else ("JSON inválido" if r.ok else f"erro {r.http_status} ({status})")
        print(f"   [{n}/{total}] {it['fonte']}:{it['item_id']} t{tent}: {marca} ({r.latencia_ms} ms, "
              f"in={r.tokens_entrada}, out={r.tokens_saida}, think={r.tokens_raciocinio})", flush=True)
        if res == "config":
            print(f"   ERRO DE CONFIGURAÇÃO:\n{erro[:800]}")
        if res is not None:
            return res
        espera = r.retry_apos_s or (esperas.pop(0) if r.http_status in INDISPONIVEL else 2 ** tent * 5)
        time.sleep(espera + random.uniform(0, espera * 0.2))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dados", type=Path)
    ap.add_argument("--leituras", type=Path, help="banco das leituras (bateria)")
    ap.add_argument("--db", type=Path, help="banco do feedback")
    ap.add_argument("--gerador", default=GERADOR_PADRAO)
    ap.add_argument("--avaliacao", type=Path, default=AVALIACAO_PADRAO)
    ap.add_argument("--fontes", help="limitar a estas fontes (modelos de leitura e/ou 'controle')")
    ap.add_argument("--rodadas", type=int, default=1)
    ap.add_argument("--intervalo-min", type=float, default=5)
    ap.add_argument("--esperar-virada", action="store_true")
    ap.add_argument("--exemplo-bloco", type=int, metavar="QUESTAO", help="só imprime o bloco determinístico de exemplo")
    a = ap.parse_args()
    if a.exemplo_bloco is not None:
        if not (1 <= a.exemplo_bloco <= C.N_QUESTOES):
            ap.error(f"--exemplo-bloco deve estar entre 1 e {C.N_QUESTOES}")
        av = carregar_avaliacao(a.avaliacao)
        q = av["questoes"][a.exemplo_bloco - 1]
        errada = next(x for x in C.ALTERNATIVAS if x != q["correta"])
        print(montar_bloco(q, errada))
        return
    if not (a.dados and a.leituras and a.db):
        ap.error("--dados, --leituras e --db são obrigatórios")
    fontes = [x.strip() for x in a.fontes.split(",")] if a.fontes else None
    executar(a.dados, a.leituras, a.db, a.gerador, a.avaliacao, fontes, a.rodadas, a.intervalo_min, a.esperar_virada)


if __name__ == "__main__":
    main()
