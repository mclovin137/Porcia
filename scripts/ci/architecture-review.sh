#!/usr/bin/env bash
# architecture-review: cada serviço só conhece a si mesmo, a comum e, no caso do pagamento, à regra do pagamento falso.
set -euo pipefail
cd "$(dirname "$0")/../.."
falhas=0
for app in catalogo pedidos pagamento; do
  test -d "$app/src/main/java" || { echo "$app sem código: verificação sem alcance" >&2; exit 2; }
  for outra in catalogo pedidos pagamento; do
    [ "$app" != "$outra" ] || continue
    if grep -nE "<artifactId>$outra</artifactId>" "$app/pom.xml"; then echo "$app declara $outra no pom" >&2; falhas=1; fi
  done
done
if grep -rnE 'import (static )?porcia\.(pedidos|pagamento)\b' catalogo/src comum/src; then echo "catálogo e comum não conhecem pedidos nem pagamento" >&2; falhas=1; fi
if grep -rnE 'import (static )?porcia\.(catalogo|pagamento\.api)\b' pedidos/src; then echo "pedidos não conhece o catálogo nem o serviço de pagamento" >&2; falhas=1; fi
# A conta do estoque tem um dono só.
if grep -rnE '(update|insert into|delete from) estoque' pedidos/src/main --include='*.java' | grep -v '/EstoqueDAO.java:'; then echo "só EstoqueDAO.java escreve na tabela estoque" >&2; falhas=1; fi
java() { git ls-files -co --exclude-standard "*/src/main/java/porcia/**/$1/*.java"; }
[ "$(java dao | wc -l)" -ge 5 ] && [ "$(java dominio | wc -l)" -ge 5 ] || { echo "camadas não encontradas: verificação sem alcance" >&2; exit 2; }
if git grep --untracked -nE '\bbanco\.(listar|buscar|executar)\(' -- '*/src/main/*.java' | grep -v '/dao/'; then echo "SQL só em dao" >&2; falhas=1; fi
if java dominio | xargs grep -nE '^import (static )?(jakarta|io\.|java\.sql|com\.fasterxml|org\.)'; then echo "domínio não conhece framework, JDBC nem serialização" >&2; falhas=1; fi
if java service | xargs grep -nE '^import (static )?(jakarta\.ws|io\.|java\.sql|java\.net|com\.fasterxml)'; then echo "service não conhece HTTP nem banco" >&2; falhas=1; fi
[ "$falhas" = 0 ] && echo "fronteiras ok"
exit "$falhas"
