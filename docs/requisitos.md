# Requisitos do app de finanças pessoais

28 de dez. de 2026 · Vitor

## Objetivo e escopo

O app é um controle financeiro pessoal. O usuário registra o que entra, o que sai, o que se repete e o que é parcelado, e acompanha por mês suas metas de gasto e a reserva de emergência.

| Módulo | Para que serve |
| --- | --- |
| Visão geral | Painel do mês |
| Lançamentos | Registro do dia a dia |
| Fixos | Receitas e contas que se repetem todo mês |
| Parcelamentos | Compras parceladas e financiamentos |
| Metas | Orçamento por categoria e plano da reserva |
| Conferência | Comparação entre meta e realizado |
| Relatórios | Visão anual |
| Categorias e Configurações | Cadastros e parâmetros |
| Ajuda e termos de uso | Manual do app e termos, com textos próprios |

A versão 1 é um site responsivo em React, para celular e computador, aberto a qualquer pessoa que se cadastre. O app nativo em React Native fica para a versão 2 e está fora deste escopo.

Itens marcados com **(proposta)** não vieram do levantamento original. São sugestões para fechar lacunas e dependem da aprovação do Vitor.

**Restrição de licença.** O levantamento partiu de uma planilha da Loja Digital Mix, licenciada para uso pessoal, que declara protegidos a estrutura, o layout, os textos e as fórmulas. Crie telas e textos originais. Como outras pessoas poderão se cadastrar, é preciso consultar o autor da planilha ou um advogado antes de abrir o cadastro ou vender o app.

## Decisões

Vitor definiu os 14 pontos em 28/12/2026. A última coluna mostra onde cada decisão foi aplicada.

| Nº | Assunto | Decisão | Aplicada em |
| --- | --- | --- | --- |
| P01 | Tecnologia de tela | React, responsivo; app nativo em React Native só na versão 2 | RT07 |
| P02 | Quem usa | Qualquer pessoa, fazendo o próprio cadastro | ACE-01 a ACE-04 |
| P03 | Excluir categoria ou forma já usada | Bloquear a exclusão e permitir desativar | CAD-08 |
| P04 | Limites vindos da planilha | Manter 5 cartões e lista de 36 meses; não ter aviso de limite de lançamentos | CAD-03, CAD-06, VIS-10 |
| P05 | Cartão que fecha ou vence em dia inexistente | Usar o último dia do mês | RN02 |
| P06 | Comparação para trocar fixo ou parcela | Vale o mês em que o valor conta; ignorar maiúsculas, acentos e espaços extras | RN04, RN05 |
| P07 | Valor do parcelamento | O valor de cada parcela | RN16, PAR-01 |
| P08 | Data do parcelamento | No cartão, a da compra; nas outras formas, a do primeiro vencimento | RN16, PAR-01 |
| P09 | Parcela vencida | O usuário atualiza as já pagas; vencida e não paga aparece como atrasada | RN06, PAR-02 |
| P10 | Pesos da meta sugerida | Peso editável por categoria, começando em 1 | RN11, CAD-07 |
| P11 | Sobra no modo “contas primeiro” | Renda menos fixos e parcelas do mês, sem usar as metas, o que criaria um cálculo circular | RN10 |
| P12 | Média de 3 meses | Os 3 meses anteriores ao selecionado; com menos, a média dos disponíveis | RN12, CON-02 |
| P13 | Categoria com meta zero | Com gasto, Estourou; sem gasto, “Sem meta” | RN13 |
| P14 | Percentual poupado | (Guardado − retirado) ÷ receitas | RN15, REL-02 |

## Regras de negócio

Estas regras são o núcleo do sistema, e cada uma deve ter teste unitário. Os valores dos exemplos são ilustrativos.

### Como o mês é montado

1. Buscar os lançamentos cujo valor conta no mês (RN02 define o mês das compras no cartão).
2. Gerar os fixos vigentes no mês e retirar os que foram trocados por lançamento.
3. Gerar as parcelas do mês e retirar as que foram trocadas por lançamento.
4. Separar tudo por tipo: Receita, Despesa, Guardar e Retirar.
5. Calcular totais, saldo, metas e indicadores.

Categorias prontas, todas com peso 1:

