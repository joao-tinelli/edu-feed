"""Cliente VLM do piloto: interface abstrata, provedor Gemini API (REST),
provedor simulado, limitador por cota, novas tentativas e registro (RF03, RF05,
RNF03, RNF04, RNF10).

Uso:
    export GEMINI_API_KEY=...
    python -m edufeed.cliente_vlm --dados dados/piloto --lista dados/piloto/piloto_api.txt \
        --modelos gemma-4-31b-it,gemma-4-26b-a4b-it,gemini-3.5-flash-lite,gemini-3.1-flash-lite \
        --db resultados/piloto.sqlite

    # teste sem API (provedor simulado):
    python -m edufeed.cliente_vlm --dados dados/piloto --modelos sim-forte,sim-fraco --db resultados/sim.sqlite
"""
from __future__ import annotations

import abc
import argparse
import base64
import csv
import json
import os
import random
import sqlite3
import time
from collections import deque
from dataclasses import dataclass, field
from datetime import datetime, timedelta, timezone
from pathlib import Path
from zoneinfo import ZoneInfo

import requests

from . import config as C
from .esquema import VERSAO_PROMPT, extrair_json, hash_prompt, layout_tem_guias_ra, prompt_leitura

PACIFICO = ZoneInfo("America/Los_Angeles")


def dia_pacifico(t: float | None = None) -> str:
    return datetime.fromtimestamp(t or time.time(), PACIFICO).strftime("%Y-%m-%d")


# ---------------------------------------------------------------------------
# Resposta normalizada de qualquer provedor
# ---------------------------------------------------------------------------
@dataclass
class Resposta:
    ok: bool                       # chegou uma resposta do modelo (mesmo com JSON inválido)
    http_status: int | None
    texto: str | None = None
    model_version: str | None = None
    response_id: str | None = None
    tokens_entrada: int | None = None
    tokens_saida: int | None = None
    tokens_raciocinio: int | None = None
    latencia_ms: int | None = None
    erro: str | None = None
    retry_apos_s: float | None = None
    corpo_bruto: str | None = None
    extra: dict = field(default_factory=dict)


class ProvedorVLM(abc.ABC):
    """Interface abstrata (RF03): troca de provedor sem mexer no resto."""
    nome: str
    tier: str
    modo: str = "sincrono"

    @abc.abstractmethod
    def ler(self, modelo: str, imagem_jpeg: bytes | None, prompt: str, contexto: dict) -> Resposta: ...

    @abc.abstractmethod
    def parametros(self, modelo: str) -> dict: ...


class GeminiAPI(ProvedorVLM):
    nome, tier = "google-ai-studio", "gratuito"

    def __init__(self, chave: str, timeout_s: int = 120):
        self.chave = chave
        self.timeout_s = timeout_s
        self.sessao = requests.Session()

    def parametros(self, modelo: str) -> dict:
        m = C.MODELOS[modelo]
        p = {"thinking_level": m["thinking_level"], "media_resolution": m["media_resolution"],
             "max_tokens_saida": C.MAX_TOKENS_SAIDA}
        if m["temperatura"] is not None:
            p["temperatura"] = m["temperatura"]
        return p

    def _corpo(self, modelo: str, img: bytes | None, prompt: str) -> dict:
        """Com img=None, a chamada é só de texto (usada no feedback)."""
        p = self.parametros(modelo)
        partes = []
        if img is not None:
            parte_img = {"inline_data": {"mime_type": "image/jpeg", "data": base64.b64encode(img).decode()}}
            if p.get("media_resolution"):
                parte_img["media_resolution"] = {"level": p["media_resolution"]}
            partes.append(parte_img)
        gen = {"maxOutputTokens": p["max_tokens_saida"]}
        if "temperatura" in p:
            gen["temperature"] = p["temperatura"]
        if p.get("thinking_level"):
            gen["thinkingConfig"] = {"thinkingLevel": p["thinking_level"]}
        # imagem antes do texto (ordem recomendada para entradas multimodais)
        partes.append({"text": prompt})
        return {"contents": [{"role": "user", "parts": partes}], "generationConfig": gen}

    def ler(self, modelo, imagem_jpeg, prompt, contexto) -> Resposta:
        url = C.API_URL.format(modelo=modelo)
        t0 = time.monotonic()
        try:
            r = self.sessao.post(url, headers={"x-goog-api-key": self.chave, "Content-Type": "application/json"},
                                 json=self._corpo(modelo, imagem_jpeg, prompt), timeout=self.timeout_s)
        except requests.RequestException as e:
            return Resposta(ok=False, http_status=None, erro=f"rede: {e}",
                            latencia_ms=int((time.monotonic() - t0) * 1000))
        lat = int((time.monotonic() - t0) * 1000)
        if r.status_code != 200:
            retry = None
            try:
                for det in r.json().get("error", {}).get("details", []):
                    if det.get("@type", "").endswith("RetryInfo"):
                        retry = float(str(det.get("retryDelay", "0s")).rstrip("s"))
            except ValueError:
                pass
            return Resposta(ok=False, http_status=r.status_code, erro=r.text[:2000], latencia_ms=lat,
                            retry_apos_s=retry, corpo_bruto=r.text[:20000])
        dados = r.json()
        cand = (dados.get("candidates") or [{}])[0]
        partes = cand.get("content", {}).get("parts", []) or []
        texto = "".join(p.get("text", "") for p in partes if not p.get("thought"))
        uso = dados.get("usageMetadata", {})
        return Resposta(
            ok=True, http_status=200, texto=texto, model_version=dados.get("modelVersion"),
            response_id=dados.get("responseId"), tokens_entrada=uso.get("promptTokenCount"),
            tokens_saida=uso.get("candidatesTokenCount"), tokens_raciocinio=uso.get("thoughtsTokenCount"),
            latencia_ms=lat, corpo_bruto=json.dumps(dados)[:50000],
            extra={"finishReason": cand.get("finishReason")},
        )


