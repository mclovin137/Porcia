# Decisões

Propostas durante a implementação de 24 e 25/12/2026. Valem até o dono aceitar ou mudar.

## 0001. Pedido único por sessão e chave, sem tabela de idempotência

A restrição `unique (sessao, chave)` fica no próprio pedido. Duas chamadas juntas: a segunda espera a primeira terminar e devolve o mesmo pedido, ou segue se a primeira desistiu. Uma tabela separada teria os mesmos efeitos com mais um lugar para divergir.

## 0002. Cancelar em vez de só consultar antes de expirar

A especificação pedia consultar o pagamento antes de expirar. Consultar deixa uma brecha: a cobrança atrasada pode chegar logo depois da consulta. O cancelamento grava uma marca que impede essa cobrança, e se ela já aconteceu a resposta conta. **Consequência:** com o pagamento fora do ar, a reserva passa dos 10 minutos até ele voltar.

## 0003. Total aceito vai no checkout

A especificação pedia cobrar o preço atual e avisar se mudou. O checkout recebe o total que a pessoa viu; se for outro, nada é reservado e a resposta traz o novo valor. O aviso vem antes da cobrança, não depois.

## 0004. E-mail pelo menos uma vez, com o mesmo Message-ID

Cair entre o envio e a gravação pode repetir uma mensagem. Nenhum sistema de e-mail fecha essa janela; as opções são perder ou repetir. Repetir com o mesmo `Message-ID` permite descartar. A posse de um minuto evita que duas réplicas enviem juntas.

## 0005. Esquema próprio para o pagamento

A especificação citava só `catalogo` e `pedidos`. O pagamento falso precisa lembrar o que decidiu, senão uma queda dele perderia cobranças. Ganhou o esquema `pagamento`, com papel próprio.

## 0006. Voltar versão é reverter um commit

A tag das imagens fica em `infra/helm/porcia/values.yaml` e o Argo CD segue o Git. Em troca, publicar exige um commit de versão.

## 0007. Repetição na entrada

O Traefik tenta outra réplica quando uma some sem responder. É seguro porque toda escrita da loja pode ser repetida; o cadastro de produto, que não pode, tem uma entrada separada, sem repetição.

## 0008. Fila de entrada com número e relógio

A vez avança pelo tempo decorrido, num `UPDATE` que roda no máximo uma vez por segundo. Não há rotina, líder nem serviço novo, e qualquer réplica responde. Tempo parado não acumula vagas.

## 0009. A cotação vista é a cobrada

O frete é guardado por 30 minutos para aquele carrinho e destino. O checkout não chama o Ariel; se ele cair, a compra continua e novas cotações usam a tabela da loja.

## 0010. Serviços em camadas, com uma pasta por entidade

A primeira versão pôs todas as classes de um serviço no mesmo pacote. Isso contraria a seção A do playbook de backend do Puck e nenhuma decisão explicava o desvio. A estrutura passa a ser a do playbook:

```
porcia.<serviço>.<entidade>.<função>
REST → Actor → { Service, Builder, Helper, DAO, integração }
```

Duas funções completam as do playbook, que não cobre estas entradas e saídas:

- `integracao`: fala com o que está fora do processo e não é o banco (S3, SQS, SMTP, pagamento, Ariel).
- `rotina`: entrada pelo relógio ou pela fila. Tem as mesmas restrições de `rest`.

Regras que o playbook deixa em aberto:

- Um actor pode chamar outro do mesmo serviço quando a parte também tem entrada própria. É o caso da cobrança, usada na compra e na conciliação.
- A transação pertence ao actor. O DAO participa da que estiver aberta.
- Interface recebe o prefixo `I` e só existe com duas implementações ou mais, como manda a seção 21 do mesmo playbook. DAO com uma implementação é classe concreta.
- Eventos em `comum` ficam em `evento.dto`, sem o sufixo `DTO`: o nome da classe é o tipo gravado na outbox, e trocá-lo mudaria o contrato entre os serviços.

| Regra | Função | Não importa |
|---|---|---|
| RA-004 | `rest` | dao, service, builder, dominio, integracao, rotina |
| RA-005 | `rotina` | dao, service, builder, dominio, rest |
| RA-006 | `actor` | rest, rotina |
| RA-007 | `service` | todas, menos dominio e helper |
| RA-008 | `builder` | todas, menos dominio, dto e helper |
| RA-009 | `dao` | todas, menos dominio e helper. Exceção: `OutboxDAO` grava o envelope `Evento` |
| RA-010 | `dominio` | todas |
| RA-011 | `helper` | todas |
| RA-012 | `integracao` | rest, rotina, actor, service, builder, dao. Exceção: `PagamentoEmbutido` chama os actors do pagamento falso, que na loja local ficam em outro processo |
| RA-013 | `dto` | todas, menos dominio (só enum) e helper |

A CI confere a tabela por `docs/arquitetura/restricoes.json`. `scripts/ci/architecture-review.sh` confere o que não é import entre pastas: SQL só em `dao`, e domínio sem framework, JDBC nem serialização.

**Custo:** mais arquivos e mais métodos públicos, porque o Java só esconde dentro do mesmo pacote.

## 0011. Recusa sem status HTTP

`ErroNegocio` leva um motivo. Só `Erros`, na borda, conhece o status. Assim serviço e domínio não falam HTTP.

## 0012. Alcance do Object Calisthenics

Vale para domínio, service, actor, builder e helper, sempre que deixar a regra mais clara. DTO, configuração e integração ficam fora das regras sobre número de campos e acessores. Não há limite fixo de linhas ou de dependências além do que o Checkstyle já cobra.

## 0013. Campo não declarado é recusado, menos em evento

