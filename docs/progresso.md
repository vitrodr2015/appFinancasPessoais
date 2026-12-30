# Progresso das entregas

Mantido pelo coordenador. Estados: `não iniciada`, `em desenvolvimento`, `em validação`, `em ajuste`, `aprovada`, `bloqueada`.

| Entrega | Conteúdo | Estado | Rodadas de ajuste | Aprovada em |
| --- | --- | --- | --- | --- |
| 1 | Autenticação, categorias, formas de pagamento e configurações | aprovada | 0 | 28/12/2026 |
| 2 | Lançamentos e resumo do mês | aprovada | 0 | 28/12/2026 |
| 3 | Cartões e regra de fatura | aprovada | 0 | 28/12/2026 |
| 4 | Fixos e parcelamentos | aprovada | 0 | 28/12/2026 |
| 5 | Metas, reserva e conferência | aprovada | 0 | 28/12/2026 |
| 6 | Painel, relatórios anuais e ajuda | aprovada | 0 | 29/12/2026 |
| 7 | Categorias prontas e visão mensal compacta | aprovada | 0 | 30/12/2026 |
| 8 | Novo visual | aprovada | 2 | 30/12/2026 |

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

Entrega 1 (28/12/2026), todas fáceis de mudar:

- Nomes de categoria e de forma de pagamento são únicos por usuário, ignorando maiúsculas, acentos e espaços extras (mesma comparação de RN04).
- Peso da categoria (CAD-07) é um inteiro de 0 a 1000, padrão 1.
- Limite de atenção (CAD-05) é um inteiro de 1 a 100.
- Ano inicial (CAD-06) começa no ano atual; a lista tem 36 meses a partir de janeiro dele.
- Cartão (indicador, fechamento e vencimento) fica para a entrega 3, junto de CAD-03.
- CAD-08: como ainda não há lançamentos, o bloqueio é garantido por chave estrangeira no banco e testado com uso simulado. As entregas 2 a 5 precisam conferir de novo com uso real.
- Excluir a conta (RT08) pede a senha.
- Escolhas do desenvolvedor que aceitei: senha de 8 caracteres a 72 bytes; login vale 8 h e o link de recuperação 1 h (configuráveis); nome do usuário até 100 caracteres, categoria e forma até 60; o ano inicial é gravado no cadastro e não muda sozinho na virada do ano; fuso padrão America/Sao_Paulo.

Entrega 2 (28/12/2026):

- A sessão seguinte à entrega 1 começou em `claude/tender-franklin-yq165m`, avançado (fast-forward) até o fim de `claude/kind-feynman-xyr5aq`, onde estava a entrega 1. O `main` não foi alterado.
- O tipo de uma categoria já usada não pode mudar, para não alterar o histórico (RN01). Nome, natureza e peso continuam editáveis.
- Forma de pagamento é obrigatória no lançamento, em todos os tipos.
- Categoria ou forma desativada não aceita lançamento novo; o lançamento antigo que já a usa continua editável.
- Valor com mais de 2 casas é recusado, não arredondado.
- O mês atual aparece no seletor mesmo que esteja fora da lista de 36 meses.

Entrega 3:

- Forma comum pode virar cartão e vice-versa, mesmo já usada; os meses são recalculados, inclusive os passados.
- A fatura soma só despesas; receita ou estorno no cartão não soma nem abate.
- Cartão desativado só aparece nas faturas dos meses em que tem lançamento.
- Compra no fim de 2102 conta em 2103, fora do seletor; é salva sem erro.

Entrega 4:

- Início e fim do fixo são meses. Fixo aceita categoria de Receita ou Despesa; parcelamento, só Despesa.
- "Já pagas" é uma quantidade, e valem as primeiras. Vencida é a que venceu antes de hoje; restantes são as não pagas; a próxima é a primeira não paga.
- Um lançamento com o nome de um fixo ou de uma parcela troca todos os itens com esse nome no mês em que conta, e não marca a parcela como paga.
- Em cartão pode haver duas ocorrências do mesmo fixo numa fatura (fecha dia 31, vence dia 10); segue a RN02.
- Dívida (VIS-09) é sempre a partir de hoje; os 12 meses somam as não pagas, e as atrasadas de meses passados entram só no saldo.

Entrega 5:

- Renda, sobra e parcelas do mês usam o valor que de fato conta: se um lançamento trocou um fixo ou uma parcela, vale o do lançamento, com a categoria dele.
- A meta sugerida é calculada na consulta e só a editada é gravada; dá para voltar à sugerida. A divisão fecha exatamente no disponível (maiores restos), e só categorias ativas recebem parte.
- A média de RN12 usa, entre os 3 meses anteriores, só os que têm despesa; sem nenhum, mostra "—".
- Guardado = já guardado + guardar − retirar até o mês selecionado. Meses para completar arredonda para cima.
- Plano começa zerado, com 6 meses (de 1 a 60).

