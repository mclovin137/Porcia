# Pórcia

Loja pequena feita para um momento: a Black Friday, com centenas de compras por segundo disputando os últimos 50 itens. O critério é um só: **nunca vender além do estoque**. É um projeto de estudo de Quarkus, Kubernetes e AWS; nada é cobrado nem entregue.

**Situação:** as etapas 0 a 7 estão implementadas e provadas num cluster k3d. Falta o que depende de contas e do notebook: veja [pendências](docs/pendencias.md).

## Rodar

Precisa de Docker, k3d, kubectl, Helm, Java 21, Maven e Python 3.

```bash
scripts/porcia subir
```

| Endereço | O que é |
|---|---|
| http://porcia.localhost:8080 | Loja |
| http://correio.localhost:8080 | E-mails de confirmação (Mailpit) |
| http://painel.localhost:8080 | Grafana, depois de `scripts/porcia painel` |

`scripts/porcia` sem argumentos lista os outros comandos. As provas estão em [verificação](docs/verificacao.md).

## Partes

| Pasta | O que é |
|---|---|
| `catalogo/` | Produtos, preço, busca e fotos. Só lê; binário nativo; escala sozinho |
| `pedidos/` | Carrinho, estoque, checkout, expiração, outbox, e-mail, fila de entrada e frete |
| `pagamento/`, `pagamento-falso/` | Serviço de pagamento de mentira e a regra dele, que a loja pública usa dentro de pedidos |
| `comum/` | Acesso ao banco, outbox e eventos |
| `loja/` | Página e Worker da Cloudflare |
| `infra/` | Charts Helm, k3d, Argo CD, políticas da AWS e a versão pública |
| `carga/`, `scripts/` | Testes de carga, provas no cluster e cadastro inicial |

Leia também: [regras](docs/rules.md), [arquitetura](docs/arquitetura/README.md), [decisões](docs/adr/README.md), [roadmap](docs/roadmap.md) e [publicação](docs/publicacao.md).
