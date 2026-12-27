# Publicar a loja

Tudo em planos grátis, sem prazo de teste. São três contas: Neon, Render e Cloudflare.

1. **Neon.** Crie um projeto na região Virginia. No editor SQL ou com `psql`, rode `infra/publica/papeis.sql` com duas senhas novas.
2. **Imagens.** Depois do primeiro push na `main`, o workflow `publicar` envia as imagens ao GHCR. Torne públicos os pacotes `porcia/catalogo` e `porcia/pedidos`.
3. **Render.** New > Blueprint, apontando para este repositório. Ele lê `render.yaml` e pede os valores que faltam:
   - `PORCIA_BANCO_URL`: `jdbc:postgresql://HOST/BANCO?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory`, com o endereço **direto** do Neon, sem `-pooler`. Com `require`, o driver aceitaria qualquer certificado.
   - `PORCIA_BANCO_SENHA`: a do papel de cada serviço.
   - `PORCIA_ADMIN_TOKEN` e `PORCIA_EVENTOS_TOKEN`: gere com `openssl rand -hex 24`. O segundo tem de ser igual nos dois serviços.
   - `PORCIA_EVENTOS_URL`, no catálogo: o endereço que o Render deu a pedidos, seguido de `/interno/eventos`. Confira antes de salvar: o token vai para lá.
   - `PORCIA_BORDA_SEGREDO`, em pedidos: mais um `openssl rand -hex 24`. Sem ele, dá para comprar sem passar pelo limite do Worker.
4. **Cloudflare.** Crie um token com permissão de Workers. Depois do primeiro deploy, rode em `loja/` `npm ci --ignore-scripts` e depois `npx wrangler secret put SEGREDO_DA_BORDA` com o mesmo valor de `PORCIA_BORDA_SEGREDO`. Rode também `npx wrangler secret put SEGREDO_DO_VISITANTE` com um valor novo, que não vai para nenhum outro lugar: sem ele, a loja não vende.
5. **CI completa.** Crie o secret `NVD_API_KEY`: o `publicar` só constrói depois da CI completa verde.
6. **GitHub.** Crie o ambiente `producao`, restrito à branch `main`, com os secrets `RENDER_GATILHO_CATALOGO`, `RENDER_GATILHO_PEDIDOS` (os Deploy Hooks do Render), `CLOUDFLARE_API_TOKEN` e `CLOUDFLARE_ACCOUNT_ID`. Crie as variáveis de repositório `URL_CATALOGO`, `URL_PEDIDOS`, `URL_LOJA` e, por último, `DEPLOY_ATIVO=true`.
7. **Produtos.** `PORCIA_ADMIN_TOKEN=... PORCIA_BORDA_SEGREDO=... python3 scripts/semear.py https://CATALOGO.onrender.com --pedidos https://PEDIDOS.onrender.com`

A partir daí, cada commit na `main` publica e roda o contrato na URL pública.

## Bom saber

- Os serviços dormem após 15 minutos sem uso. A página avisa e espera sozinha.
- O Render soma 750 horas por mês entre os serviços da conta. Dormindo, não gasta.
- `/interno/eventos` e a administração ficam acessíveis no endereço do Render, protegidos por token. O Worker não os repassa.

## Ao publicar a versão que leva as rotas para `/api/v1`

- A página, o Worker e os dois serviços mudam juntos. Entre o primeiro e o último, a loja pública responde 404 ou 503 por alguns minutos.
- O `healthCheckPath` do `render.yaml` também muda. Sincronize o Blueprint junto com a imagem nova: a antiga não responde em `/api/v1`.
- No cluster, aplique com `helm upgrade`. O Ingress muda na hora e as réplicas antigas ainda respondem no caminho velho, então esta versão não passa pela prova "publicação sem erro HTTP".
- `PORCIA_EVENTOS_URL` não muda.
