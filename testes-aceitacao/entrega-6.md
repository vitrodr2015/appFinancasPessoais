# Casos de aceitação da entrega 6

Escritos antes do código. Requisitos: VIS-03 a VIS-07, VIS-10, REL-01 a REL-05, AJU-01, AJU-02, política de privacidade (RT08), com RN14 e RN15.
Pronto quando: o total anual é igual à soma dos 12 meses, e RN14 e RN15 são respeitadas.

## Painel (VIS)
| Nº | Ação | Esperado |
| --- | --- | --- |
| A01 | VIS-03: variação de receitas e despesas contra o mês anterior | Valor e percentual à mão, inclusive queda; anterior zero mostra "—"; janeiro compara com dezembro |
| A02 | VIS-04: gráfico ao longo dos meses | Valores de cada mês iguais aos do painel; legível em 390 px e com texto alternativo ou tabela |
| A03 | VIS-05: despesas por categoria | Somam o total de despesas do mês |
| A04 | VIS-06: meta de gastos, reserva e metas por categoria | Iguais à conferência do mesmo mês; sem plano ou sem meta, sem erro |
| A05 | VIS-07: fixos e variáveis | Iguais à conferência |

## Exemplos e primeiro uso (VIS-10, RN14)
| Nº | Ação | Esperado |
| --- | --- | --- |
| B01 | Usuário novo | Aviso de primeiro uso que diz o que fazer; some quando há cadastros |
| B02 | Adicionar exemplos | Aparecem marcados, com aviso; todos os totais em zero no painel, faturas, dívida, metas, conferência e relatórios |
| B03 | Com exemplos, fazer cadastros reais | Exemplos não mudam nenhuma conta, não recebem meta, não trocam fixo nem parcela e não ocupam os 5 cartões |
| B04 | Remover os exemplos, e adicionar duas vezes | Só os exemplos saem; não duplica; registros reais ficam |

## Relatórios (REL, RN15)
| Nº | Ação | Esperado |
| --- | --- | --- |
| C01 | Escolher o ano | Padrão atual; inválido dá 400 |
| C02 | Receitas, despesas, saldo, percentual poupado e reserva por mês | Cada mês igual ao painel; total = soma dos 12, somada à parte |
| C03 | RN15: (500 − 100) ÷ 5.000 | 8%; mês sem receita mostra "—"; retirada maior dá negativo; total anual calculado sobre os totais |
| C04 | Categorias no ano: realizado, meta, diferença | Soma dos 12 meses de cada uma, à mão |
| C05 | Fixos e variáveis no ano | Soma dos meses |
| C06 | Gráficos de receitas e despesas e do saldo da reserva | Saldo acumulado = já guardado + guardar − retirar até cada mês, inclusive anos anteriores |

## Ajuda, termos e privacidade
| Nº | Ação | Esperado |
| --- | --- | --- |
| D01 | Abrir ajuda, termos e privacidade | Textos próprios, em português; termos e privacidade abrem sem entrar, com link na criação de conta |
| D02 | Conferir o texto com o app | Não promete o que o app não faz (dados guardados, exclusão, e-mail, segurança); o manual cobre os módulos e bate com as regras; sem contato ou empresa inventados |

## Isolamento, telas e regressão
| Nº | Ação | Esperado |
| --- | --- | --- |
| E01 | Bruno consulta painel e relatórios; remove exemplos | Nada da Ana aparece nem é apagado |
| E02 | Sem token nos endpoints novos; excluir conta com exemplos | 401; nada sobra |
| E03 | Telas em 390 e 1280 px: estados, rótulos, console | Sem rolagem horizontal nem erro |
| E04 | Repetir os roteiros das entregas 2 a 5 | Passam |
| E05 | `bash scripts/verificar.sh` várias vezes | Código 0 em todas |
