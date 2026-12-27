#!/usr/bin/env python3
"""Cadastra os produtos de loja/produtos.json, com foto e estoque. Pode repetir: produto com o mesmo nome é atualizado.

Uso: PORCIA_ADMIN_TOKEN=... python3 scripts/semear.py http://localhost:8080 [--pedidos URL] [--estoque N]
"""
import argparse
import json
import os
import pathlib
import socket
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

RAIZ = pathlib.Path(__file__).resolve().parent.parent
TENTATIVAS = 30


_resolver = socket.getaddrinfo


def resolver_local(nome, *resto, **opcoes):
    """Nem todo sistema sabe que qualquer-coisa.localhost é a própria máquina (RFC 6761)."""
    return _resolver("127.0.0.1" if str(nome).endswith(".localhost") else nome, *resto, **opcoes)


class SemRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None  # os tokens não seguem para outro endereço


ABRIDOR = urllib.request.build_opener(SemRedirect)


def chamar(base, metodo, caminho, corpo=None, tipo="application/json"):
    dados = json.dumps(corpo).encode() if tipo == "application/json" and corpo is not None else corpo
    cabecalhos = {"Authorization": "Bearer " + os.environ["PORCIA_ADMIN_TOKEN"], "Content-Type": tipo}
    if caminho.startswith("/api/v1/carrinho") and os.environ.get("PORCIA_BORDA_SEGREDO"):
        cabecalhos["X-Porcia-Borda"] = "Bearer " + os.environ["PORCIA_BORDA_SEGREDO"]
    pedido = urllib.request.Request(base + caminho, data=dados, method=metodo, headers=cabecalhos)
    with ABRIDOR.open(pedido, timeout=90) as r:
        texto = r.read()
        return json.loads(texto) if texto else None


def existentes(base):
    achados, pagina = {}, 0
    while True:
        r = chamar(base, "GET", f"/api/v1/produtos?pagina={pagina}")
        achados.update({p["nome"]: p["id"] for p in r["itens"]})
        if not r["temMais"]:
            return achados
        pagina += 1


def semear(base, pedidos, estoque):
    atuais = existentes(base)
    cadastrados = []
    for p in json.loads((RAIZ / "loja" / "produtos.json").read_text()):
        cadastro = {k: p[k] for k in ("nome", "descricao", "precoCentavos", "pesoGramas", "volumeCm3")}
        codigo = atuais.get(p["nome"])
        if codigo:
            chamar(base, "PUT", f"/api/v1/admin/produtos/{codigo}", cadastro)
        else:
            codigo = chamar(base, "POST", "/api/v1/admin/produtos", cadastro)["id"]
        chamar(base, "PUT", f"/api/v1/admin/produtos/{codigo}/foto", (RAIZ / "loja" / "fotos" / f"{p['foto']}.webp").read_bytes(), "image/webp")
        chamar(pedidos, "PUT", f"/api/v1/admin/estoque/{codigo}", {"inicial": p["estoque"] if estoque is None else estoque})
        print(f"{codigo:>4}  {p['nome']}")
        cadastrados.append(codigo)
    for codigo in cadastrados:
        esperar_copia(pedidos, codigo)


def esperar_copia(pedidos, codigo):
    """O produto chega a pedidos por evento. Antes disso, a loja o mostra mas ele não entra no carrinho."""
    limite = time.monotonic() + 90
    while True:
        try:
            chamar(pedidos, "PUT", f"/api/v1/carrinho/itens/{codigo}", {"quantidade": 1})
            return
        except urllib.error.HTTPError as e:
            if e.code != 404:
                raise
        if time.monotonic() > limite:
            sys.exit(f"o produto {codigo} não chegou a pedidos em 90 s: a publicação de eventos está parada?")
        time.sleep(0.5)


def main():
    argumentos = argparse.ArgumentParser(description=__doc__)
    argumentos.add_argument("base")
    argumentos.add_argument("--pedidos", help="endereço de pedidos, quando não é o mesmo (loja pública)")
    argumentos.add_argument("--estoque", type=int, help="mesma quantidade inicial para todos")
    a = argumentos.parse_args()
    socket.getaddrinfo = resolver_local
    for tentativa in range(1, TENTATIVAS + 1):
        try:
            return semear(a.base.rstrip("/"), (a.pedidos or a.base).rstrip("/"), a.estoque)
        except urllib.error.HTTPError as e:
            if e.code not in (502, 503, 504) or tentativa == TENTATIVAS:
                sys.exit(f"{e.url} respondeu {e.code}: {e.read().decode(errors='replace')[:300]}")
        except urllib.error.URLError as e:
            if tentativa == TENTATIVAS:
                sys.exit(f"sem resposta: {e.reason}")
        time.sleep(4)


if __name__ == "__main__":
    main()
