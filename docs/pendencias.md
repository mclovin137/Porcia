# O que falta e de quem depende

Atualizado em 25/12/2026.

## Depende do dono

| Item | O que fazer | Libera |
|---|---|---|
| Branch padrão e regras | Settings > General: trocar `main` por `dev`. Em Rules, exigir `gate-rapida` na `dev` e `gate` na `main` | Fluxo do Puck |
| Revisão humana | Estoque, pagamento, políticas e workflows | Promoção para `main` |
| [Decisões](adr/README.md) 0001 a 0014 | Aceitar ou mudar. As 0002 e 0003 mudam a especificação | — |
| Secret `NVD_API_KEY` | Chave gratuita em nvd.nist.gov/developers | `security-review` da CI completa |
| Argo CD pelo `main` | Depois da primeira versão, rodar `scripts/porcia argo`. Exige os pacotes do GHCR públicos | Entrega contínua no cluster |
| Chave raiz do emulador | O Floci aceita `test`/`test`, que ignora as políticas de `infra/aws/politicas`. Só existe no ambiente local e dentro do cluster. Não achei como trocá-la: aceitar o risco com prazo ou pedir outra saída | Achado B5 da revisão de segurança |
| Esvaziar a loja pública | O limite é por chamada, não por unidade. Dentro dele, uma pessoa ainda reserva muitas unidades, porque o pagamento é simulado. Escolher antes de ligar: teto de unidades por visitante, reposição automática do estoque, ou aceitar o risco com prazo | Achado M2 da revisão de segurança |
| Contas do Neon, Render e Cloudflare | [publicacao.md](publicacao.md) | URL pública, que fecha a etapa 0 |
| Carga cheia | No notebook: `scripts/porcia subir --nativo` e `scripts/carga.sh` | Fecha a etapa 6 |
| Ariel no ar | [PRD do frete](prd/etapa-7-frete.md) | Fecha a etapa 7 |

## Medido na implementação

Máquina de 2 núcleos e 8 GB, com loja, banco, emulador e gerador de carga juntos, em 25/12/2026:

| Prova | Resultado |
|---|---|
| Black Friday, 300 visitantes e 15 compras/s | 50 de 50 vendidas; p95 de 8 ms na vitrine e 28 ms no checkout |
| Black Friday, 1.200 visitantes e 100 compras/s | 50 de 50 vendidas; sem erro, mas p95 de 3,3 s e 6,7 s por falta de CPU |
| Queda forçada, 5 vezes | Estoque, cobrança e e-mail conferem; nenhum e-mail repetido |
| Publicação sob carga | 3 de 5 rodadas sem nenhum erro em 16 mil chamadas cada; as outras duas com 0,2% e 0,9% ([detalhes](prd/etapa-5.md)) |
| Escala | 505 respostas/s sem erro; o catálogo foi de 2 a 3 réplicas |
| Catálogo nativo | Sobe em 1,8 s com 12 MB; na JVM, 11 s e 150 MB |

No GitHub Actions, com 300 visitantes e 30 compras/s, as duas execuções passaram em tudo: publicação com 16,7 mil chamadas sem nenhum erro, queda sem perda, rede fechada, 50 de 50 vendidas e p95 de até 6 ms na vitrine e 30 ms no checkout.

O Argo CD sincronizou a loja a partir do GitHub e desfez uma mudança manual em menos de 25 segundos.

O teto de 10 réplicas não foi exercitado: com 2 núcleos, não há CPU que o provoque.
