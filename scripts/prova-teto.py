#!/usr/bin/env python3
"""Tenta esvaziar a loja pública, com uma sessão nova por compra: python3 scripts/prova-teto.py http://127.0.0.1:8787

Primeiro de um endereço só; depois trocando de rede dentro do mesmo contrato de IPv6. A segunda parte só vale no Worker local, que aceita o
endereço informado aqui. Se o limite por minuto barrar antes do teto, espera um minuto e continua.
"""
import sys
import time

from contrato import Visitante, exigir

TETO = 20


def tentar(base, produto, endereco):
    """Devolve quantas unidades levou e, se foi recusado, o código."""
    while True:
        v = Visitante(base)
        if endereco:
            v.cliente.addheaders = [("CF-Connecting-IP", endereco)]
        status, corpo = v.comprar(v.colocar(produto, 10)[1]["totalCentavos"])
        if status == 201:
            return 10, None
        if status != 429:
            return 0, corpo["codigo"]
        time.sleep(61)


def esvaziar(base, produto, enderecos):
    levadas = 0
    for endereco in enderecos:
        unidades, recusa = tentar(base, produto, endereco)
        levadas += unidades
        if recusa:
            return levadas, recusa
    return levadas, None


base = sys.argv[1].rstrip("/")
v = Visitante(base)
faixas = v.chamar("GET", "/api/v1/disponibilidade?" + "&".join(f"produto={p['id']}" for p in v.chamar("GET", "/api/v1/produtos")[1]["itens"]))[1]
produto = next(int(k) for k, faixa in faixas.items() if faixa == "DISPONIVEL")

levadas, recusa = esvaziar(base, produto, [None] * 3)
exigir(recusa == "TETO_DE_UNIDADES" and 0 < levadas <= TETO, f"um endereço não esvazia a loja: levou {levadas} e parou em {recusa}")
levadas, recusa = esvaziar(base, produto, [f"2001:db8:1:{rede:x}::1" for rede in range(5)])
exigir(recusa == "TETO_DE_UNIDADES" and levadas == 2 * TETO, f"trocar de rede no mesmo contrato também tem fim: levou {levadas}")
