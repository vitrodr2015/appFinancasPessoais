# Progresso das entregas

Mantido pelo coordenador. Estados: `não iniciada`, `em desenvolvimento`, `em validação`, `em ajuste`, `aprovada`, `bloqueada`.

| Entrega | Conteúdo | Estado | Rodadas de ajuste | Aprovada em |
| --- | --- | --- | --- | --- |
| 1 | Autenticação, categorias, formas de pagamento e configurações | não iniciada | 0 | |
| 2 | Lançamentos e resumo do mês | não iniciada | 0 | |
| 3 | Cartões e regra de fatura | não iniciada | 0 | |
| 4 | Fixos e parcelamentos | não iniciada | 0 | |
| 5 | Metas, reserva e conferência | não iniciada | 0 | |
| 6 | Painel, relatórios anuais e ajuda | não iniciada | 0 | |

## Itens marcados (proposta) nos requisitos

Item `não liberado` não é construído.

| Item | Situação | Motivo |
| --- | --- | --- |
| Entidade Configuracao | usar, aguardando confirmação do Vitor | CAD-05 e CAD-06 precisam dela |
| RN10, sobra negativa gera aporte zero | usar, aguardando confirmação do Vitor | O cálculo precisa de um resultado; fácil de trocar |
| RN15, mês sem receita mostra "—" | usar, aguardando confirmação do Vitor | Evita divisão por zero; fácil de trocar |
| RT06, formatos e arredondamento | usar, aguardando confirmação do Vitor | Toda tela precisa de um formato |
| Critérios de pronto das entregas | usar, aguardando confirmação do Vitor | Sem eles não há como aprovar |
| ACE-04, recuperar senha por e-mail | aprovado pelo Vitor em 28/12/2026 | Entrega 1. Servidor SMTP definido por variável de ambiente; nos testes, usar um servidor de e-mail local no Docker |
| RT08, privacidade e exclusão da conta | aprovado pelo Vitor em 28/12/2026 | Exclusão da conta na entrega 1, e cada entrega seguinte confere que seus dados novos também são apagados. Política de privacidade na entrega 6, junto de AJU-02 |

## Decisões tomadas sem o Vitor

Nenhuma.

## Depende do Vitor

- Confirmar os itens da tabela acima.
- Contratar um serviço de e-mail e informar os dados de SMTP antes de publicar o app.
- Revisar o texto da política de privacidade antes de abrir o cadastro.
- Consultar o autor da planilha ou um advogado antes de abrir o cadastro ao público.

## Registro

Uma entrada por validação: data, entrega, o que foi testado, falhas devolvidas, casos não testados.
