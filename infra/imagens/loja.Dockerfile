# Página da loja no ambiente local. Na internet, quem serve os mesmos arquivos é a Cloudflare.
FROM nginxinc/nginx-unprivileged:1.29-alpine@sha256:0c79d56aee561a1d81c63f00eee5fb5fe29279560cdc55e91425133104c7fbe6
COPY infra/imagens/loja.conf /etc/nginx/conf.d/default.conf
COPY --chmod=755 loja/dist /usr/share/nginx/html
