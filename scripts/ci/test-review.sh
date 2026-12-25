#!/usr/bin/env bash
# test-review (Java/Maven): testes com cobertura mínima aplicada pelo JaCoCo no pom (check com regra de cobertura).
set -euo pipefail
command -v mvn >/dev/null || { echo "mvn ausente" >&2; exit 1; }
grep -q 'jacoco-maven-plugin' pom.xml || { echo "pom.xml sem jacoco-maven-plugin (regra de cobertura mínima)" >&2; exit 1; }
mvn -B -ntp -C verify

# Loja pública: regras do Worker que separa o que passa para a API.
if [ -d loja/worker ]; then
  command -v node >/dev/null || { echo "node ausente" >&2; exit 1; }
  node --test loja/worker/worker.test.mjs
fi
# Charts que não renderizam nunca chegam ao cluster.
if [ -d infra/helm ]; then
  command -v helm >/dev/null || { echo "helm ausente" >&2; exit 1; }
  helm lint infra/helm/*
  helm lint infra/helm/porcia --set catalogo.gradual.ativo=true --set pedidos.fila.ativa=true
fi