- Despesa fixa: Moradia, Água, Luz, Internet e telefone
- Despesa variável: Alimentação, Transporte, Saúde, Educação, Lazer, Outros
- Receita: Salário (fixa), Outras receitas (variável)
- Reserva: Guardar na reserva (Guardar), Retirar da reserva (Retirar)

Formas de pagamento prontas: Dinheiro e Pix. Contas já existentes não recebem a lista. Com ela, o primeiro uso de VIS-10 passa a ser a conta ainda sem lançamento, fixo ou parcelamento.

### Lançamentos, cartões, fixos e parcelas

| Regra | Comportamento | Exemplo |
| --- | --- | --- |
| **RN01** Tipo automático | O tipo do lançamento vem da categoria; o usuário não o escolhe. | Categoria “Mercado”, do tipo Despesa, gera uma despesa |
| **RN02** Fatura do cartão | Compra no dia do fechamento ou depois vai para o ciclo seguinte. Se o dia de vencimento é menor ou igual ao de fechamento, soma mais um mês. O gasto conta no mês do vencimento da fatura. Fechamento ou vencimento em dia inexistente usa o último dia do mês. | Ver a tabela de casos abaixo |
| **RN03** Dia inexistente | Fixo em dia que não existe no mês usa o último dia do mês. | Fixo no dia 31 cai em 28/02/2027 e em 30/04/2027 |
| **RN04** Fixo trocado | Lançamento com o mesmo nome no mesmo mês substitui o fixo. Vale o mês em que o valor conta, e a comparação ignora maiúsculas, acentos e espaços extras. | Fixo “Água” de R$ 150 e lançamento “agua” de R$ 172: o mês conta R$ 172 |
| **RN05** Parcela trocada | Lançamento com a descrição da parcela no mesmo mês substitui a parcela, com a mesma comparação de RN04. | “Celular 7/12” de R$ 200, lançado por R$ 210: o mês conta R$ 210 |
| **RN06** Parcela atrasada | Parcela vencida que não está entre as já pagas aparece como atrasada. Continua contada no mês do vencimento e não passa para o mês atual. | Parcela vencida em março e não paga segue em março, como atrasada |
| **RN16** Valor e data do parcelamento | O valor informado é o de cada parcela. A data é a da compra no cartão, e a do primeiro vencimento nas outras formas. Saldo a pagar = parcelas não pagas × valor da parcela. | 12 parcelas de R$ 200 com 7 pagas: saldo de R$ 1.000 |

Casos de teste da fatura (RN02):

| Fechamento | Vencimento | Data da compra | Fatura vence em | Conta em |
| --- | --- | --- | --- | --- |
| Dia 5 | Dia 12 | 04/03/2027 | 12/03/2027 | Março |
| Dia 5 | Dia 12 | 05/03/2027 | 12/04/2027 | Abril |
| Dia 28 | Dia 5 | 27/03/2027 | 05/04/2027 | Abril |
| Dia 28 | Dia 5 | 28/03/2027 | 05/05/2027 | Maio |
| Dia 10 | Dia 10 | 09/03/2027 | 10/04/2027 | Abril |
| Dia 31 | Dia 10 | 28/02/2027 | 10/04/2027 | Abril |

### Reserva, metas e indicadores

