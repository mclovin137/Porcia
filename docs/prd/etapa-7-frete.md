# PRD da etapa 7: frete pelo Ariel

**Entrega.** Com `porcia.frete.onde=ariel`, o carrinho pede o estado de entrega e cota no [Ariel](https://github.com/mclovin137/Ariel), com peso, volume e valor dos produtos. `tabela` usa a estimativa da própria loja, que também é a reserva quando o Ariel não responde.

| Regra | Como é provada |
|---|---|
| O valor visto é o cobrado, mesmo com o Ariel fora do ar | `ExtensoesTest.freteEntraNoTotalEOValorVistoValeMesmoComOArielForaDoAr` |
| Mudou carrinho ou destino, cota de novo | `mudarCarrinhoOuDestinoPedeOutraCotacao` |
| Sessão do Ariel vencida é refeita sozinha | mesmo teste, que começa sem sessão |

**Ligar:** criar no Ariel um usuário de cliente e tabelas publicadas saindo de GO; criar o segredo `porcia-ariel` com `usuario` e `senha`; e usar `--set pedidos.frete.onde=ariel --set pedidos.frete.ariel.url=... --set pedidos.frete.ariel.cidr=...`.

**Ordem de publicação:** o Ariel vai trocar `/api` por `/api/v1`, e a Pórcia já usa o caminho novo por padrão. Publique o Ariel primeiro. Se ele ainda estiver na versão antiga, use `--set pedidos.frete.ariel.caminho=/api` e volte ao padrão depois. No intervalo, ninguém deixa de comprar: o frete sai da tabela da loja, com o aviso "frete pela tabela da loja" no log.

**Limite:** o teste usa um Ariel falso, escrito a partir do código do verdadeiro (acesso, proteção contra falsificação e resposta). Falta uma compra com os dois sistemas no ar.
