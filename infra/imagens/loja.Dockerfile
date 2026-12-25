# Página da loja no ambiente local. Na internet, quem serve os mesmos arquivos é a Cloudflare.
FROM nginxinc/nginx-unprivileged:1.29-alpine
COPY infra/imagens/loja.conf /etc/nginx/conf.d/default.conf
COPY --chmod=a=rX loja/dist /usr/share/nginx/html
