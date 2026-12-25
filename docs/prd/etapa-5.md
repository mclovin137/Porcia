# PRD da etapa 5: Kubernetes em produção

**Pronto quando:** Publicar durante a carga sem erro HTTP.

| # | Task | Situação |
|---|---|---|
| 1 | HPA do catálogo | feita |
| 2 | Encerramento gracioso | feita |
| 3 | Políticas de rede e segurança dos pods | feita |
| 4 | Argo CD | feita |

**Prova:** scripts/provas.sh publicacao, escala e rede.

**Limite:** Em 5 rodadas aqui, 3 ficaram sem nenhum erro. Uma teve 28 falhas em 16 mil, logo após outra publicação ainda terminando; a outra, 149, num corte de um instante com uma mensagem da rede do ambiente de desenvolvimento. No GitHub Actions, as duas execuções passaram sem nenhum erro.