Entrega 6 (antes de delegar):

- Dados de exemplo (RN14 e VIS-10): são opcionais, criados por um botão no primeiro uso, marcados como exemplo, fora de todo cálculo e removidos de uma vez. Conta nova não os recebe sozinha.
- Primeiro uso é não ter categoria nem forma de pagamento própria. O aviso aparece na Visão geral; a conta nova continua abrindo em Categorias.
- Exemplo não se edita nem se exclui um a um, nem pode ser usado em registro real; saem todos juntos.
- Relatórios: percentuais com 1 casa, meses futuros com o previsto, anos conforme a lista de 36 meses.
- Indicador de meta de gastos: soma das metas contra o realizado das categorias de despesa, com o estado da RN13.

Entrega 7 (pedida pelo Vitor em 30/12/2026, com CAD-09, VIS-12 e VIS-13 acrescentados aos requisitos a pedido dele):

- Ele aprovou a lista de categorias e formas proposta, com peso 1.
- Essencial do mês: mês, receitas, despesas, saldo, reserva, atalho de novo lançamento e o que pede atenção (faturas, categorias estouradas ou em atenção, parcelas atrasadas). O restante abre por botão.
- Só contas novas recebem a lista.
- Durante a entrega o Vitor pediu o relatório em gráfico de linhas (REL-06). Os valores mês a mês continuam disponíveis por botão, porque REL-02 os pede.

Entrega 8 (pedida pelo Vitor em 30/12/2026, com VIS-14 a VIS-17 acrescentados aos requisitos a pedido dele):

- Ele escolheu a cor `#303663`, pediu a fonte com mais destaque e aprovou a imagem `docs/propostas/tela-inicial.png`. Os valores dela são inventados; serve de referência de layout.
- Para o destaque ser perceptível, os valores ficam maiores e os rótulos menores e mais claros (sugestão feita a ele na conversa).
- Só muda o visual. Os prints de outros apps foram usados como inspiração de layout, sem copiar funções.
- Começa depois de a entrega 7 ser aprovada.

## Depende do Vitor

- Confirmar os itens da tabela acima.
- Contratar um serviço de e-mail e informar os dados de SMTP antes de publicar o app.
- Informar o responsável pelo app e um canal de contato: a política de privacidade avisa na tela que ainda faltam. Revisar também o texto dela e o dos termos antes de abrir o cadastro.
- Consultar o autor da planilha ou um advogado antes de abrir o cadastro ao público.
- Antes de abrir o cadastro, decidir sobre proteções que os requisitos não pedem e que não existem: limite de tentativas de login e de pedidos de recuperação; "Sair" revogar o token no servidor (hoje ele fica no navegador e vale até expirar).
- Seguir o README no Windows e dizer se algo falhar: só foi testado no Linux.

## Pendências para as próximas entregas

Nenhuma das anteriores: CAD-08 foi conferido com uso real e as tabelas novas entram na exclusão da conta. A entrega 7 foi acrescentada depois.

## Registro

Uma entrada por validação: data, entrega, o que foi testado, falhas devolvidas, casos não testados.

### 28/12/2026, entrega 1: aprovada na primeira validação

- Diff lido (backend, telas, testes, scripts): consultas filtradas pelo usuário; nenhum teste pulado; `docs/` e `testes-aceitacao/` não foram alterados pelo desenvolvedor.
- `bash scripts/verificar.sh`: código 0. Backend 99 testes (0 pulados), frontend 8, Playwright 6 em 390 e 1280 px.
- App subido de um clone limpo pelos passos do README (no Linux).
- API: 222 verificações dos casos A a J, com conferência no banco, sem falha. CAD-08 testado com tabela temporária que referencia categoria e forma.
- Telas: 94 verificações em 390 e 1280 px, 32 capturas olhadas e console sem erros inesperados, sem falha.
- B04: sem `APP_JWT_SEGREDO` o servidor não sobe e informa a variável.
- Nenhuma regra RN com cálculo nesta entrega. O desenvolvedor informou que só o teste de comparação de nomes foi escrito antes do código.
- Não testado: execução no Windows (PowerShell, `mvnw.cmd`, Git Bash); envio por um SMTP real com autenticação e STARTTLS.
- Falhas devolvidas: nenhuma.

### 28/12/2026, entrega 2: aprovada na primeira validação

