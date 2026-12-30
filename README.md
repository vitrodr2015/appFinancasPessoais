# Minhas finanças

Controle financeiro pessoal: site em React e API em Spring Boot com MySQL.
O que o app deve fazer está em [`docs/requisitos.md`](docs/requisitos.md).

As oito entregas da versão 1 estão prontas: criar conta, entrar, recuperar a senha, excluir a conta, categorias,
formas de pagamento, cartões, configurações, lançamentos, fixos, parcelamentos, metas, plano da reserva,
conferência, visão geral com gráficos e indicadores, relatórios anuais, dados de exemplo, manual, termos de uso e
política de privacidade.

## Conta nova e visão do mês

- A conta nova já vem com as categorias mais comuns e com "Dinheiro" e "Pix". São cadastros comuns: dá para editar,
  desativar e excluir, e o que for excluído não volta. Contas criadas antes não recebem nada.
- A tela Início (visão geral) é a de entrada e mostra em uma tela o mês, receitas, despesas, saldo, reserva, o atalho de
  novo lançamento e o que pede atenção. O resto abre pelos botões; nas outras telas, formulários, gráficos e
  detalhes também.
- **Primeiro uso** é a conta sem lançamento, fixo ou parcelamento próprio.

## Cartões e fatura

Em **Formas de pagamento**, marque "É um cartão de crédito" e informe os dias de fechamento e de vencimento (1 a
31). São no máximo 5 cartões, contando os desativados.

- Compra no dia do fechamento ou depois vai para o ciclo seguinte. Se o dia de vencimento é menor ou igual ao de
  fechamento, soma mais um mês. Dia que não existe no mês vale como o último.
- O lançamento em cartão conta no mês em que a fatura vence; fora do cartão, no mês da data.
- A fatura nunca é gravada: mudar os dias do cartão (ou transformar a forma em cartão, ou o contrário) recalcula
  todos os meses, inclusive os passados.
- O total da fatura soma só as despesas. Cartão desativado aparece apenas nos meses em que tem lançamento.

## Fixos e parcelamentos

- **Fixos**: receita ou despesa mensal, do mês de início até o de fim (opcional). Dia que não existe no mês vale
  como o último. Em cartão, cada ocorrência segue a regra da fatura e conta no mês do vencimento.
- **Parcelamentos**: só despesas, com o valor de cada parcela e de 1 a 60 parcelas. No cartão, a data é a da
  compra; nas outras formas, a do primeiro vencimento. "Já pagas" é uma quantidade: valem as primeiras. Vencida
  antes de hoje e não paga aparece como atrasada, e continua no mês do vencimento.
- **Trocar por lançamento**: um lançamento cuja descrição é o nome do fixo, ou "nome 7/12" no caso da parcela, e
  que conta no mesmo mês, fica no lugar dele. Maiúsculas, acentos e espaços extras são ignorados. Isso não marca a
  parcela como paga.
- Ocorrências, parcelas, saldo e dívida nunca são gravados: mudar o fixo, o contrato ou o cartão recalcula todos
  os meses, inclusive os passados.

## Metas e reserva

- **Renda**: soma das receitas fixas do mês; sem nenhuma, a renda informada no plano. Fixo ou parcela trocado por
  lançamento vale pelo valor do lançamento, aqui e em todas as contas abaixo.
- **A guardar**: um valor fixo ou um percentual (0 a 100). Em "reserva primeiro", o percentual é sobre a renda; em
  "contas primeiro", sobre a renda menos despesas fixas e parcelas do mês (nunca abaixo de zero).
- **Metas**: a renda menos o valor a guardar, dividida entre as categorias de despesa ativas pelo peso, fechando
  no centavo. Cada meta pode ser alterada no mês, sem redistribuir as outras, e voltar à sugerida. Só as
  alteradas são gravadas.
- **Meta da reserva**: meses desejados × média de despesa dos meses com gasto entre os 3 anteriores. Sem nenhum,
  aparece "—".
- **Guardado**: o "já guardado" mais tudo que foi guardado, menos o retirado, até o fim do mês consultado.
- **Estado da categoria**: Estourou acima de 100% da meta, Atenção acima do limite das Configurações, Dentro nos
  demais casos. Com meta zero: Estourou se houver gasto, "Sem meta" se não houver.

## Aparência e navegação

- No computador, menu lateral agrupado; no celular, barra inferior (Início, Lançamentos, Relatórios, Metas, Mais) com
  o botão "+" de novo lançamento.