class Simulado(ProvedorVLM):
    """Leitor falso para testar o pipeline sem API: parte do ground truth e
    injeta erros com probabilidade dependente do nível da foto."""
    nome, tier = "simulado", "local"
    ERRO = {"sim-forte": {"boa": 0.01, "ruim": 0.04, "pessima": 0.12},
            "sim-fraco": {"boa": 0.04, "ruim": 0.12, "pessima": 0.30}}

    def parametros(self, modelo):
        return {"taxas_erro": self.ERRO[modelo]}

    def ler(self, modelo, imagem_jpeg, prompt, contexto) -> Resposta:
        rng = random.Random(f"{modelo}|{contexto['imagem_id']}")
        p = self.ERRO[modelo].get(contexto["nivel"], self.ERRO[modelo]["ruim"])
        if rng.random() < p / 2:
            return Resposta(ok=True, http_status=200, texto="Não consegui ler a folha com segurança.",
                            model_version=f"{modelo}-0", tokens_entrada=1500, tokens_saida=12, latencia_ms=900)
        ra = "".join(d if rng.random() > p else rng.choice("0123456789?") for d in contexto["ra"])
        resp = []
        for q, cl in enumerate(contexto["classes"]):
            erro = rng.random() < (p * 3 if cl in (C.ILEGIVEL, C.MULTIPLA) else p)
            lido = rng.choice([c for c in C.CLASSES if c != cl]) if erro else cl
            conf = round(rng.uniform(0.4, 0.8) if erro else rng.uniform(0.75, 1.0), 2)
            resp.append({"questao": q + 1, "marcacao": lido, "confianca": conf})
        corpo = json.dumps({"ra": ra, "ra_confianca": 0.9, "respostas": resp})
        if rng.random() < 0.3:
            corpo = f"```json\n{corpo}\n```"
        return Resposta(ok=True, http_status=200, texto=corpo, model_version=f"{modelo}-0",
                        tokens_entrada=1500, tokens_saida=300, tokens_raciocinio=0,
                        latencia_ms=int(rng.uniform(800, 4000)))


