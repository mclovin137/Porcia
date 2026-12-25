# Publicar a loja

Tudo em planos grátis, sem prazo de teste. São três contas: Neon, Render e Cloudflare.

1. **Neon.** Crie um projeto na região Virginia. No editor SQL ou com `psql`, rode `infra/publica/papeis.sql` com duas senhas novas.
2. **Imagens.** Depois do primeiro push na `main`, o workflow `publicar` envia as imagens ao GHCR. Torne públicos os pacotes `porcia/catalogo` e `porcia/pedidos`.
3. **Render.** New > Blueprint, apontando para este repositório. Ele lê `render.yaml` e pede os valores que faltam:
   - `PORCIA_BANCO_URL`: `jdbc:postgresql://HOST/BANCO?sslmode=require`, com o endereço **direto** do Neon, sem `-pooler`.
   - `PORCIA_BANCO_SENHA`: a do papel de cada serviço.
   - `PORCIA_ADMIN_TOKEN` e `PORCIA_EVENTOS_TOKEN`: gere com `openssl rand -hex 24`. O segundo tem de ser igual nos dois serviços.
4. **Se os nomes mudarem.** O Render pode acrescentar letras ao endereço. Nesse caso, ajuste `PORCIA_EVENTOS_URL` no catálogo.
5. **Cloudflare.** Crie um token com permissão de Workers.
6. **GitHub.** Crie o ambiente `producao` com os secrets `RENDER_GATILHO_CATALOGO`, `RENDER_GATILHO_PEDIDOS` (os Deploy Hooks do Render), `CLOUDFLARE_API_TOKEN` e `CLOUDFLARE_ACCOUNT_ID`. Crie as variáveis de repositório `URL_CATALOGO`, `URL_PEDIDOS`, `URL_LOJA` e, por último, `DEPLOY_ATIVO=true`.
7. **Produtos.** `PORCIA_ADMIN_TOKEN=... python3 scripts/semear.py https://CATALOGO.onrender.com --pedidos https://PEDIDOS.onrender.com`

A partir daí, cada commit na `main` publica e roda o contrato na URL pública.

## Bom saber

- Os serviços dormem após 15 minutos sem uso. A página avisa e espera sozinha.
- O Render soma 750 horas por mês entre os serviços da conta. Dormindo, não gasta.
- `/interno/eventos` e a administração ficam acessíveis no endereço do Render, protegidos por token. O Worker não os repassa.
