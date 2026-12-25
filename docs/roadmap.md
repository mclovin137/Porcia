# Roadmap

Cada etapa é uma versão da especificação "Pórcia: arquitetura e roadmap". `implementada` quer dizer pronta num PR, com a prova indicada; vira `concluída` no merge em `dev`. O que depende do dono está em [pendencias.md](pendencias.md).

| Versão | Etapa | Critério de pronto | Status |
|---|---|---|---|
| v0.1.0 | [0. Fundação e deploy](prd/etapa-0.md) | Um comando sobe o ambiente local; um commit chega à URL pública | **parcial: falta a URL pública** |
| v0.2.0 | [1. Vitrine](prd/etapa-1.md) | "acucar" encontra "açúcar"; foto abre com a página em cache | implementada |
| v0.3.0 | [2. Carrinho](prd/etapa-2.md) | Duas sessões nunca veem o mesmo carrinho; vencido não aparece | implementada |
| v0.4.0 | [3. Checkout](prd/etapa-3.md) | 500 compras de 50 itens: 50 vendidas, sem deadlock nem erro 500 | implementada |
| v0.5.0 | [4. Pagamento e confirmação](prd/etapa-4.md) (MVP) | Derrubar pedidos não perde estoque, cobrança nem e-mail | implementada |
| v0.6.0 | [5. Kubernetes](prd/etapa-5.md) | Publicar durante a carga sem erro HTTP | implementada |
| v0.7.0 | [6. Black Friday](prd/etapa-6.md) | Metas de p95 e conta do estoque exata, com gráfico | **parcial: falta a carga cheia no notebook** |
| v0.8.0 | 7. Extensões: [fila](prd/etapa-7-fila.md), [gradual](prd/etapa-7-gradual.md), [frete](prd/etapa-7-frete.md) | Cada uma com o próprio PRD | implementada; falta o Ariel verdadeiro |