# ---------------------------------------------------------------------------
# Limitador por cota (RPM, TPM e RPD com margem)
# ---------------------------------------------------------------------------
class Limitador:
    def __init__(self, modelo: str, db: "Registro", margem: float = C.MARGEM_COTA, tokens_estimados: int | None = None):
        m = dict(C.MODELOS.get(modelo, {"rpm": 10_000, "tpm": 10**9, "rpd": 10**9, "tokens_entrada_estimados": 0}))
        if tokens_estimados is not None:
            m["tokens_entrada_estimados"] = tokens_estimados
        self.modelo, self.db = modelo, db
        self.rpm = max(int(m["rpm"] * (1 - margem)), 1)
        self.tpm = max(int(m["tpm"] * (1 - margem)), 1)
        self.rpd = max(int(m["rpd"] * (1 - margem)), 1)
        self.est_tokens = m["tokens_entrada_estimados"]
        self.req: deque[float] = deque()
        self.tok: deque[tuple[float, int]] = deque()

    def atualizar_estimativa(self, tokens: int | None):
        if tokens:
            self.est_tokens = int(0.7 * self.est_tokens + 0.3 * tokens) if self.est_tokens else tokens

    def restantes_hoje(self) -> int:
        return self.rpd - self.db.requisicoes_no_dia(self.modelo, dia_pacifico())

    def aguardar(self):
        """Bloqueia até poder enviar mais uma requisição sem estourar RPM/TPM."""
        while True:
            agora = time.monotonic()
            while self.req and agora - self.req[0] >= 60:
                self.req.popleft()
            while self.tok and agora - self.tok[0][0] >= 60:
                self.tok.popleft()
            usados = sum(t for _, t in self.tok)
            espera = 0.0
            if len(self.req) >= self.rpm:
                espera = max(espera, 60 - (agora - self.req[0]) + 0.05)
            if self.tok and usados + self.est_tokens > self.tpm:
                espera = max(espera, 60 - (agora - self.tok[0][0]) + 0.05)
            if espera <= 0:
                self.req.append(agora)
                self.tok.append((agora, self.est_tokens))
                return
            time.sleep(min(espera, 60))


def segundos_ate_virada() -> float:
    agora = datetime.now(PACIFICO)
    amanha = (agora + timedelta(days=1)).replace(hour=0, minute=1, second=0, microsecond=0)
    return (amanha - agora).total_seconds()


# ---------------------------------------------------------------------------
# Registro em SQLite (idempotência e RF05)
# ---------------------------------------------------------------------------
class Registro:
    def __init__(self, caminho: Path):
        caminho.parent.mkdir(parents=True, exist_ok=True)
        self.con = sqlite3.connect(caminho, timeout=60)  # vários processos no mesmo banco
        self.con.execute("PRAGMA journal_mode=WAL")
        self.con.executescript("""
        CREATE TABLE IF NOT EXISTS chamadas (
            id INTEGER PRIMARY KEY,
            imagem_id TEXT, gabarito_id TEXT, nivel TEXT,
            provedor TEXT, modelo TEXT, model_version TEXT, response_id TEXT,
            modo TEXT, tier TEXT, versao_prompt TEXT, hash_prompt TEXT, parametros TEXT,
            tentativa INTEGER, status TEXT, http_status INTEGER, erro TEXT,
            inicio_utc TEXT, dia_pacifico TEXT, latencia_ms INTEGER,
            tokens_entrada INTEGER, tokens_saida INTEGER, tokens_raciocinio INTEGER,
            custo_real_usd REAL, custo_equivalente_usd REAL,
            saida_texto TEXT, corpo_bruto TEXT, json_valido INTEGER, erro_validacao TEXT, leitura TEXT,
            finish_reason TEXT
        );
        CREATE INDEX IF NOT EXISTS ix_idem ON chamadas(imagem_id, modelo, versao_prompt, status);
        CREATE INDEX IF NOT EXISTS ix_dia ON chamadas(modelo, dia_pacifico);
        """)

    def concluida(self, imagem_id, modelo, versao_prompt) -> bool:
        return self.con.execute(
            "SELECT 1 FROM chamadas WHERE imagem_id=? AND modelo=? AND versao_prompt=? AND status='concluida' LIMIT 1",
            (imagem_id, modelo, versao_prompt)).fetchone() is not None

    def requisicoes_no_dia(self, modelo, dia) -> int:
        return self.con.execute(
            "SELECT COUNT(*) FROM chamadas WHERE modelo=? AND dia_pacifico=? AND http_status IS NOT NULL",
            (modelo, dia)).fetchone()[0]

    def gravar(self, **c):
        cols = ",".join(c.keys())
        self.con.execute(f"INSERT INTO chamadas ({cols}) VALUES ({','.join('?' * len(c))})", list(c.values()))
        self.con.commit()


def custo_equivalente(modelo: str, r: Resposta) -> float | None:
    preco = C.MODELOS.get(modelo, {}).get("preco_usd_m")
    if not preco or r.tokens_entrada is None:
        return None
    ano = datetime.now().strftime("%Y")
    pin, pout = preco.get(ano) or preco[max(preco)]
    saida = (r.tokens_saida or 0) + (r.tokens_raciocinio or 0)
    return round((r.tokens_entrada * pin + saida * pout) / 1e6, 8)


