# autoflow-execucao
Microsserviço dono da fila, diagnóstico, reparos, catálogo, peças, insumos e movimentações de estoque.

## Ownership

- Recebe `CriarItemFila`, início/finalização de etapa e liberações pela fila de comandos.
- Protege reservas e movimentações com chave de idempotência e publicação por evento.
- Não altera o status oficial da OS; publica `ReparoIniciado` e `ReparoConcluido`.
- Pagamentos, a obrigação única por OS, tentativas e reconciliação pertencem ao Billing. Nesta entrega, Billing usa o simulador Mercado Pago sem chamadas externas ou credenciais reais; Execution não integra provedor de pagamento.

## Local

Use PostgreSQL separado em `autoflow_execucao` e a porta 8084 no Docker Compose. 
