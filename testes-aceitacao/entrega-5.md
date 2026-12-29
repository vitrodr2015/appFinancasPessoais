# Casos de aceitação da entrega 5

Escritos antes do código. Requisitos: MET-01 a MET-07, CON-01 a CON-05, com RN09 a RN13.
Pronto quando: os exemplos de RN09 a RN13 dão os valores de `docs/requisitos.md`.

## Regras, com os exemplos do documento
| Nº | Regra | Montagem | Esperado |
| --- | --- | --- | --- |
| A01 | RN09 | Salário fixo 5.000, renda informada 4.500 | Renda 5.000; sem fixo de receita no mês, 4.500 |
| A02 | RN10 | Renda 5.000, fixos e parcelas 3.000, 10% | 500 em "reserva primeiro"; 200 em "contas primeiro" |
| A03 | RN10 | Despesas fixas maiores que a renda, "contas primeiro" | Aporte 0; valor fixo não depende do modo |
| A04 | RN11 | Disponível 4.500, pesos 4, 3, 2 | 2.000, 1.500, 1.000 |
| A05 | RN11 | Divisão que não fecha em centavos (100 em três pesos iguais) | A soma das metas é exatamente o disponível; cada uma a no máximo 1 centavo da conta exata |
| A06 | RN11 | Pesos todos 0, sem categoria, ou aporte maior que a renda | Metas 0, sem erro |
| A07 | RN12 | Abril selecionado, despesas de jan a mar com média 3.000, 6 meses | 18.000; lançamentos de abril e de dezembro anterior não entram |
| A08 | RN12 | Só 2 ou 1 meses com despesa; nenhum | Média dos disponíveis; sem nenhum, "—" |
| A09 | RN13 | Meta 1.000, limite 85: gasto 850, 851, 1.000, 1.001 | Dentro, Atenção, Atenção, Estourou |
| A10 | RN13 | Meta 0 com e sem gasto | Estourou; "Sem meta" |
| A11 | RN13 | Mudar o limite para 50 | Estados acompanham |

## Plano e metas (MET)
| Nº | Ação | Esperado |
| --- | --- | --- |
| B01 | Informar renda, modo, valor ou percentual, já guardado, meses; reabrir | Salvos |
| B02 | Negativos, percentual acima de 100, 3 casas, meses 0 ou enorme, texto | 400 por campo |
| B03 | Editar a meta de uma categoria num mês | Só aquele mês e categoria mudam; dá para voltar à sugerida |
| B04 | Meta em categoria que não é Despesa, mês inválido, valor negativo | Recusa; meta 0 é aceita |
| B05 | Totais por mês e por ano | Ano = soma dos 12 meses, conferida somando |
| B06 | Parcelas comprometidas em cada mês | Iguais à soma das parcelas do mês |

## Conferência (CON)
| Nº | Ação | Esperado |
| --- | --- | --- |
| C01 | Metas sugeridas; depois aumentar e diminuir uma | "Fecha"; depois diz quanto passa ou quanto sobra e por quê |
| C02 | Por categoria: meta, média, realizado, percentual, estado | Batem com a conta à mão; o realizado inclui fixos, parcelas e cartão no mês em que contam |
| C03 | Parcelas por categoria e quanto da meta está livre | Meta − parcelas; negativo aparece como tal |
| C04 | Reserva: meta, guardado, falta, meses para completar, previsão, cobertura | Guardado = já guardado + guardar − retirar até o mês; falta nunca negativa; aporte 0 mostra "—" |
| C05 | Fixos e variáveis, meta e realizado | Pela natureza da categoria, somando à mão |

## Isolamento, exclusões, telas e regressão
| Nº | Ação | Esperado |
| --- | --- | --- |
| D01 | Bruno consulta plano, metas e conferência; grava meta em categoria da Ana | Vazio; recusa |
| D02 | Sem token | 401 |
| D03 | Excluir ou mudar o tipo de categoria com meta editada | 409; depois de voltar à sugerida, permitido |
| D04 | Excluir a conta | Nada sobra |
| D05 | Telas em 390 e 1280 px: estados, rótulos, console | Sem rolagem horizontal nem erro; "Sem meta" e "—" onde couber |
| D06 | Repetir os roteiros das entregas 2 a 4 | Passam |
| D07 | `bash scripts/verificar.sh` | Código 0 |