| Regra | Comportamento | Exemplo |
| --- | --- | --- |
| **RN07** Reserva | Guardar e Retirar mudam o saldo da reserva e não contam como despesa nem como receita. | Guardar R$ 500 aumenta a reserva e mantém o total de despesas |
| **RN08** Saldo após a reserva | Receitas − despesas − (guardado − retirado). | 5.000 − 3.200 − (500 − 100) = R$ 1.400 |
| **RN09** Renda das metas | Soma das receitas fixas. Se não houver nenhuma, usa a renda informada. | Salário fixo de R$ 5.000 e renda informada de R$ 4.500: usa R$ 5.000 |
| **RN10** Aporte planejado | Valor fixo; ou percentual da renda, em “reserva primeiro”; ou percentual da sobra, em “contas primeiro”. Sobra = renda − despesas fixas − parcelas do mês. Sobra negativa gera aporte zero **(proposta)**. | Renda de R$ 5.000, fixos e parcelas de R$ 3.000, 10%: R$ 500 em “reserva primeiro” ou R$ 200 em “contas primeiro” |
| **RN11** Meta sugerida | (Renda − valor a guardar), dividida entre as categorias de despesa conforme o peso de cada uma. O peso começa em 1 e é editável, assim como a meta resultante. | R$ 4.500 com pesos 4, 3 e 2: R$ 2.000, R$ 1.500 e R$ 1.000 |
| **RN12** Meta da reserva | Meses desejados × média de despesa dos 3 meses anteriores ao selecionado. Com menos de 3, usa a média dos disponíveis. | Em abril, a média usa janeiro a março: 6 × R$ 3.000 = R$ 18.000 |
| **RN13** Estado da categoria | Estourou: acima de 100% da meta. Atenção: acima do limite configurado (padrão 85%). Dentro: os demais casos. Com meta zero: Estourou se houver gasto, “Sem meta” se não houver. | Meta de R$ 1.000: gasto de 850 é Dentro, 851 é Atenção, 1.000 é Atenção e 1.001 é Estourou |
| **RN14** Dados de demonstração | Registros de exemplo não entram em nenhum cálculo. | Usuário novo com exemplos vê todos os totais em zero |
| **RN15** Percentual poupado | (Guardado − retirado) ÷ receitas. Mês sem receita mostra “—” **(proposta)**. | (500 − 100) ÷ 5.000 = 8% |

## Requisitos por módulo

Cada item tem um código para ser citado em tarefas e testes, e pode ser marcado quando estiver pronto.

### Acesso

- [x] **ACE-01** Criar conta com nome, e-mail e senha, em cadastro aberto a qualquer pessoa
- [x] **ACE-02** Entrar com e-mail e senha
- [x] **ACE-03** Mostrar a cada usuário somente os próprios dados
- [x] **ACE-04** Recuperar a senha por e-mail

### Categorias e Configurações

- [x] **CAD-01** Cadastrar categorias sem nome repetido, com tipo (Despesa, Receita, Guardar ou Retirar) e natureza (Fixa ou Variável)
- [x] **CAD-02** Cadastrar e editar formas de pagamento
- [x] **CAD-03** Cadastrar até 5 cartões, com dia de fechamento e dia de vencimento
- [x] **CAD-04** Mostrar o total da fatura do mês de cada cartão
- [x] **CAD-05** Configurar o limite de atenção da meta (padrão 85%)
- [x] **CAD-06** Configurar o ano inicial da lista de meses (36 meses)
- [x] **CAD-07** Definir o peso de cada categoria de despesa, com padrão 1 (RN11)
- [x] **CAD-08** Bloquear a exclusão de categoria ou forma de pagamento já usada e permitir desativá-la
- [x] **CAD-09** Criar para cada conta nova as categorias e formas de pagamento prontas (lista abaixo), que o usuário pode editar, desativar e excluir como as demais

### Lançamentos

- [x] **LAN-01** Cadastrar, editar e excluir lançamento com data, descrição, categoria, forma de pagamento, valor e observação
- [x] **LAN-02** Definir o tipo automaticamente pela categoria (RN01)
- [x] **LAN-03** Validar campos obrigatórios e valor maior que zero, com aviso no próprio lançamento
- [x] **LAN-04** Mostrar em que mês ou fatura o lançamento entra (RN02)
- [x] **LAN-05** Totalizar por categoria e por forma de pagamento ou cartão
- [x] **LAN-06** Listar os fixos e as parcelas incluídos automaticamente no mês

### Fixos

- [x] **FIX-01** Cadastrar receita ou despesa mensal com nome, categoria, forma, valor, dia, início e fim opcional
- [x] **FIX-02** Gerar a ocorrência de cada mês dentro do período (RN03)
- [x] **FIX-03** Mostrar a situação no mês: conta, trocado por lançamento, fora do período ou vai para a fatura seguinte (RN02 e RN04)

### Parcelamentos

- [x] **PAR-01** Cadastrar contrato com nome, categoria, forma, valor da parcela, número de parcelas (1 a 60), data e parcelas já pagas (RN16)
- [x] **PAR-02** Calcular parcelas vencidas e restantes, saldo a pagar, data de quitação, próxima parcela e seu vencimento, e sinalizar as atrasadas (RN06 e RN16)
- [x] **PAR-03** Gerar cada parcela no mês correspondente (RN02, RN05 e RN06)