# ---------------------------------------------------------------------------
# Execução
# ---------------------------------------------------------------------------
# Erros de capacidade do servidor (503 "high demand", 500/502/504, rede) não são
# falhas da leitura: o item fica "indisponivel" e volta na próxima rodada.
INDISPONIVEL = {500, 502, 503, 504, None}
ESPERAS_INDISPONIVEL_S = [30, 90, 240]   # só para modelos com RPD folgado
COTA_PEQUENA = 50                         # RPD <= isto: não insiste (cada 503 gasta cota)


def _cota_pequena(modelo: str) -> bool:
    return C.MODELOS.get(modelo, {}).get("rpd", 10**9) <= COTA_PEQUENA


def executar(dados: Path, ids: list[str] | None, modelos: list[str], db_path: Path,
             esperar_virada: bool = False, provedor: ProvedorVLM | None = None,
             rodadas: int = 1, intervalo_min: float = 30):
    with open(dados / "manifest.csv", encoding="utf-8") as f:
        manifest = {l["imagem_id"]: l for l in csv.DictReader(f)}
    itens = [manifest[i] for i in (ids or list(manifest))]
    versoes = {it["versao_gerador"] for it in itens}
    if len(versoes) != 1:
        raise SystemExit(f"manifest com mais de uma versão do gerador: {versoes}")
    prompt = prompt_leitura(VERSAO_PROMPT, layout_tem_guias_ra(versoes.pop()))
    hp = hash_prompt(prompt)
    db = Registro(db_path)
    provs = {m: provedor or (Simulado() if m.startswith("sim-") else GeminiAPI(os.environ["GEMINI_API_KEY"]))
             for m in modelos}
    lims = {m: Limitador(m, db) for m in modelos}
    encerrados: set[str] = set()   # erro de configuração ou cota do dia

    for rodada in range(1, rodadas + 1):
        ativos = [m for m in modelos if m not in encerrados]
        pendentes_total = 0
        print(f"\n##### Rodada {rodada}/{rodadas} — {datetime.now().strftime('%d/%m %H:%M')}")
        for modelo in ativos:
            pend = [it for it in itens if not db.concluida(it["imagem_id"], modelo, VERSAO_PROMPT)]
            print(f"\n== {modelo}: {len(pend)} pendentes de {len(itens)} (prompt {VERSAO_PROMPT}/{hp})")
            seguidos = 0
            limite_seguidos = 1 if _cota_pequena(modelo) else 3
            for n, it in enumerate(pend, 1):
                if lims[modelo].restantes_hoje() <= 0:
                    if esperar_virada:
                        s = segundos_ate_virada()
                        print(f"   cota diária atingida; aguardando {s / 3600:.1f} h até a virada.")
                        time.sleep(s)
                    else:
                        print(f"   cota diária de {modelo} atingida; retome após a meia-noite do Pacífico.")
                        encerrados.add(modelo)
                        break
                res = _processar(provs[modelo], modelo, it, dados, prompt, hp, lims[modelo], db, n, len(pend))
                if res == "indisponivel":
                    seguidos += 1
                    if seguidos >= limite_seguidos:
                        print(f"   {modelo} indisponível (alta demanda); pausado até a próxima rodada.")
                        break
                else:
                    seguidos = 0
                if res == "cota_dia" and esperar_virada:
                    s_ = segundos_ate_virada()
                    print(f"   servidor informou cota diária esgotada; aguardando {s_ / 3600:.1f} h até a virada.")
                    time.sleep(s_)
                    continue
                if res in ("config", "cota_dia"):
                    if res == "cota_dia":
                        print(f"   servidor informou cota diária de {modelo} esgotada; retome após a virada.")
                    encerrados.add(modelo)
                    break
            pendentes_total += sum(1 for it in itens if not db.concluida(it["imagem_id"], modelo, VERSAO_PROMPT))
        if pendentes_total == 0 or rodada == rodadas or len(encerrados) == len(modelos):
            break
        print(f"\n{pendentes_total} itens pendentes; próxima rodada em {intervalo_min:.0f} min.")
        time.sleep(intervalo_min * 60)
    _resumo_execucao(db, modelos, itens)


def _resumo_execucao(db: "Registro", modelos, itens):
    print("\nSituação:")
    for m in modelos:
        feitos = sum(1 for it in itens if db.concluida(it["imagem_id"], m, VERSAO_PROMPT))
        print(f"   {m:24s} {feitos}/{len(itens)} concluídas")