As entradas da API recusam com 400 o campo que o DTO não declara, e todo 400 de validação traz o mesmo corpo das outras recusas, com o código `ENTRADA_INVALIDA`. Evento é a exceção: quem consome ignora campo novo, para que um serviço possa ser publicado antes do outro.

## 0014. O e-mail sai do pedido

O endereço serve só para o aviso. Trinta dias depois do estado final ele é apagado, e o pedido continua para a conta do estoque. Na loja pública o prazo é de um dia, porque ali nenhum e-mail é enviado. Pedido confirmado cujo aviso ainda não saiu mantém o endereço.

## 0015. Teto de unidades por visitante na loja pública

O pagamento é falso, então levar o estoque inteiro não custa nada. Na loja pública, cada visitante leva no máximo 20 unidades em 24 horas (`porcia.visitante.teto`); pedido recusado ou expirado devolve o saldo. Sem o teto configurado, `pedidos` não sobe na loja pública. No ambiente local ele fica desligado, porque a carga compra tudo de um endereço só.

Sessão nova é de graça, por isso o visitante é a rede: o IPv4 ou o /64 em IPv6. Como um contrato de IPv6 pode ter centenas de redes /64, o /48 em volta também tem teto, de 40 unidades.

O Worker manda a `pedidos` só um HMAC de cada rede, com uma chave que `pedidos` não conhece. As marcas são apagadas na primeira limpeza depois de 24 horas; com o serviço dormindo, isso espera ele acordar. Sem marcas válidas, todos dividem um teto só.

**Limites conhecidos:**

- Quem divide o mesmo endereço, como numa empresa ou em rede móvel, divide o teto. Em IPv6, um /48 pode reunir muitas casas do mesmo provedor, que dividem as 40 unidades. Alguém pode gastá-lo de propósito e impedir os vizinhos de comprar por um dia.
- Quem controla muitas redes soma um teto para cada uma: uns 54 endereços IPv4, por proxies, ou 27 redes /48 levam as 1.078 unidades. Só um teto geral ou a reposição do estoque resolveria isso.
- Trocar `SEGREDO_DO_VISITANTE` zera as contas.

## 0016. Contrato de back-end do Puck

**Status: proposta**, pedida pelo dono em 27/12/2026. O [contrato](../padrao-backend.md) passa a valer aqui. Ele muda um ponto da decisão 0010: todo DAO e toda integração externa têm interface com prefixo `I`, mesmo com uma implementação só, e quem usa depende dela. O resto da 0010 continua. `ProdutoAlterado` e `PedidoConfirmado` seguem sem o sufixo `DTO`, porque o nome da classe é o tipo gravado na outbox. O envelope não tem esse motivo e passou a se chamar `EventoDTO`; o JSON dele não mudou.

A sessão anônima saiu de `sessao/rest` para `comum/sessao`: são filtros usados por carrinho, frete, fila e pedido, não rotas. A regra RA-014 impede que ela importe qualquer camada de negócio.

**Custo:** um arquivo a mais por DAO.

## 0017. Rotas em `/api/v1`, sem manter as antigas

**Status: proposta.** Toda rota HTTP da loja, da administração e do pagamento fica em `/api/v1`. As antigas, em `/api`, saíram na mesma versão: os únicos consumidores são a página, o Worker e os scripts deste repositório, que mudam juntos. Mudança que só acrescenta mantém a versão; a que quebra cria `/api/v2`.

`/interno/eventos` fica fora de propósito. O Ingress manda todo `/api/v1/` a pedidos, e um caminho separado garante que a entrada de eventos nunca seja exposta por ele.

O cookie da sessão continua com o caminho `/api`, para não perder os carrinhos abertos.

**Custo:** na publicação desta versão, a página que já estava aberta recebe 404 até ser recarregada.

## 0018. Inbox no consumo de eventos

**Status: proposta.** A repetição de evento era tratada só pelo estado de cada efeito: a versão do produto e a tabela `aviso`. Funcionava, mas cada evento novo teria de inventar a própria proteção. Pedidos passa a gravar o id do evento na tabela `inbox`, na mesma transação do efeito. As proteções antigas ficam, porque cobrem outro caso: dois eventos diferentes sobre o mesmo produto ou pedido.

O registro dura 30 dias. A fila de descarte guarda mensagens por 14, então nada que ainda possa voltar é esquecido.

**Custo:** uma escrita a mais por evento.

## 0019. Consistência e escolha dos bancos

**Status: proposta.** Estoque, pedido, cobrança, outbox e inbox precisam mudar juntos ou não mudar, e preferem recusar a errar (CP). Por isso ficam no PostgreSQL, com transação e restrição no próprio banco. O carrinho é lido por uma chave só, vence sozinho e não decide nada: serve um banco de chave e valor, o DynamoDB, com leitura consistente para a pessoa ver o que acabou de mudar. Na loja pública ele vai para o PostgreSQL só para não depender de mais um serviço pago.

A tabela por fluxo está em [arquitetura](../arquitetura/README.md).

## 0020. Registro das mudanças de estado

**Status: proposta.** O pedido guardava só o estado atual, e não havia como saber quem mudou um preço ou um estoque. Cada serviço ganha a tabela `registro`: quem, ação, alvo, resultado, quando e correlação. A linha entra na transação da mudança, então não existe mudança sem registro nem o contrário. Um gatilho recusa alteração.

A correlação é o id do pedido numa compra, e é o mesmo no pagamento e no aviso. Na mudança de produto é o id do evento, que também está na outbox e na inbox. Foto e estoque não passam por outro serviço e recebem um id novo.

`quem` é o papel, não a pessoa: a loja não tem cadastro e a administração usa um token só. As linhas duram um ano.

**Limite:** quem tem a senha do banco pode apagar linhas. **Custo:** duas ou três escritas a mais por compra.