### Metas

- [x] **MET-01** Informar renda, valor a guardar e valor já guardado
- [x] **MET-02** Guardar valor fixo ou percentual
- [x] **MET-03** Escolher o modo “contas primeiro” ou “reserva primeiro” (RN10)
- [x] **MET-04** Definir a reserva ideal em meses de despesa (RN12)
- [x] **MET-05** Sugerir meta por categoria e por mês, com edição manual (RN11)
- [x] **MET-06** Totalizar metas por mês e por ano
- [x] **MET-07** Mostrar as parcelas já comprometidas em cada mês

### Conferência

- [x] **CON-01** Verificar se renda, reserva e metas fecham, com mensagem que explique a diferença
- [x] **CON-02** Mostrar por categoria a meta, a média de 3 meses, o realizado, o percentual e o estado (RN13)
- [x] **CON-03** Mostrar quanto de cada meta está tomado por parcelas e quanto está livre
- [x] **CON-04** Mostrar da reserva a meta, o valor guardado, quanto falta, os meses para completar, a previsão e a cobertura em meses
- [x] **CON-05** Comparar meta e realizado dos gastos fixos e variáveis

### Visão geral

- [x] **VIS-01** Selecionar o mês, com o atual como padrão
- [x] **VIS-02** Mostrar cartões de receitas, despesas, saldo após a reserva e reserva do mês (RN08)
- [x] **VIS-03** Mostrar a variação de receitas e despesas em relação ao mês anterior
- [x] **VIS-04** Mostrar gráfico de receitas e despesas ao longo dos meses
- [x] **VIS-05** Mostrar despesas por categoria
- [x] **VIS-06** Mostrar indicadores da meta de gastos, da reserva de emergência e das metas por categoria
- [x] **VIS-07** Comparar meta e realizado dos gastos fixos e variáveis
- [x] **VIS-08** Mostrar lançamentos recentes e resumo do mês
- [x] **VIS-09** Mostrar a dívida parcelada: saldo, parcelas restantes, data de quitação e parcelas dos próximos 12 meses
- [x] **VIS-10** Mostrar avisos de dados de exemplo e de primeiro uso
- [x] **VIS-11** Oferecer atalho para novo lançamento
- [x] **VIS-12** Mostrar as informações essenciais do mês em uma só tela, sem rolagem, no celular e no computador, com botões para detalhar o restante
- [x] **VIS-13** Encurtar as demais telas: mostrar primeiro o essencial do mês e abrir formulários, gráficos e detalhes por botão
- [ ] **VIS-14** Usar `#303663` como cor principal (topo e menu), `#4B57B5` em botões e item selecionado e `#EEF0FA` em fundos de destaque; verde só para receitas e vermelho só para despesas e alertas
- [ ] **VIS-15** Usar a fonte Inter, servida pelo próprio app, com valores grandes e extranegrito, títulos fortes e rótulos menores e mais claros
- [ ] **VIS-16** Navegar no celular por barra inferior (Início, Lançamentos, Relatórios, Metas, Mais) com botão de novo lançamento, e no computador por menu lateral agrupado
- [ ] **VIS-17** Aplicar em todas as telas o layout de `docs/propostas/tela-inicial.png`: mês com setas, saldo em destaque, cartões arredondados com "Ver mais", círculo com a inicial nas linhas, rosca nos gastos por categoria e barras nas metas

### Relatórios

- [x] **REL-01** Escolher o ano
- [x] **REL-02** Mostrar por mês receitas, despesas, saldo, percentual poupado (RN15) e reserva
- [x] **REL-03** Mostrar despesas por categoria no ano: realizado, meta e diferença
- [x] **REL-04** Comparar meta e realizado dos gastos fixos e variáveis
- [x] **REL-05** Mostrar gráficos de receitas e despesas e do saldo da reserva
- [x] **REL-06** Mostrar receitas e despesas do ano num gráfico de linhas, mês a mês, com os valores de cada mês abertos por botão

### Ajuda e termos de uso

- [x] **AJU-01** Oferecer manual de uso com texto próprio
- [x] **AJU-02** Mostrar os termos de uso do app com texto próprio

## Modelo de dados e API

