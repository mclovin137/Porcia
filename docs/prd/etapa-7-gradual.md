# PRD da etapa 7: publicação gradual

**Problema.** Uma versão com erro chega a todo mundo de uma vez.

**Entrega.** `scripts/porcia gradual` instala o Argo Rollouts e o catálogo passa a ser publicado em 20%, 50% e o resto, com 30 segundos em cada passo. Se o Prometheus mostrar resposta 5xx duas vezes seguidas, a versão é abandonada e a anterior continua.

**Prova, em 25/12/2026.** Versão boa concluída em 70 s, com 9.288 chamadas sem erro. Versão com a medida de erro forçada: abandonada em 20 s, com as réplicas anteriores intactas. A medida foi forçada trocando a consulta; nenhuma versão com defeito real foi publicada.

**Limites:** precisa de `scripts/porcia painel` antes. Ligar ou desligar troca o tipo do recurso e recria os pods, então faça fora do pico. Sem malha de serviço, o peso é por número de réplicas: com 2, o primeiro passo é uma réplica nova.
