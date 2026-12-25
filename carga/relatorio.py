#!/usr/bin/env python3
"""Junta o resumo do k6, as amostras por segundo e as réplicas num relatorio.json, que a página relatorio.html desenha."""
import collections
import csv
import datetime
import json
import os
import pathlib
import platform
import re
import subprocess

RAIZ = pathlib.Path(__file__).resolve().parent.parent
PASTA = RAIZ / "relatorio"
JANELA = 5


def p95(valores):
    ordenados = sorted(valores)
    return round(ordenados[min(len(ordenados) - 1, int(len(ordenados) * 0.95))], 1)


def series():
    janelas = collections.defaultdict(lambda: collections.defaultdict(list))
    with open(PASTA / "amostras.csv", newline="") as arquivo:
        for linha in csv.DictReader(arquivo):
            if linha["metric_name"] == "http_req_duration" and linha["name"] in ("vitrine", "checkout", "disponibilidade", "carrinho"):
                janelas[int(linha["timestamp"]) // JANELA * JANELA][linha["name"]].append(float(linha["metric_value"]))
    replicas = {}
    for linha in (PASTA / "replicas.csv").read_text().split():
        instante, quantas = linha.split(",")
        replicas[int(instante) // JANELA * JANELA] = int(quantas)
    inicio, pontos, atual = min(janelas), [], None
    for t in sorted(janelas):
        atual = replicas.get(t, atual)
        g = janelas[t]
        pontos.append({"t": t - inicio, "porSegundo": round(sum(map(len, g.values())) / JANELA), "replicas": atual,
                       "vitrine": p95(g["vitrine"]) if g["vitrine"] else None, "checkout": p95(g["checkout"]) if g["checkout"] else None})
    return pontos


def main():
    metricas = json.loads((PASTA / "resumo.json").read_text())["metrics"]
    valor = lambda nome, campo: metricas.get(nome, {}).get("values", {}).get(campo)
    conta = re.search(r'CONTA (\{.*?\})', (PASTA / "saida.txt").read_text().replace('\\"', '"'))
    commit = subprocess.run(["git", "rev-parse", "--short", "HEAD"], cwd=RAIZ, capture_output=True, text=True, check=False).stdout.strip()
    relatorio = {
        "quando": datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds"), "commit": commit,
        "maquina": os.environ.get("ORIGEM") or f"{platform.system()}, {os.cpu_count()} núcleos",
        "pedido": {"usuarios": int(os.environ.get("USUARIOS", 2000)), "comprasPorSegundo": int(os.environ.get("COMPRAS", 200)), "duracao": os.environ.get("DURACAO", "120s")},
        "vitrineP95": round(valor("http_req_duration{grupo:vitrine}", "p(95)"), 1), "checkoutP95": round(valor("http_req_duration{grupo:checkout}", "p(95)"), 1),
        "vendidos": int(valor("vendidos", "count") or 0), "esgotados": int(valor("esgotados", "count") or 0),
        "inesperadas": int(valor("respostas_inesperadas", "count") or 0), "naoEnviadas": int(valor("dropped_iterations", "count") or 0),
        "requisicoes": int(valor("http_reqs", "count")), "conta": json.loads(conta.group(1)) if conta else None, "serie": series(),
    }
    texto = json.dumps(relatorio, ensure_ascii=False)
    (PASTA / "relatorio.json").write_text(texto)
    (RAIZ / "loja" / "publico" / "relatorio.json").write_text(texto + "\n")
    print(json.dumps({k: v for k, v in relatorio.items() if k != "serie"}, ensure_ascii=False, indent=1))


if __name__ == "__main__":
    main()
