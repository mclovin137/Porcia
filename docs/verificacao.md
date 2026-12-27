# Comandos de verificação

Comandos e alcance; resultados ficam nos PRs. Os testes precisam de Docker.

| Comando, na raiz | O que comprova | Limite |
|---|---|---|
| `mvn verify` | Regras, concorrência, quedas passo a passo, políticas da AWS e cobertura | Não passa por Kubernetes |
| `node --test loja/worker/worker.test.mjs` | O que o Worker deixa passar | Não usa a Cloudflare |
| `scripts/ci/architecture-review.sh` | Fronteiras entre serviços, dono do estoque, SQL só em `dao` e domínio sem framework | — |
| `python3 -I scripts/ci/verificar-arquitetura.py --raiz .` | Quem pode importar quem entre as camadas; com `--semear`, que cada regra pega uma violação | Não vê nome qualificado sem import |
| `python3 -I scripts/ci/verificar-padroes.py` | O que é mecânico em `docs/padrao-backend.md`; exceções em `docs/arquitetura/padroes.json` | Lê o código por expressão regular |
| `mvn verify -Dporcia.openapi.gravar=true` | Regrava `docs/api/*.json` depois de mudar uma rota ou um DTO. Sem a opção, `ContratoTest` falha na divergência | — |
| `python3 design/verificar-visual.py --raiz loja` | Cor, fonte e contraste da página | — |
| `scripts/porcia subir` | O ambiente inteiro num comando | — |
| `python3 scripts/verificar-contrato.py tests/contrato/casos.json` | Forma das respostas e das recusas, com a loja local no ar | Uma chamada por caso, sem sessão |
| `python3 scripts/contrato.py <endereço>` | A compra inteira, local ou pública | Compra de verdade: gasta estoque |
| `scripts/publica-local.sh` | A versão pública e o Worker, sem conta, e que um endereço não esvazia a loja | Não mede o tempo para acordar |
| `scripts/provas.sh publicacao` | Troca de versão sob carga sem erro HTTP | Resultado depende de folga de CPU |
| `scripts/provas.sh queda` | Mata pedidos e pagamento e confere estoque, cobrança e e-mail | Momentos sorteados; os passos exatos estão em `CaixaTest` |
| `scripts/provas.sh escala` | O catálogo cresce sem erro | — |
| `scripts/provas.sh rede` | Só passa o tráfego previsto | Rodar sem carga |
| `scripts/carga.sh` | Black Friday e relatório | A meta cheia exige o notebook |

Na CI, `ci-rapida` roda nos PRs para `dev`; `kubernetes` sobe o cluster e roda as provas; `ci` completa roda na promoção para `main`; `publicar` constrói as imagens e atualiza a loja pública.
