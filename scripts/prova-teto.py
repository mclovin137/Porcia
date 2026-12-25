#!/usr/bin/env python3
"""Tenta esvaziar a loja pública de um endereço só, com uma sessão nova por compra: python3 scripts/prova-teto.py http://127.0.0.1:8787

Rode depois de scripts/contrato.py. Uma chamada além do limite por minuto do Worker também conta como barrada, então a prova compara unidades.
"""
import sys

from contrato import Visitante, exigir

TETO = 20
v = Visitante(sys.argv[1].rstrip("/"))
faixas = v.chamar("GET", "/api/disponibilidade?" + "&".join(f"produto={p['id']}" for p in v.chamar("GET", "/api/produtos")[1]["itens"]))[1]
produto = next(int(k) for k, faixa in faixas.items() if faixa == "DISPONIVEL")
levadas, recusa = 0, None
while recusa is None and levadas <= TETO:
    v = Visitante(v.base)
    status, corpo = v.comprar(v.colocar(produto, 10)[1]["totalCentavos"])
    if status == 201:
        levadas += 10
    else:
        recusa = corpo["codigo"]
exigir(recusa == "TETO_DE_UNIDADES" and 0 < levadas <= TETO, f"um endereço não esvazia a loja: levou {levadas} e parou em {recusa}")
