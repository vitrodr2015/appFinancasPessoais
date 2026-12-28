# Minhas finanças

Controle financeiro pessoal: site em React e API em Spring Boot com MySQL.
O que o app deve fazer está em [`docs/requisitos.md`](docs/requisitos.md).

Pronto até agora (entregas 1 e 2): criar conta, entrar, recuperar a senha, categorias, formas de pagamento,
configurações, exclusão da conta, lançamentos com totais por categoria e forma de pagamento, e a visão geral
do mês (receitas, despesas, saldo após a reserva, reserva do mês e lançamentos recentes).

Cartão e fatura ainda não existem: por enquanto, todo lançamento conta no mês da sua data.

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
| `GET`, `POST /formas-pagamento` | `{nome}` | `{id, nome, ativa}` |
| `GET`, `PUT`, `DELETE /formas-pagamento/{id}` | idem no `PUT` | |
| `PATCH /formas-pagamento/{id}/situacao` | `{ativa}` | |
| `GET`, `PUT /configuracoes` | `{limiteAtencao, anoInicial}` | `{limiteAtencao, anoInicial, meses: [{valor, rotulo}]}` |

| `GET /meses` | | `{hoje, atual, meses: [{valor, rotulo}]}`: os 36 meses da configuração, mais o atual |
| `GET /lancamentos?mes=AAAA-MM` | | `{mes, lancamentos, porCategoria, porFormaPagamento}` |
| `POST /lancamentos` | `{data, descricao, categoriaId, formaPagamentoId, valor, observacao?}` | 201 lançamento |
| `GET`, `PUT`, `DELETE /lancamentos/{id}` | idem no `PUT` | `{id, data, descricao, categoriaId, categoria, formaPagamentoId, formaPagamento, tipo, valor, observacao}` |
| `GET /painel?mes=AAAA-MM` | | `{mes, receitas, despesas, guardado, retirado, reservaDoMes, saldo, quantidade, recentes}` (5 mais novos) |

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
