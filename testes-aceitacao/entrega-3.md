# Casos de aceitação da entrega 3

Escritos antes do código. Requisitos: CAD-03, CAD-04, LAN-04, com RN02 (e LAN-05 por cartão).
Pronto quando: os seis casos de teste de RN02 passam.

## RN02, os seis casos (cada um como teste unitário e pela API)
| Nº | Fechamento | Vencimento | Compra | Fatura vence | Conta em |
| --- | --- | --- | --- | --- | --- |
| A01 | 5 | 12 | 04/03/2027 | 12/03/2027 | março |
| A02 | 5 | 12 | 05/03/2027 | 12/04/2027 | abril |
| A03 | 28 | 5 | 27/03/2027 | 05/04/2027 | abril |
| A04 | 28 | 5 | 28/03/2027 | 05/05/2027 | maio |
| A05 | 10 | 10 | 09/03/2027 | 10/04/2027 | abril |
| A06 | 31 | 10 | 28/02/2027 | 10/04/2027 | abril |

## RN02, bordas (calculadas à mão a partir da regra)
| Nº | Fechamento / vencimento | Compra | Fatura vence |
| --- | --- | --- | --- |
| B01 | 31 / 10 | 27/02/2027 | 10/03/2027 |
| B02 | 30 / 31 | 29/04/2027 (abril: fecha no dia 30) | 30/04/2027 |
| B03 | 30 / 31 | 28/02/2027 (fechamento vira 28) | 31/03/2027 |
| B04 | 5 / 31 | 04/02/2027 | 28/02/2027 |
| B05 | 28 / 5 | 28/12/2026 | 05/02/2027 (virada de ano) |
| B06 | 5 / 12 | 05/12/2026 | 12/01/2027 |
| B07 | 29 / 5 | 28/02/2028 (bissexto) | 05/03/2028 |
| B08 | 29 / 5 | 29/02/2028 | 05/04/2028 |

## CAD-03 Cartões
| Nº | Ação | Esperado |
| --- | --- | --- |
| C01 | Criar 5 cartões; criar o 6º; transformar uma forma comum em cartão com 5 existentes | 5 aceitos; o 6º recusado com aviso, inclusive desativados contando |
| C02 | Enviar várias criações de cartão ao mesmo tempo com 4 existentes | No máximo 5 ficam gravados; sem 500 |
| C03 | Cartão sem fechamento ou vencimento; dia 0, 32, texto, fracionado | 400 por campo |
| C04 | Forma comum enviando dias | Dias ignorados ou recusados; nunca fica cartão sem querer |
| C05 | Bruno cria 5 cartões com Ana já tendo 5 | Aceito |
| C06 | Editar os dias de um cartão com compras | As compras passam a contar conforme os novos dias (calculado na consulta) |
| C07 | Excluir cartão usado; excluir sem uso | 409; 204 (e libera vaga) |

## CAD-04, LAN-04 e LAN-05
| Nº | Ação | Esperado |
| --- | --- | --- |
| D01 | Compra em março que vence em abril | Sai dos totais de março e entra nos de abril (painel, lista, totais) |
| D02 | Lançamento em cartão | Mostra o mês em que conta e o vencimento da fatura; a data da compra continua a digitada |
| D03 | Lançamento fora de cartão | Conta no mês da data |
| D04 | Total da fatura do mês de cada cartão | Soma à mão das compras que vencem no mês; cartão sem compra mostra R$ 0,00 |
| D05 | Estorno ou tipos não despesa num cartão (receita no cartão) | O total da fatura não soma receita como gasto |
| D06 | Compra em 2102-12 que venceria em 2103 | Sem erro 500 |

## Isolamento, tela e regressão
| Nº | Ação | Esperado |
| --- | --- | --- |
| E01 | Bruno lista faturas, consulta e edita cartão da Ana; lança no cartão dela | Nada aparece; 404 ou recusa |
| E02 | Sem token nos endpoints novos | 401 |
| E03 | Telas em 390 e 1280 px: cadastrar cartão, ver faturas, ver mês em que conta; estados e console | Sem rolagem horizontal, rótulos, sem erro |
| E04 | Excluir a conta com cartões e compras | Nada sobra |
| E05 | Repetir os casos de API e tela da entrega 2 | Continuam passando |
| E06 | `bash scripts/verificar.sh` | Código 0 |
