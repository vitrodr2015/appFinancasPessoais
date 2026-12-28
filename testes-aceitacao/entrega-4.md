# Casos de aceitação da entrega 4

Escritos antes do código. Requisitos: FIX-01 a FIX-03, PAR-01 a PAR-03, LAN-06, VIS-09, com RN02 a RN06 e RN16.
Pronto quando: trocar um fixo ou uma parcela por lançamento não duplica o valor, e o saldo a pagar segue RN16.

Leituras adotadas: início e fim do fixo são meses (AAAA-MM); fixo aceita categoria de Receita ou Despesa; parcelamento, só Despesa;
"já pagas" é a quantidade, e valem as primeiras; vencida = vencimento antes de hoje; restantes = não pagas;
próxima parcela = a primeira não paga; parcela = "<nome> <n>/<total>".

## Fixos (FIX-01 a FIX-03, RN02 a RN04)
| Nº | Ação | Esperado |
| --- | --- | --- |
| A01 | Criar, editar, listar e excluir fixo de despesa e de receita, com e sem fim | Funciona |
| A02 | RN03: fixo no dia 31 a partir de 01/2027 | 28/02/2027 e 30/04/2027; 29/02/2028 |
| A03 | Meses antes do início e depois do fim | Não gera; situação "fora do período" |
| A04 | RN04: fixo "Água" 150 e lançamento "agua" 172 no mês | O mês conta 172; situação "trocado"; o mês seguinte conta 150 |
| A05 | Nome com maiúsculas, acentos e espaços extras ("  ÁGUA  ") | Troca do mesmo jeito; "Água mineral" não troca |
| A06 | Fixo em cartão (fecha 5, vence 12) no dia 10 | Conta no mês seguinte; situação "vai para a fatura seguinte"; entra na fatura do mês em que conta |
| A07 | Fixo em cartão: lançamento de mesmo nome que conta no mês da fatura, mesmo com data do mês anterior | Troca (vale o mês em que conta) |
| A08 | Excluir o lançamento que trocou | O fixo volta a contar |
| A09 | Inválidos: valor 0, 10,005; dia 0, 32; fim antes do início; mês 2027-13; categoria de Guardar; sem nome | 400 por campo |

## Parcelamentos (PAR-01 a PAR-03, RN05, RN06, RN16)
| Nº | Ação | Esperado |
| --- | --- | --- |
| B01 | 12 parcelas de 200 com 7 pagas | Saldo a pagar 1.000,00; restantes 5 |
| B02 | RN05: "Celular 7/12" de 200, lançado "celular  7/12" por 210 | O mês conta 210; "Celular 6/12" não troca a 7 |
| B03 | RN06: parcela vencida em mês passado, não paga | Atrasada, conta no mês do vencimento e não no mês atual por causa do atraso; paga não é atrasada; a que vence hoje não é atrasada |
| B04 | Fora do cartão com data 31/01/2027, 3 parcelas | 31/01, 28/02, 31/03; quitação 31/03 |
| B05 | No cartão (fecha 5, vence 12), compra em 05/03/2027 | 1ª em 12/04/2027; demais mês a mês no dia 12 |
| B06 | No cartão com vencimento 31 | Último dia nos meses curtos |
| B07 | Tudo pago; 1 parcela; 60 parcelas | Saldo 0 e sem próxima; aceitos |
| B08 | Inválidos: 0 e 61 parcelas, pagas negativas ou maiores que o total, valor 0 ou 3 casas, data inválida, categoria que não é Despesa | 400 por campo |
| B09 | Atualizar as já pagas | Saldo, próxima e atrasadas acompanham |
| B10 | Parcela vencida calculada: vencidas, restantes, saldo, quitação, próxima e vencimento, à mão | Batem |

## Mês, painel e dívida (LAN-06, VIS-09)
| Nº | Ação | Esperado |
| --- | --- | --- |
| C01 | Mês com lançamento, fixo e parcela | Receitas, despesas, saldo, totais por categoria e forma e faturas somam os três, uma vez só |
| C02 | Lista dos fixos e parcelas incluídos no mês | Só os que contam (sem os trocados nem os de fora do período) |
| C03 | VIS-09 | Saldo total, parcelas restantes, data de quitação e parcelas dos 12 meses a partir do atual, iguais à soma à mão |
| C04 | Sem parcelamentos | Estado vazio |

## Isolamento, exclusões, telas e regressão
| Nº | Ação | Esperado |
| --- | --- | --- |
| D01 | Bruno lista, consulta, edita e exclui fixo e parcelamento da Ana; usa categoria ou forma dela | Vazio; 404 ou recusa; lançamento do Bruno não troca fixo da Ana |
| D02 | Sem token nos endpoints novos | 401 |
| D03 | Excluir categoria ou forma usada por fixo ou parcelamento; mudar o tipo da categoria usada | 409 |
| D04 | Excluir a conta | Nada sobra |
| D05 | Categoria ou forma desativada em fixo ou contrato novo | Recusa; os existentes continuam editáveis e gerando |
| D06 | Telas em 390 e 1280 px: estados, rótulos, console | Sem rolagem horizontal nem erro |
| D07 | Repetir os roteiros das entregas 2 e 3 | Passam |
| D08 | `bash scripts/verificar.sh` | Código 0 |
