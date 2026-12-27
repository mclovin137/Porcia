#!/usr/bin/env python3
"""O contrato que depende de sessão, da vitrine à confirmação: python3 scripts/contrato.py http://porcia.localhost:8080

O que cabe numa chamada só (forma da resposta e recusas) está em tests/contrato/casos.json.

Usa só o que um visitante alcança. Compra de verdade (o pagamento é falso), então gasta algumas unidades do estoque.
"""
import http.cookiejar
import json
import socket
import sys
import time
import urllib.error
import urllib.request
import uuid

ACORDANDO = (502, 503, 504)
_resolver = socket.getaddrinfo
socket.getaddrinfo = lambda nome, *r, **o: _resolver("127.0.0.1" if str(nome).endswith(".localhost") else nome, *r, **o)


class Visitante:
    """Um navegador: guarda o cookie da sessão."""

    def __init__(self, base):
        self.base = base
        self.cookies = http.cookiejar.CookieJar()
        self.cliente = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.cookies))

    def chamar(self, metodo, caminho, corpo=None, chave=None):
        cabecalhos = {"Content-Type": "application/json", **({"Idempotency-Key": chave} if chave else {})}
        for _ in range(30):
            pedido = urllib.request.Request(self.base + caminho, method=metodo, headers=cabecalhos, data=None if corpo is None else json.dumps(corpo).encode())
            try:
                with self.cliente.open(pedido, timeout=60) as r:
                    texto = r.read()
                    return r.status, json.loads(texto) if texto else None
            except urllib.error.HTTPError as e:
                if e.code not in ACORDANDO:
                    texto = e.read()
                    return e.code, json.loads(texto) if texto.startswith(b"{") else None
            except urllib.error.URLError as e:
                print(f"  sem resposta ({e.reason}); tentando de novo")
            time.sleep(4)
        raise SystemExit("a loja não respondeu em dois minutos")

    def colocar(self, produto, quantidade=1):
        return self.chamar("PUT", f"/api/v1/carrinho/itens/{produto}", {"quantidade": quantidade})

    def comprar(self, total, chave=None, cenario="APROVAR", email="contrato@exemplo.test"):
        return self.chamar("POST", "/api/v1/pedidos", {"email": email, "totalCentavos": total, "cenario": cenario}, chave or uuid.uuid4().hex)


def exigir(condicao, oque):
    print(("ok     " if condicao else "FALHOU ") + oque)
    if not condicao:
        raise SystemExit(1)


def esperar(visitante, pedido, condicao, segundos):
    limite = time.monotonic() + segundos
    while time.monotonic() < limite:
        p = visitante.chamar("GET", f"/api/v1/pedidos/{pedido}")[1]
        if condicao(p):
            return p
        time.sleep(1)
    return visitante.chamar("GET", f"/api/v1/pedidos/{pedido}")[1]


def vitrine(base):
    v = Visitante(base)
    itens = v.chamar("GET", "/api/v1/produtos?busca=acucar")[1]["itens"]
    exigir(any("Açúcar" in p["nome"] for p in itens), "'acucar' encontra 'Açúcar'")
    exigir(v.chamar("GET", "/api/v1/produtos/999999")[0] == 404, "produto inexistente é 404")
    produtos = v.chamar("GET", "/api/v1/produtos")[1]["itens"]
    faixas = v.chamar("GET", "/api/v1/disponibilidade?" + "&".join(f"produto={p['id']}" for p in produtos))[1]
    foto = next(p["foto"] for p in produtos if p["foto"])
    # Endereço assinado só vale para GET; por isso não se usa HEAD.
    with urllib.request.urlopen(foto if foto.startswith("http") else base + foto, timeout=60) as r:
        exigir(r.headers["Content-Type"] == "image/webp" and len(r.read()) > 500, "a foto abre")
    return [p for p in produtos if faixas.get(str(p["id"])) == "DISPONIVEL"], [p for p in produtos if faixas.get(str(p["id"]), "ESGOTADO") == "ESGOTADO"]


