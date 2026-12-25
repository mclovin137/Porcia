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
