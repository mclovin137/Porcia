#!/usr/bin/env python3
"""Confere no Mailpit se todo pedido confirmado recebeu e-mail e quantas mensagens se repetiram. Uso: conferir-correio.py <pedidos confirmados>"""
import collections
import json
import sys
import urllib.request

PAGINA = 1000


def main():
    esperados, vistos, inicio = int(sys.argv[1]), collections.Counter(), 0
    while True:
        # O endereço vai no cabeçalho Host porque nem todo sistema resolve *.localhost.
        pedido = urllib.request.Request(f"http://127.0.0.1:8080/api/v1/messages?limit={PAGINA}&start={inicio}", headers={"Host": "correio.localhost:8080"})
        mensagens = json.load(urllib.request.urlopen(pedido, timeout=30))["messages"]
        vistos.update(m["MessageID"] for m in mensagens)
        inicio += PAGINA
        if len(mensagens) < PAGINA:
            break
    repetidas = sum(vistos.values()) - len(vistos)
    print(f"e-mails: {len(vistos)} pedidos avisados de {esperados} confirmados; {repetidas} mensagens repetidas com o mesmo Message-ID")
    sys.exit(0 if len(vistos) == esperados else 1)


if __name__ == "__main__":
    main()