- A fonte Inter vai no pacote do site (`@fontsource-variable/inter`, licença OFL em
  `frontend/public/licencas/Inter-OFL.txt`): nada é pedido a outro site.

## Visão geral, relatórios e exemplos

- **Relatórios em gráfico**: receitas e despesas do ano e o saldo da reserva em linhas; os valores de cada mês abrem
  por botão.
- **Visão geral**: variação de receitas e despesas contra o mês anterior (anterior zero: "—"), 12 meses até o
  escolhido, despesas por categoria, metas, reserva e fixos e variáveis, com os mesmos números da conferência.
- **Relatórios**: cada mês do ano e o total, que é a soma dos 12. Percentual poupado = (guardado − retirado) ÷
  receitas; sem receita, "—"; o do ano usa os totais. O saldo da reserva inclui os anos anteriores.
- **Dados de exemplo**: opcionais, criados pelo botão de primeiro uso. Ficam marcados, fora de todas as contas, não
  podem ser editados nem usados em registros reais e saem todos de uma vez.
- **Textos** (manual, termos e privacidade): em `frontend/src/paginas` (`Ajuda.tsx`, `Termos.tsx` e
  `Privacidade.tsx`). Termos e privacidade abrem sem login. **Antes de publicar, informe na política o responsável e
  o contato**, e revise os textos.

## Rodar no Windows

### 1. Instalar (uma vez só)

