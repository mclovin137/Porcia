#!/usr/bin/env bash
# Monta em loja/dist o que vai ao ar: página, padrão visual e fotos com o nome que a API espera (resumo do conteúdo).
set -euo pipefail
cd "$(dirname "$0")"
rm -rf dist
mkdir -p dist/design dist/fotos
cp -r publico/. dist/
cp ../design/{tokens,base,animacoes,componentes}.css ../design/componentes.js dist/design/
for foto in fotos/*.webp; do
  resumo=$(sha256sum "$foto" | cut -c1-24)
  cp "$foto" "dist/fotos/$resumo.webp"
done
echo "loja/dist pronta: $(find dist -type f | wc -l) arquivos"