- Diff lido (backend, telas, testes): consultas filtradas pelo usuário; categoria e forma procuradas só entre as do usuário; nenhum teste removido, pulado ou afrouxado.
- `bash scripts/verificar.sh`: código 0. Frontend 23 testes, Playwright 8 em 390 e 1280 px.
- API: 173 verificações dos casos A a H, com conferência no banco, sem falha e sem erro no log.
- Telas: 100 verificações em 390 e 1280 px, capturas olhadas, console sem erros inesperados.
- RN08 à mão: 5.000 − 3.200 − (500 − 100) = 1.400. RN07: guardar 500 não muda despesas nem receitas. RN01: tipo enviado pelo cliente é ignorado.
- Aceito: o campo de data é o nativo do navegador e segue o idioma dele (no Chromium em inglês aparece mm/dd/aaaa); as listas mostram dd/mm/aaaa. "1.234" digitado vale mil duzentos e trinta e quatro, e a tela mostra o que será gravado.
- Não testado: campo de data num navegador em português; Windows.
- Falhas devolvidas: nenhuma.

### 28/12/2026, entrega 3: aprovada na primeira validação

- Diff lido (backend, telas, testes): filtro por usuário em todas as consultas; nenhum teste removido, pulado ou afrouxado (um dado simulado ganhou `contaEm`).
- `bash scripts/verificar.sh`: código 0. Frontend 25 testes, Playwright 10 em 390 e 1280 px.
- API: 163 verificações, incluindo os 6 casos de RN02, 8 bordas, limite de 5 cartões sob concorrência e isolamento. Os 173 da entrega 2 repetidos, sem falha e sem erro no log.
- Telas: cartões, faturas e mês em que conta em 390 e 1280 px, e o roteiro da entrega 2 repetido (100 verificações), com console limpo.
- RN02 à mão: compra em 05/03/2027, fecha 5, vence 12: a fatura vence em 12/04/2027.
- Aceito: dia digitado com letras mostra, no próprio campo, a mensagem geral de formato; o intervalo de 1 a 31 está na dica do campo.
- Não testado: Windows.
- Falhas devolvidas: nenhuma.

### 29/12/2026, entrega 4: aprovada na primeira validação

- Diff lido (backend, telas, testes): filtro por usuário em todas as consultas; ocorrências e totais calculados na consulta; nenhum teste removido, pulado ou afrouxado.
- `bash scripts/verificar.sh`: código 0. Frontend 25 testes, Playwright 12 em 390 e 1280 px.
- API: 177 verificações de RN02 a RN06, RN16, dívida dos 12 meses conferida à mão, isolamento e exclusão. Entregas 2 (175) e 3 (163) repetidas, sem falha e sem erro no log.
- Telas: fixos, parcelamentos, lista do mês e dívida em 390 e 1280 px, com erro e carregando nas telas novas; roteiros das entregas 2 e 3 repetidos; console limpo.
- À mão: RN16, 12 parcelas de 200 com 5 pagas = saldo 1.400; RN03, dia 31 cai em 28/02/2027 e 30/04/2027; RN04, "Água" 150 trocada por "agua" 172 conta 172.
- Não testado: Windows; campo de mês em Firefox e Safari.
- Falhas devolvidas: nenhuma.

### 29/12/2026, entrega 5: aprovada na primeira validação

- Diff lido (backend, telas, testes): filtro por usuário em todas as consultas; só metas editadas e o plano são gravados; nenhum teste removido, pulado ou afrouxado.
- `bash scripts/verificar.sh`: código 0. Frontend 25 testes, Playwright 14 em 390 e 1280 px.
- API: 135 verificações com os exemplos de RN09 a RN13, conta à mão de CON-02 a CON-05, isolamento, exclusão e envios simultâneos (sem erro 500). Entregas 2 (177), 3 (163) e 4 (177) repetidas, sem falha.
- Telas: metas e conferência em 390 e 1280 px (54 verificações), ano de metas e parcelas conferido à parte, roteiros anteriores repetidos, console limpo.
- À mão: RN09 usa 5.000 do salário fixo e não os 4.500 informados; RN10 500 e 200; RN11 2.000, 1.500 e 1.000; RN12 6 × 3.000 = 18.000; RN13 850 Dentro, 851 e 1.000 Atenção, 1.001 Estourou.
- Pendência passada à entrega 6: o teste de tela da entrega 4 preenche "Nome" logo após navegar e pode falhar por corrida.
- Não testado: Windows; navegadores além do Chromium.
- Falhas devolvidas: nenhuma.

### 29/12/2026, entrega 6: aprovada na primeira validação

