# Casos de aceitação da entrega 2

Escritos antes do código. Requisitos: LAN-01, LAN-02, LAN-03, LAN-05, VIS-01, VIS-02, VIS-08, VIS-11, com RN01, RN07 e RN08.
Pronto quando: os totais do mês seguem RN01, RN07 e RN08.

Usuários: Ana e Bruno. Cartão e fatura (RN02) são da entrega 3; aqui o lançamento conta no mês da data.

## LAN-01 Cadastrar, editar e excluir
| Nº | Ação | Esperado |
| --- | --- | --- |
| A01 | Criar lançamento com data, descrição, categoria, forma, valor e observação; listar o mês | Aparece com todos os campos |
| A02 | Criar sem observação | Aceito |
| A03 | Editar todos os campos, inclusive mudando a data para outro mês | Sai de um mês e entra no outro, com totais corretos nos dois |
| A04 | Excluir (com confirmação na tela) | Some e os totais mudam |
| A05 | Datas 31/12/2026, 01/01/2027, 28/02/2027, 29/02/2028 | Cada uma conta só no seu mês |

## LAN-02 e RN01 Tipo pela categoria
| Nº | Ação | Esperado |
| --- | --- | --- |
| B01 | Lançar em "Mercado" (Despesa) | Tipo despesa |
| B02 | Enviar `tipo: RECEITA` no corpo com categoria Despesa | Ignorado ou recusado; nunca vira receita |
| B03 | Trocar a categoria do lançamento para uma de outro tipo | O tipo e os totais acompanham |
| B04 | Tela | O usuário não escolhe o tipo |
| B05 | Mudar o tipo de uma categoria já usada | Recusa com aviso (não altera o histórico); nome, natureza e peso continuam editáveis; categoria sem uso muda de tipo |

## LAN-03 Validação
| Nº | Ação | Esperado |
| --- | --- | --- |
| C01 | Faltando data, descrição, categoria, forma ou valor; corpo vazio; JSON quebrado | 400 com mensagem por campo em português; nunca 500 |
| C02 | Valor 0, negativo, texto, mais de 2 casas (10.005), acima de DECIMAL(15,2), 1e20 | 400; nada é arredondado ou cortado em silêncio |
| C03 | Valores 0.01 e 9999999999999.99 | Aceitos e devolvidos exatos |
| C04 | Data 30/02/2027, 2027-13-01, texto, ano 1 ou 99999; descrição só com espaços ou longa demais; observação longa demais | 400 |
| C05 | Categoria ou forma inexistente | Recusa (400 ou 404), sem 500 |
| C06 | Categoria ou forma desativada em lançamento novo | Recusa; editar um lançamento antigo que já a usa continua possível; a tela não a oferece em lançamento novo |
| C07 | Tela: enviar formulário vazio, "0", "abc", "1.234,56", "1234.56", "10,005" | Aviso no próprio formulário; 1.234,56 grava 1234.56; nunca grava um valor diferente do digitado |

## LAN-05 Totais por categoria e forma
| Nº | Ação | Esperado |
| --- | --- | --- |
| D01 | Vários lançamentos em 2 categorias e 2 formas | Totais por categoria e por forma batem com a soma à mão; 0,10 + 0,20 = 0,30 |
| D02 | Lançamentos de outro mês | Não entram |

## VIS-01 Mês
| Nº | Ação | Esperado |
| --- | --- | --- |
| E01 | Abrir a visão geral | Mês atual selecionado, vindo do relógio do servidor |
| E02 | Escolher outro mês | Cartões, recentes e totais mudam; a escolha vale também na tela de lançamentos |
| E03 | Lista de meses | Os 36 meses da configuração; o mês atual sempre disponível |
| E04 | `mes` inválido ou ausente na API | 400 para inválido; ausente usa o atual; nunca 500 |

## VIS-02, RN07 e RN08 Cartões
| Nº | Ação | Esperado |
| --- | --- | --- |
| F01 | Receita 5.000, despesa 3.200, guardar 500, retirar 100 | Receitas 5.000; despesas 3.200; saldo 1.400; reserva do mês 400 |
| F02 | Só guardar 500 | Despesas e receitas 0; reserva 500; saldo −500 |
| F03 | Retirar maior que o guardado | Reserva do mês negativa e saldo somando a diferença |
| F04 | Despesa maior que receita | Saldo negativo, visível como tal |
| F05 | Mês sem lançamentos | Todos os valores R$ 0,00 |

## VIS-08 e VIS-11
| Nº | Ação | Esperado |
| --- | --- | --- |
| G01 | Mais de 5 lançamentos no mês | Recentes mostram os mais novos primeiro, só do mês; há resumo do mês |
| G02 | Mês vazio; usuário sem categoria ou forma | Estado vazio que explica o que fazer |
| G03 | Atalho "novo lançamento" na visão geral | Abre o formulário; depois de salvar, os valores aparecem atualizados |

## Isolamento, exclusões e regressão
| Nº | Ação | Esperado |
| --- | --- | --- |
| H01 | Bruno lista, consulta, edita e exclui lançamento da Ana pelo id; consulta o painel | Lista e painel vazios; 404 por id; nada da Ana muda |
| H02 | Bruno cria lançamento com categoria ou forma da Ana; edita o dele apontando para elas | Recusa; nada é gravado |
| H03 | Sem token em cada endpoint novo | 401 |
| H04 | CAD-08 real: excluir categoria e forma usadas em lançamento | 409 sugerindo desativar; depois de excluir o lançamento, dá para excluir |
| H05 | RT08: excluir a conta com lançamentos | Nenhuma linha do usuário sobra; dados do Bruno intactos |
| H06 | Telas novas em 390 e 1280 px: carregando, vazio, erro, sucesso, console | Sem rolagem horizontal, campos com rótulo, sem erro no console; valores em R$ e datas dd/mm/aaaa |
| H07 | `bash scripts/verificar.sh` | Código 0, incluindo os testes da entrega 1 |
| H08 | JavaScript | Nenhuma soma ou cálculo de dinheiro na tela |
