# Regras do projeto Pórcia

Contrato do projeto, apontado por `AGENTS.md`/`CLAUDE.md`. A política global está em `~/.agents/rules.md` (Puck v1.11.0). As regras abaixo só acrescentam ou restringem.

## Ordem de prioridades

Segurança > desempenho > qualidade de código > tempo de desenvolvimento. Em conflito, a prioridade maior vence e a escolha fica registrada na PR.

## A conta do estoque

`inicial = disponível + reservado + vendido`, em qualquer instante. Todo teste que compra termina consultando a visão `conferencia`.

1. Só `EstoqueDAO.java` escreve na tabela `estoque`, e sempre com um `UPDATE` condicional.
2. Produtos são percorridos na ordem do id. Sem isso, dois pedidos travam um ao outro.
3. Toda mudança de estado do pedido exige o estado anterior.
4. Nenhuma chamada externa acontece com transação aberta. A exceção é o envio da outbox, que só segura as próprias linhas.
5. Falta de resposta do pagamento nunca é recusa. Reserva vencida só é devolvida depois que o pagamento garante que não vai cobrar.
6. Nunca se cobra um total que a pessoa não viu.

Mudança que toque uma dessas regras traz o teste que a prova.

## Regras específicas

- **Superfícies críticas:** as pastas `estoque`, `pedido`, `pagamento`, `cobranca`, `aviso`, `sessao` e `evento`, os filtros de acesso, migrações, políticas da AWS e de rede, e CI. Exigem a rodada curta do Neo **antes do merge na `dev`**, feita por quem não escreveu a mudança.
- **Estrutura:** `porcia.<serviço>.<entidade>.<função>`, no fluxo REST → Actor → service, builder, DAO e integração ([decisão 0010](adr/README.md)). Quem quiser outra organização abre a decisão antes do código. Antes de escrever backend, ler a seção A do playbook do Puck.
- **Contrato de back-end:** [padrao-backend.md](padrao-backend.md), regras BE-01 a BE-16. Vale sobre o playbook; desvio só com decisão aceita pelo dono antes do código ([decisão 0016](adr/README.md)).
- **Fronteiras:** catálogo é dono do produto e do preço; pedidos é dono do estoque. Um serviço não lê o esquema do outro. As regras de import RA-001 (catálogo), RA-002 (pedidos), RA-003 (comum) e RA-004 a RA-014 (camadas) estão em `docs/arquitetura/restricoes.json`, e `scripts/ci/architecture-review.sh` confere o resto.
- **Dados pessoais:** o e-mail fica só em `pedido`, e é apagado depois do prazo ([decisão 0014](adr/README.md)). Não entra em evento, log nem métrica. O banco guarda só o resumo do cookie da sessão. O endereço de rede não chega a `pedidos`: vem um HMAC, apagado na primeira limpeza depois de 24 horas (decisão 0015).
- **Registro:** mudança de produto, foto, estoque ou estado de pedido grava uma linha em `registro`, na mesma transação. A tabela só aceita inclusão, dura um ano e não recebe dado pessoal ([decisão 0020](adr/README.md)).
- **Local e público:** diferença de ambiente é escolha de implementação por configuração, em `Montagem.java`. O mesmo `scripts/contrato.py` roda nos dois.
- **Branch e merge:** PR para `dev`; `main` só recebe versões. Merge, release e deploy dependem de autorização do dono.
- **Idioma:** pt-BR em código de domínio, documentação e commits.
- **Segredos** nunca entram no repositório. No cluster local, são sorteados na criação.