def compra(base, produto):
    ana, bia = Visitante(base), Visitante(base)
    total = ana.colocar(produto["id"], 2)[1]["totalCentavos"]
    exigir(total == 2 * produto["precoCentavos"], "o carrinho soma o preço da vitrine")
    exigir(bia.chamar("GET", "/api/v1/carrinho")[1]["itens"] == [], "uma sessão não vê o carrinho da outra")
    status, corpo = ana.comprar(total - 1)
    exigir(status == 409 and corpo["codigo"] == "TOTAL_MUDOU" and corpo["detalhe"]["totalCentavos"] == total, "não cobra um total que a pessoa não viu")
    chave = uuid.uuid4().hex
    status, pedido = ana.comprar(total, chave)
    exigir(status == 201 and pedido["totalCentavos"] == total, "a compra cria um pedido")
    status, repetido = ana.comprar(total, chave)
    exigir(status == 200 and repetido["id"] == pedido["id"], "repetir com a mesma chave devolve o mesmo pedido")
    exigir(ana.comprar(total, chave, email="outro@exemplo.test")[1]["codigo"] == "CHAVE_REUTILIZADA", "a mesma chave com outro conteúdo é recusada")
    exigir(bia.chamar("GET", f"/api/v1/pedidos/{pedido['id']}")[0] == 404, "o pedido de uma sessão não existe para a outra")
    pronto = esperar(ana, pedido["id"], lambda p: p["estado"] == "CONFIRMADO" and p["avisadoEm"], 60)
    exigir(pronto["estado"] == "CONFIRMADO" and pronto["avisadoEm"], "o pedido é confirmado e avisado")
    exigir(ana.chamar("GET", "/api/v1/carrinho")[1]["itens"] == [], "o carrinho fica vazio depois da compra")


def pagamento(base, produto):
    v = Visitante(base)
    total = v.colocar(produto["id"])[1]["totalCentavos"]
    exigir(v.comprar(total, cenario="RECUSAR")[1]["estado"] == "RECUSADO", "pagamento recusado encerra o pedido")
    v.colocar(produto["id"])
    inicio = time.monotonic()
    pedido = v.comprar(total, cenario="DEMORAR")[1]
    exigir(pedido["estado"] == "EM_ANALISE", f"pagamento lento vira análise ({time.monotonic() - inicio:.1f} s)")
    exigir(esperar(v, pedido["id"], lambda p: p["estado"] != "EM_ANALISE", 60)["estado"] == "CONFIRMADO", "e a rotina confirma sozinha")


def recusas(base, esgotados):
    v = Visitante(base)
    exigir(v.comprar(100)[1]["codigo"] == "CARRINHO_VAZIO", "carrinho vazio não vira pedido")
    exigir(v.chamar("POST", "/api/v1/pedidos", {"email": "a@b.co", "totalCentavos": 1})[0] == 400, "compra sem chave é recusada")
    exigir(v.chamar("PUT", "/api/v1/carrinho/itens/1", {"quantidade": 99})[0] == 400, "quantidade absurda é recusada")
    exigir(v.chamar("GET", "/api/v1/admin/conferencia")[0] in (401, 404), "administração fechada para visitante")
    exigir(v.chamar("POST", "/interno/eventos", [])[0] in (401, 404, 405), "rota interna fechada para visitante")
    if esgotados:
        total = v.colocar(esgotados[0]["id"])[1]["totalCentavos"]
        exigir(v.comprar(total)[1]["codigo"] == "ESGOTADO", "produto esgotado não é vendido")


def main():
    if len(sys.argv) != 2:
        raise SystemExit(__doc__)
    base = sys.argv[1].rstrip("/")
    disponiveis, esgotados = vitrine(base)
    exigir(bool(disponiveis), "há produto à venda")
    compra(base, disponiveis[0])
    pagamento(base, disponiveis[-1])
    recusas(base, esgotados)


if __name__ == "__main__":
    main()