- Diff lido (servidor, migração V11, telas, textos, testes): consultas novas filtradas pelo usuário; relatórios e gráficos calculados na consulta; nenhum teste removido, pulado ou afrouxado. Os testes de tela antigos passaram a esperar o título da tela antes de preencher, com as mesmas verificações.
- `bash scripts/verificar.sh`: código 0 em duas execuções seguidas. Playwright 20 em 390 e 1280 px.
- API: 244 verificações (variação, 12 meses, gráficos iguais à conferência, relatório anual, exemplos, isolamento, 401, exclusão da conta, 8 envios simultâneos de exemplos), sem erro no log. Entregas 2 (177), 3 (163), 4 (177) e 5 (135) repetidas, sem falha.
- Telas: 86 verificações em 390 e 1280 px (termos e privacidade sem login, primeiro uso, exemplos, painel, relatórios, ajuda), capturas olhadas, console limpo; erro e nova tentativa nos botões de exemplo; nenhum acesso a site externo e nenhum cookie. Roteiros 2 a 5 repetidos: só as 4 diferenças já conhecidas, que são expectativas erradas dos meus roteiros (mensagem genérica de formato no dia do cartão; 3 parcelas atrasadas, e não 2).
- À mão: total de 2026 = soma dos 12 meses (receitas 15.500, despesas 2.300, reserva −500, saldo 13.700); RN15 (500 − 100) ÷ 5.000 = 8,0%, sem receita "—", retirada maior −90,0%; RN14 usuário com exemplos vê todos os totais em zero.
- Manual, termos e privacidade conferidos com o que o app faz.
- Não testado: Windows; navegadores além do Chromium; desempenho com muitos dados (o painel monta cerca de 17 meses por consulta; com poucos dados levou 0,09 s).
- Falhas devolvidas: nenhuma.

### 30/12/2026, entrega 7: aprovada na primeira validação

- Diff lido (servidor, telas, testes): categorias e formas criadas na transação do cadastro, sem migração para contas antigas; consultas novas filtradas pelo usuário. Nenhum teste removido, pulado ou afrouxado; os roteiros de tela antigos ganharam só preparação e navegação. Dois valores de teste mudaram por causa de CAD-09 e do nome "(exemplo)".
- `bash scripts/verificar.sh`: código 0 em duas execuções. Playwright 28.
- API: 44 verificações de CAD-09, primeiro uso, "pede atenção" (RN13, atrasadas), RN11 com as 10 despesas (450,00 cada) e cadastros simultâneos. Entregas 2 (177), 3 (163), 4 (177), 5 (135) e 6 (244) repetidas, sem falha. O roteiro da entrega 4 passou a usar datas relativas a hoje.
- Telas: 140 verificações em 390 × 844 e 1280 × 800 (essencial na primeira tela, botões de detalhar, pontos do gráfico de linhas conferidos com o servidor), capturas de todas as abas olhadas, console limpo. No celular, a visão geral caiu de cerca de 5.300 px para 874 px.
- Não testado: roteiros de tela das entregas 2 a 6 na forma antiga (as telas mudaram; a cobertura veio dos testes de tela do projeto, que passam); leitor de tela real; Windows; navegadores além do Chromium.
- Aceito: Categorias, Metas, Conferência e listas cheias ainda rolam no celular; o menu do celular não fecha com Esc (a entrega 8 troca a navegação); nome muito comprido sozinho em "Pede atenção" é cortado com reticências.
- Falhas devolvidas: nenhuma.

### 30/12/2026, entrega 8: aprovada após 2 rodadas de ajuste

- Diff lido (servidor, telas, testes): só visual; os campos novos (fatias da rosca, barras, metas em destaque, demais categorias) são calculados no servidor. Nenhum teste removido, pulado ou afrouxado nas entregas anteriores; os roteiros antigos mudaram só a navegação.
- `bash scripts/verificar.sh`: código 0 na versão final. Frontend 29 testes, Playwright 34.
- API: entregas 2 (177), 3 (163), 4 (177), 5 (135), 6 (244) e 7 (44) repetidas, sem falha e sem erro no log.
- Telas: 176 verificações em 390 × 844 e 1280 × 800 (essencial acima da barra inferior, navegação, "Mais" e Esc, setas e mês distante, rosca contra o servidor, cores, fonte Inter, nenhum pedido externo), capturas olhadas, console limpo.
- Devolvido na rodada 1: cartão "Metas" escondia as categorias estouradas; "Gastos por categoria" listava tudo; abas mais longas que na entrega 7. Na rodada 2: Início longo no celular; "Metas" e "Últimos lançamentos" passaram a começar recolhidos.
- Diferenças aceitas em relação à imagem: botão + dentro da barra inferior (flutuando cobriria conteúdo); "Saldo após a reserva" no lugar de "Saldo do mês"; "Pede atenção" com os três grupos; a tela Metas mostra o gasto do mês com barra.
- Não testado: Windows; Firefox e Safari; celular real; leitor de tela real; larguras abaixo de 390 px.
