# Casos de aceitação da entrega 7

Escritos antes do código. Requisitos: CAD-09, VIS-12 e VIS-13.
Pronto quando: uma conta nova já consegue lançar, e o essencial do mês aparece sem rolar em 390 × 844 e 1280 × 800.

## Categorias e formas prontas (CAD-09)
| Nº | Ação | Esperado |
| --- | --- | --- |
| A01 | Criar conta | As 14 categorias da lista, com nome, tipo, natureza, peso 1 e ativas; formas Dinheiro e Pix; nenhum cartão |
| A02 | Lançar logo após criar a conta | Lançamento salvo sem cadastrar nada antes |
| A03 | Editar, desativar, reativar e excluir uma pronta | Como qualquer outra; a usada não é excluída nem muda de tipo |
| A04 | Cadastrar nome igual ao de uma pronta | Recusado como repetido; depois de excluir a pronta, aceito e ela não volta |
| A05 | Conta criada antes desta versão | Nada é acrescentado |
| A06 | Cadastro com e-mail repetido e dois cadastros ao mesmo tempo | Sem conta pela metade nem itens em dobro |
| A07 | RN11 com renda 5.000, reserva 500 e as 10 despesas com peso 1 | Cada meta 450,00; soma fecha em 4.500,00 |
| A08 | Bruno e Ana | Cada um só altera a própria lista; excluir a conta não deixa nada |
| A09 | Primeiro uso (VIS-10) | Aviso aparece sem lançamento, fixo ou parcelamento e some depois; exemplos continuam fora das contas (RN14) |

## Visão mensal (VIS-12)
| Nº | Ação | Esperado |
| --- | --- | --- |
| B01 | Abrir o app com mês cheio (faturas, atrasadas, categorias estouradas) em 390 × 844 | Sem rolar: mês, receitas, despesas, saldo, reserva, novo lançamento e o que pede atenção |
| B02 | O mesmo em 1280 × 800 | Idem |
| B03 | Conta vazia, valores grandes, negativos e nomes longos | Continua cabendo, sem rolagem horizontal |
| B04 | Abrir cada botão de detalhar | Todas as informações de VIS-03 a VIS-10 continuam acessíveis e corretas; fecha de novo |
| B05 | Teclado e leitor de tela | Botões dizem o que abrem e se estão abertos |
| B06 | Entrar no app | Cai na visão do mês atual |

## Demais telas (VIS-13)
| Nº | Ação | Esperado |
| --- | --- | --- |
| C01 | Cada aba, em 390 × 844, com dados | O essencial aparece na primeira tela; formulários, gráficos e detalhes abrem por botão |
| C02 | Medir a altura de cada aba antes e depois | Bem menor; o menu do celular não ocupa a primeira tela |
| C03 | Criar, editar e excluir em cada aba com formulário | Funciona; erros por campo visíveis; editar abre o formulário |

## Relatório em linhas (REL-06, pedido durante a entrega)
| Nº | Ação | Esperado |
| --- | --- | --- |
| E01 | Abrir Relatórios em 390 e 1280 px | Um gráfico com duas linhas (receitas e despesas), 12 meses, legenda que não depende só de cor, sem rolagem horizontal |
| E02 | Conferir os pontos com o relatório do servidor | Posição proporcional ao valor de cada mês; ano vazio e um valor muito maior que os outros não quebram o desenho |
| E03 | Abrir os valores mês a mês | Botão mostra os 12 meses (REL-02); há texto equivalente para leitor de tela |

## Regressão
| Nº | Ação | Esperado |
| --- | --- | --- |
| D01 | Roteiros das entregas 2 a 6, adaptados às telas novas | Mesmos valores |
| D02 | Testes antigos | Nenhum removido, pulado ou afrouxado; adaptações só na preparação e na navegação |
| D03 | `bash scripts/verificar.sh` duas vezes | Código 0 |
| D04 | Manual e política | Dizem o que o app agora faz |