O banco guarda apenas cadastros, planos e lançamentos. Totais, faturas, ocorrências de fixos, parcelas do mês e indicadores são calculados na consulta.

| Entidade | Campos principais | Endpoint |
| --- | --- | --- |
| Usuario | nome, e-mail, hash da senha | `/api/v1/auth` |
| Categoria | nome, tipo, natureza, peso, ativa | `/api/v1/categorias` |
| FormaPagamento | nome, é cartão, dia de fechamento, dia de vencimento, ativa | `/api/v1/formas-pagamento` |
| Lancamento | data, descrição, categoria, forma, valor, observação | `/api/v1/lancamentos` |
| Fixo | nome, categoria, forma, valor, dia, início, fim | `/api/v1/fixos` |
| Parcelamento | nome, categoria, forma, valor da parcela, quantidade, data, já pagas | `/api/v1/parcelamentos` |
| MetaCategoria | categoria, ano, mês, valor | `/api/v1/metas` |
| PlanoReserva | renda, modo, valor ou percentual, saldo inicial, meses | `/api/v1/plano-reserva` |
| Configuracao **(proposta)** | limite de atenção, ano inicial | `/api/v1/configuracoes` |
| Sem tabela própria | consultas calculadas | `/api/v1/painel`, `/api/v1/conferencia`, `/api/v1/relatorios` |

Configuracao foi acrescentada porque CAD-05 e CAD-06 não tinham onde ser gravados. Todas as entidades, exceto Usuario, pertencem a um usuário. O campo peso atende a CAD-07, e o campo ativa atende a CAD-08.

## Requisitos técnicos

- **RT01** Servidor em Spring Boot e banco MySQL, como sugerido no levantamento.
- **RT02** Autenticação por JWT, com a senha gravada somente como hash.
- **RT03** Toda consulta e alteração filtra pelo usuário autenticado, inclusive quando o código do registro vem na URL.
- **RT04** Dinheiro usa `BigDecimal` no código e `DECIMAL(15,2)` no banco, nunca `float` ou `double`.
- **RT05** Cada regra de RN01 a RN16 tem teste unitário com o exemplo deste documento.
- **RT06 (proposta)** Valores em reais (R$), datas no formato dd/mm/aaaa e arredondamento de centavos para o mais próximo.
- **RT07** Telas em React, responsivas para celular e computador. As regras de negócio ficam no servidor, para que o app em React Native da versão 2 use a mesma API.
- **RT08** Como o app guardará dados de outras pessoas, prever política de privacidade e exclusão da conta com seus dados, em atenção à LGPD.

## Ordem de desenvolvimento

São oito etapas, e cada uma usa o que a anterior entregou. Os critérios de pronto são **(proposta)**.

| Etapa | Entrega | Requisitos | Pronto quando |
| --- | --- | --- | --- |
| 1 | Autenticação, categorias, formas de pagamento e configurações | ACE, CAD-01, CAD-02, CAD-05 a CAD-08 | Um usuário entra, faz seus cadastros e não acessa os de outro |
| 2 | Lançamentos e resumo do mês | LAN-01 a LAN-03, LAN-05, VIS-01, VIS-02, VIS-08, VIS-11 | Os totais do mês seguem RN01, RN07 e RN08 |
| 3 | Cartões e regra de fatura | CAD-03, CAD-04, LAN-04 | Os seis casos de teste de RN02 passam |
| 4 | Fixos e parcelamentos | FIX, PAR, LAN-06, VIS-09 | Trocar um fixo ou uma parcela por lançamento não duplica o valor, e o saldo a pagar segue RN16 |
| 5 | Metas, reserva e conferência | MET, CON | Os exemplos de RN09 a RN13 dão os valores deste documento |
| 6 | Painel, relatórios anuais e ajuda | VIS-03 a VIS-07, VIS-10, REL, AJU | O total anual é igual à soma dos 12 meses, e RN14 e RN15 são respeitadas |
| 7 | Categorias prontas e visão mensal compacta | CAD-09, VIS-12, VIS-13, REL-06 | Uma conta nova já consegue lançar, e o essencial do mês aparece sem rolar em 390 × 844 e 1280 × 800 |
| 8 | Novo visual | VIS-14 a VIS-17 | As telas seguem a proposta aprovada em 390 e 1280 px, sem mudar o que o app faz |