| Programa | Versão | Como conferir no PowerShell |
| --- | --- | --- |
| [Git para Windows](https://git-scm.com/download/win) (traz o Git Bash) | atual | `git --version` |
| Java JDK, por exemplo [Temurin](https://adoptium.net) | 21 | `java -version` |
| [Node.js](https://nodejs.org) | 24 LTS (ou 22.22.2 em diante) | `node -v` |
| [Docker Desktop](https://www.docker.com/products/docker-desktop/) | atual | `docker version` |

Não é preciso instalar o Maven: o projeto traz o `mvnw.cmd`.

### 2. Baixar e configurar (uma vez só)

No PowerShell:

```powershell
git clone <endereço do repositório> appFinancasPessoais
cd appFinancasPessoais
Copy-Item .env.example .env
```

Gere o segredo dos tokens:

```powershell
$b = New-Object byte[] 48
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b)
[Convert]::ToBase64String($b)
```

Abra o `.env` (`notepad .env`) e preencha:

- `APP_JWT_SEGREDO=` com o texto gerado acima;
- `MYSQL_SENHA=` com uma senha inventada, só com letras e números.

Não use `\` nem `$` nos valores do `.env`. O arquivo nunca vai para o Git.

### 3. Rodar

Deixe o Docker Desktop aberto. Na pasta do projeto:

```powershell
docker compose up -d --wait
```

Em um segundo terminal, o servidor (porta 8080):

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Em um terceiro terminal, o site:

```powershell
cd frontend
npm ci
npm run dev
```

Abra <http://localhost:5173> e crie sua conta. Os e-mails de recuperação de senha não saem do seu computador:
leia em <http://localhost:8025>.

Para parar: `Ctrl+C` nos dois terminais e `docker compose down` (os dados do banco continuam guardados).

Se trocar `MYSQL_SENHA` depois de o banco já existir, apague o banco local com `docker compose down -v`
(isso **apaga os dados**).

## Verificar tudo

Roda testes do backend, tipos, lint, testes e build do frontend e testes de tela, parando no primeiro erro.
Precisa do Docker aberto. Na primeira vez, instale o navegador dos testes de tela:

```powershell
cd frontend
npm ci
npx playwright install chromium
cd ..
```

Depois, no **Git Bash**, na pasta do projeto:

```bash
bash scripts/verificar.sh
```

Se já houver um Chromium instalado em outro lugar, informe o caminho na variável `CHROMIUM_CAMINHO`.
O script usa banco e e-mail descartáveis nas portas 13306, 11025 e 18025, e o app nas portas 18080 e 14173.

## Publicar

Informe os dados do provedor de e-mail em `SMTP_*` (com `SMTP_AUTH=true` e `SMTP_STARTTLS=true`, se ele pedir),
o endereço do site em `APP_URL` e sirva o site e a API por HTTPS, no mesmo endereço, com `/api` apontando para o
servidor. Antes de abrir o cadastro ao público, veja as pendências em [`docs/progresso.md`](docs/progresso.md).

## API

Base `/api/v1`. Fora as quatro rotas marcadas como abertas, todas pedem `Authorization: Bearer <token>`.

| Método e caminho | Corpo | Resposta |
| --- | --- | --- |
| `POST /auth/cadastro` (aberta) | `{nome, email, senha}` | 201 `{token, expiraEm, usuario}` |
| `POST /auth/entrar` (aberta) | `{email, senha}` | 200 `{token, expiraEm, usuario}` |
| `POST /auth/recuperar-senha` (aberta) | `{email}` | 202 `{mensagem}` |
| `POST /auth/redefinir-senha` (aberta) | `{codigo, novaSenha}` | 204 |
| `GET /auth/eu` | | `{id, nome, email}` |
| `DELETE /auth/conta` | `{senha}` | 204 |
| `GET`, `POST /categorias` | `{nome, tipo, natureza, peso?}` | `{id, nome, tipo, natureza, peso, ativa}` |
| `GET`, `PUT`, `DELETE /categorias/{id}` | idem no `PUT` | |
| `PATCH /categorias/{id}/situacao` | `{ativa}` | |
| `GET`, `POST /formas-pagamento` | `{nome, cartao?, diaFechamento?, diaVencimento?}` | `{id, nome, ativa, cartao, diaFechamento, diaVencimento}` |
| `GET`, `PUT`, `DELETE /formas-pagamento/{id}` | idem no `PUT` | |
| `PATCH /formas-pagamento/{id}/situacao` | `{ativa}` | |
| `GET`, `PUT /configuracoes` | `{limiteAtencao, anoInicial}` | `{limiteAtencao, anoInicial, meses: [{valor, rotulo}]}` |
| `GET /meses` | | `{hoje, atual, meses: [{valor, rotulo}]}`: os 36 meses da configuração, mais o atual |
| `GET /lancamentos?mes=AAAA-MM` | | `{mes, lancamentos, automaticos, porCategoria, porFormaPagamento}` do que **conta** no mês; os totais incluem os automáticos |
| `POST /lancamentos` | `{data, descricao, categoriaId, formaPagamentoId, valor, observacao?}` | 201 lançamento |
| `GET`, `PUT`, `DELETE /lancamentos/{id}` | idem no `PUT` | `{id, data, descricao, categoriaId, categoria, formaPagamentoId, formaPagamento, tipo, valor, observacao, faturaVenceEm, contaEm}` |
| `GET /painel?mes=AAAA-MM` | | `{mes, receitas, despesas, guardado, retirado, reservaDoMes, saldo, quantidade, recentes, automaticos, faturas, divida, variacao, historico, despesasPorCategoria, demaisDespesas, indicadores, natureza, primeiroUso, temExemplos, atencao}` (`quantidade` e `recentes`, 5 mais novos, só de lançamentos; `atencao`: `{faturas, categorias, atrasadas}`, já filtradas e em ordem; `faturas`: `{formaPagamentoId, cartao, venceEm, total}`) |
| `GET /relatorios?ano=AAAA` | | `{ano, meses, total, categorias, natureza}`; sem `ano`, o atual |
| `POST`, `DELETE /exemplos` | | 204; cria os exemplos (sem duplicar) e remove todos |
| `GET`, `PUT /plano-reserva` | `{rendaInformada, tipoAporte, modo, aporte, jaGuardado, mesesDesejados}` | idem; zerado (e 6 meses) antes do primeiro `PUT` |
| `GET /metas?mes=AAAA-MM` | | `{mes, renda, rendaDasReceitasFixas, aporte, disponivel, total, parcelas, categorias: [{categoriaId, categoria, ativa, peso, sugerida, meta, editada}]}` |
| `PUT /metas` | `{categoriaId, mes, valor}` | o mesmo do `GET /metas` |
| `DELETE /metas?categoriaId=&mes=AAAA-MM` | | 204; volta à sugerida |
| `GET /metas/ano?ano=AAAA` | | `{ano, meses: [{mes, renda, aporte, metas, parcelas}], total}` |
| `GET /conferencia?mes=AAAA-MM` | | `{mes, fechamento, categorias, reserva, natureza}` |
| `GET /fixos?mes=AAAA-MM` | | `{mes, fixos}`; cada um com `noMes: {situacao, data, faturaVenceEm, contaEm}` |
| `POST /fixos` | `{nome, categoriaId, formaPagamentoId, valor, dia, inicio, fim?}` | 201 fixo |
| `GET`, `PUT`, `DELETE /fixos/{id}` | idem no `PUT` | |
| `GET`, `POST /parcelamentos` | `{nome, categoriaId, formaPagamentoId, valorParcela, quantidade, data, jaPagas}` | contrato com `vencidas, atrasadas, restantes, saldo, quitacao, proxima, parcelas` |
| `GET`, `PUT`, `DELETE /parcelamentos/{id}` | idem no `PUT` | |

`tipoAporte`: `VALOR_FIXO` ou `PERCENTUAL`. `modo`: `RESERVA_PRIMEIRO` ou `CONTAS_PRIMEIRO`. Os valores do plano
e das metas aceitam zero. Na conferência: `fechamento.situacao` é `FECHA`, `SOBRA` ou `PASSA`, com `mensagem`;
`categorias[].estado` é `DENTRO`, `ATENCAO`, `ESTOUROU` ou `SEM_META`; `media`, `percentual`, `falta`, `previsao`
(`AAAA-MM`) e afins vêm `null` quando não dá para calcular.

`inicio` e `fim` são `AAAA-MM`. `situacao` (da ocorrência gerada no mês consultado): `CONTA`, `TROCADO`,
`FATURA_SEGUINTE` ou `FORA_DO_PERIODO`. `automaticos`: `{origem (FIXO ou PARCELA), origemId, descricao, data,
categoria, formaPagamento, tipo, valor, faturaVenceEm, contaEm, atrasada}`. `divida` é sempre a partir de hoje:
`{contratos, parcelasRestantes, atrasadas, saldo, quitacao, meses}`, com os 12 meses a partir do atual.

Os dias do cartão são inteiros, obrigatórios com `cartao: true` e ignorados com `false`. No `PUT`, sem o campo
`cartao` o cadastro do cartão não muda. O sexto cartão é recusado (409). `contaEm` é `AAAA-MM` e
`faturaVenceEm` é `null` fora do cartão.

Nos gráficos, os campos `barra...` são o comprimento de cada barra, de 0 a 100, já calculado pelo servidor. Na rosca,
`despesasPorCategoria[].inicio` e `fatia` dizem onde começa e quanto ocupa cada categoria, também de 0 a 100; na
conferência, `categorias[].barra` é o realizado contra a meta. `demaisDespesas` (`{quantidade, total, percentual}`
ou `null`) soma o que passa das 3 maiores, e `indicadores.emDestaque` traz as metas da mais urgente para a menos.
Categorias, formas, lançamentos, fixos, parcelamentos e automáticos trazem `exemplo: true` quando são de
demonstração; alterar um deles dá 409, e usá-lo em um registro, 400.

Sem `mes`, vale o mês atual do servidor. `data` é `AAAA-MM-DD`, com o ano de 2000 a 2102. O `tipo` não é
enviado: vem da categoria. Os valores em dinheiro voltam como texto (`"1234.56"`), para nenhum cliente perder
centavos; no envio valem texto ou número, maior que zero, com no máximo 2 casas e até `9999999999999.99`.
O tipo de uma categoria já usada não pode mudar (409).

`tipo`: `DESPESA`, `RECEITA`, `GUARDAR` ou `RETIRAR`. `natureza`: `FIXA` ou `VARIAVEL`.

Erros: `{"mensagem": "...", "campos": {"nome": "..."}}`, com 400 (dado inválido), 401 (sem acesso),
404 (não existe ou é de outro usuário) e 409 (nome repetido ou registro em uso).

## Para quem desenvolve

Todo módulo novo que grave dados de usuário precisa de uma tabela com `usuario_id`, implementar
`DadosDoUsuario` (para a exclusão da conta) e entrar em `ExclusaoDeContaTest`, que falha se faltar.
Tabelas que usam categoria ou forma de pagamento devem ter chave estrangeira sem `ON DELETE CASCADE`,
o que mantém o bloqueio de exclusão (CAD-08).

O que conta em um mês (lançamentos, fixos e parcelas, já sem os trocados) é montado só em
`mes/MontadorDoMes`; quem precisar de totais do mês deve partir dele. Os "compromissos" do mês (fixos e parcelas
pelo valor que de fato conta) também saem de lá, e renda, valor a guardar e metas, de `meta/OrcamentoService`.

Registro de exemplo (`exemplo = TRUE`) só entra em listas. Consulta nova que faça contas precisa deixá-lo de fora.
