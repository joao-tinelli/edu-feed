"""Prompt de leitura e esquema JSON, derivados da configuração (RNF09)."""
from __future__ import annotations

import hashlib
import json
import re
from pathlib import Path

import jsonschema

from . import config as C

VERSAO_PROMPT = "leitura_v2"  # escolhido no piloto 4; v3 (+ instruções para folha inclinada) não melhorou

FRASE_GUIA_RA = {
    True: "Os números impressos em cinza dentro dos quadrados são apenas guias.",
    False: "Os quadrados não têm números dentro: o dígito de cada quadrado é a sua posição na linha "
           "(0 a 9, da esquerda para a direita), indicada pelos cabeçalhos acima e abaixo do bloco.",
}


def layout_tem_guias_ra(versao_gerador: str) -> bool:
    """Layouts até 1.1 têm dígitos-guia dentro dos quadrados do RA; a partir de 1.2, não."""
    maj, mnr = (int(x) for x in versao_gerador.split(".")[:2])
    return (maj, mnr) < (1, 2)
_PASTA_PROMPTS = Path(__file__).resolve().parent.parent / "prompts"


def esquema_leitura() -> dict:
    return {
        "type": "object",
        "additionalProperties": False,
        "required": ["ra", "ra_confianca", "respostas"],
        "properties": {
            # o formato do RA é conferido à parte (ra_valido): um RA errado vai para a
            # fila de revisão (RF13), mas não descarta as marcações lidas
            "ra": {"type": "string"},
            "ra_confianca": {"type": "number", "minimum": 0, "maximum": 1},
            "respostas": {
                "type": "array",
                "minItems": C.N_QUESTOES,
                "maxItems": C.N_QUESTOES,
                "items": {
                    "type": "object",
                    "additionalProperties": False,
                    "required": ["questao", "marcacao", "confianca"],
                    "properties": {
                        "questao": {"type": "integer", "minimum": 1, "maximum": C.N_QUESTOES},
                        "marcacao": {"type": "string", "enum": C.CLASSES},
                        "confianca": {"type": "number", "minimum": 0, "maximum": 1},
                    },
                },
            },
        },
    }


def prompt_leitura(versao: str = VERSAO_PROMPT, guias_ra: bool = False) -> str:
    modelo = (_PASTA_PROMPTS / f"{versao}.txt").read_text(encoding="utf-8")
    exemplo = {
        "ra": "0" * C.N_DIGITOS_RA,
        "ra_confianca": 0.0,
        "respostas": [{"questao": i + 1, "marcacao": "A", "confianca": 0.0} for i in range(2)],
    }
    return modelo.format(
        n_questoes=C.N_QUESTOES,
        n_digitos=C.N_DIGITOS_RA,
        alternativas=", ".join(C.ALTERNATIVAS),
        primeira=C.ALTERNATIVAS[0],
        ultima=C.ALTERNATIVAS[-1],
        branco=C.BRANCO, multipla=C.MULTIPLA, ilegivel=C.ILEGIVEL,
        exemplo=json.dumps(exemplo, ensure_ascii=False),
        frase_guia_ra=FRASE_GUIA_RA[guias_ra],
    )


def hash_prompt(texto: str) -> str:
    return hashlib.sha256(texto.encode("utf-8")).hexdigest()[:16]


_CERCA = re.compile(r"```(?:json)?\s*(.*?)```", re.S)


def extrair_json(texto: str) -> tuple[dict | None, str | None]:
    """Extrai e valida o JSON da resposta. Devolve (objeto, erro)."""
    if texto is None:
        return None, "resposta vazia"
    bruto = texto.strip()
    m = _CERCA.search(bruto)
    if m:
        bruto = m.group(1).strip()
    elif not bruto.startswith("{"):
        i, j = bruto.find("{"), bruto.rfind("}")
        if i >= 0 and j > i:
            bruto = bruto[i:j + 1]
    try:
        obj = json.loads(bruto)
    except json.JSONDecodeError as e:
        return None, f"JSON malformado: {e}"
    try:
        jsonschema.validate(obj, esquema_leitura())
    except jsonschema.ValidationError as e:
        return None, f"fora do esquema: {e.message}"
    qs = sorted(r["questao"] for r in obj["respostas"])
    if qs != list(range(1, C.N_QUESTOES + 1)):
        return None, "questões repetidas ou ausentes"
    obj["ra_valido"] = ra_valido(obj["ra"])
    return obj, None


def ra_valido(ra: str) -> bool:
    return bool(re.fullmatch(rf"[0-9]{{{C.N_DIGITOS_RA}}}", ra or ""))
