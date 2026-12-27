# Bibliotecas e ferramentas da Pórcia

Manifest e Dockerfile são a fonte de versão.

## Runtime

| Componente | Versão/fonte | Finalidade |
|---|---|---|
| Quarkus | 3.40.2.1 LTS, `pom.xml` | REST, banco, agendamento, cache, saúde e métricas |
| AWS SDK 2 | pela plataforma do Quarkus | S3, SQS e DynamoDB. Clientes montados em `Montagem.java`, sem a configuração da extensão |
| SmallRye Fault Tolerance | pela plataforma | Prazo, nova tentativa e disjuntor do pagamento |
| Hibernate Validator, Mailer, Micrometer | pela plataforma | Validação da entrada, e-mail de confirmação e métricas |
| SmallRye OpenAPI, Swagger UI | pela plataforma | Contrato em `docs/api`, conferido por teste. Desligados em produção |
| Quarkus Logging JSON | pela plataforma | Log estruturado em produção |
| Flyway, PostgreSQL JDBC | pela plataforma | Migrações e SQL direto, sem ORM |
| Imagens base | `infra/imagens/*.Dockerfile`, por digest | Temurin 21, Quarkus micro e nginx sem root |

A página e o Worker não têm dependência: JavaScript puro e o padrão visual do Puck em `design/`.

## Ambiente local

| Ferramenta | Versão/fonte | Finalidade |
|---|---|---|
| Wrangler | 4.51.0, `loja/package-lock.json` | Rodar e publicar o Worker |
| k3s por k3d | `infra/k3d/cluster.yaml` | Kubernetes |
| Floci | 2.7.0-compat, por digest em `infra/helm/apoio/values.yaml` | Emulador da AWS, com assinatura e políticas conferidas |
| PostgreSQL 16, Mailpit | `infra/helm/apoio/values.yaml` | Banco e caixa de e-mail de teste |
| Prometheus, Grafana | `infra/helm/painel/values.yaml` | Painel da Black Friday |
| Argo CD 3.2.1, Argo Rollouts 1.8.3 | `scripts/porcia` | GitOps e publicação gradual |
| k6 1.4.0 | `.github/workflows/kubernetes.yml` | Carga |

## Desenvolvimento e CI

| Ferramenta | Versão/fonte | Finalidade |
|---|---|---|
| JUnit, REST Assured, Testcontainers | pela plataforma | Testes com PostgreSQL e Floci de verdade |
| JaCoCo | 0.8.14, `pom.xml` | Cobertura mínima de 70% das linhas por serviço |
| Checkstyle | 3.6.0, `scripts/ci/code-review.sh` | Estilo e complexidade |
| OWASP Dependency-Check | 12.1.0, `scripts/ci/security-review.sh` | Vulnerabilidades, com `NVD_API_KEY` |
| Gitleaks | 8.30.1, workflows | Segredos |
| `lizard` | por hash em `scripts/ci/requisitos-metricas.txt` | Métricas informativas |