def _processar(prov, modelo, it, dados, prompt, hp, lim, db, n, total) -> str:
    """Devolve: ok | falhou | indisponivel | cota_dia | config."""
    img = (dados / it["arquivo"]).read_bytes()
    ctx = {"imagem_id": it["imagem_id"], "nivel": it["nivel"], "ra": it["ra"], "classes": json.loads(it["classes"])}
    tent = 0
    esperas = [] if _cota_pequena(modelo) else list(ESPERAS_INDISPONIVEL_S)
    while True:
        tent += 1
        if isinstance(prov, GeminiAPI):
            lim.aguardar()
        inicio = datetime.now(timezone.utc).isoformat(timespec="seconds")
        r = prov.ler(modelo, img, prompt, ctx)
        lim.atualizar_estimativa(r.tokens_entrada)
        leitura, err_val = (extrair_json(r.texto) if r.ok else (None, None))
        erro = r.erro or ""
        if r.ok:
            status, res = "concluida", "ok"
        elif r.http_status == 429 and "PerDay" in erro:
            status, res = "cota_dia", "cota_dia"
        elif r.http_status == 429:
            status, res = ("nova_tentativa", None) if tent < C.MAX_TENTATIVAS else ("falhou", "falhou")
        elif r.http_status in INDISPONIVEL:
            status, res = ("nova_tentativa", None) if esperas else ("indisponivel", "indisponivel")
        else:  # 400, 403, 404...: problema de configuração, não adianta repetir
            status, res = "falhou", "config"
        db.gravar(
            imagem_id=it["imagem_id"], gabarito_id=it["gabarito_id"], nivel=it["nivel"],
            provedor=prov.nome, modelo=modelo, model_version=r.model_version, response_id=r.response_id,
            modo=prov.modo, tier=prov.tier, versao_prompt=VERSAO_PROMPT, hash_prompt=hp,
            parametros=json.dumps(prov.parametros(modelo)), tentativa=tent, status=status,
            http_status=r.http_status, erro=r.erro, inicio_utc=inicio, dia_pacifico=dia_pacifico(),
            latencia_ms=r.latencia_ms, tokens_entrada=r.tokens_entrada, tokens_saida=r.tokens_saida,
            tokens_raciocinio=r.tokens_raciocinio, custo_real_usd=0.0 if prov.tier != "pago" else None,
            custo_equivalente_usd=custo_equivalente(modelo, r), saida_texto=r.texto, corpo_bruto=r.corpo_bruto,
            json_valido=None if not r.ok else int(leitura is not None), erro_validacao=err_val,
            leitura=json.dumps(leitura) if leitura else None, finish_reason=r.extra.get("finishReason"),
        )
        marca = "ok" if leitura else ("JSON inválido" if r.ok else f"erro {r.http_status} ({status})")
        print(f"   [{n}/{total}] {it['imagem_id']} t{tent}: {marca} ({r.latencia_ms} ms, in={r.tokens_entrada}, "
              f"out={r.tokens_saida}, think={r.tokens_raciocinio})", flush=True)
        if res == "config":
            print(f"   ERRO DE CONFIGURAÇÃO em {modelo}; corrija config.py:\n{erro[:800]}")
        if res is not None:
            return res
        espera = r.retry_apos_s or (esperas.pop(0) if r.http_status in INDISPONIVEL else 2 ** tent * 5)
        time.sleep(espera + random.uniform(0, espera * 0.2))  # espera crescente com jitter


def _usar_prompt(versao: str):
    global VERSAO_PROMPT
    VERSAO_PROMPT = versao


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dados", type=Path, required=True)
    ap.add_argument("--lista", type=Path, help="arquivo com um imagem_id por linha (padrão: todas)")
    ap.add_argument("--modelos", required=True)
    ap.add_argument("--db", type=Path, required=True)
    ap.add_argument("--prompt", default=VERSAO_PROMPT, help=f"versão do prompt (padrão: {VERSAO_PROMPT})")
    ap.add_argument("--rodadas", type=int, default=1,
                    help="repete a passada pelos pendentes N vezes (útil quando há 503 por alta demanda)")
    ap.add_argument("--intervalo-min", type=float, default=30, help="minutos entre rodadas")
    ap.add_argument("--esperar-virada", action="store_true",
                    help="ao atingir o RPD, dorme até a virada do dia no Pacífico em vez de parar")
    a = ap.parse_args()
    _usar_prompt(a.prompt)
    ids = [l.strip() for l in a.lista.read_text().splitlines() if l.strip()] if a.lista else None
    executar(a.dados, ids, [m.strip() for m in a.modelos.split(",")], a.db, a.esperar_virada,
             rodadas=a.rodadas, intervalo_min=a.intervalo_min)


if __name__ == "__main__":
    main()
