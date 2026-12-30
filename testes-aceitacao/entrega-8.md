# Casos de aceitação da entrega 8

Escritos antes do código. Requisitos: VIS-14 a VIS-17. Referência: `docs/propostas/tela-inicial.png`.
Pronto quando: as telas seguem a proposta aprovada em 390 e 1280 px, sem mudar o que o app faz.

| Nº | Ação | Esperado |
| --- | --- | --- |
| A01 | Conferir as cores calculadas no navegador | Topo e menu `#303663`, botões e item selecionado `#4B57B5`, destaque `#EEF0FA`; verde só em receitas, vermelho só em despesas e alertas |
| A02 | Contraste de textos sobre as cores | Pelo menos 4,5 para 1; receita e despesa também têm sinal ou rótulo, não só cor |
| B01 | Fonte | Inter servida pelo app, nenhum pedido a site externo; valores extranegrito e maiores que os rótulos |
| C01 | Navegação em 390 px | Barra inferior com os 5 itens e botão +; "Mais" leva a todas as outras telas; não cobre conteúdo nem botões |
| C02 | Navegação em 1280 px | Menu lateral agrupado; item atual marcado; uso por teclado |
| D01 | Início em 390 × 844 e 1280 × 800 | Comparar com a imagem; essencial sem rolar (VIS-12 continua valendo), com valores completos, com centavos |
| D02 | Valores muito grandes, negativos, nomes longos, conta vazia | Nada cortado nem sobreposto; sem rolagem horizontal |
| D03 | Trocar de mês pelas setas e ir a um mês distante | Funciona em toda a lista de meses |
| D04 | Rosca, círculos com inicial, barras de metas | Batem com os valores do servidor; há texto equivalente |
| D05 | Todas as abas, login, cadastro, termos e privacidade | Mesmo visual |
| E01 | Roteiros das entregas 2 a 7 | Mesmos valores e ações |
| E02 | Testes antigos e `bash scripts/verificar.sh` duas vezes | Nenhum removido ou afrouxado; código 0 |
| E03 | Manual | Nomes de menus e botões batem com as telas |
