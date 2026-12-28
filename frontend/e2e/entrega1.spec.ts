import { expect, test as base, type Page } from '@playwright/test'

const SENHA = 'senha-boa-123'
const EMAILS = `http://127.0.0.1:${process.env.MAILPIT_PORTA_WEB ?? '18025'}/api/v1`

// Falha o teste se a tela lançar erro ou escrever no console algo que não seja uma resposta 4xx/5xx esperada.
const test = base.extend<{ consoleLimpo: void }>({
  consoleLimpo: [
    async ({ page }, use) => {
      const erros: string[] = []
      page.on('pageerror', (e) => erros.push(e.message))
      page.on('console', (m) => {
        if (['error', 'warning'].includes(m.type()) && !m.text().startsWith('Failed to load resource')) {
          erros.push(m.text())
        }
      })
      await use()
      expect(erros).toEqual([])
    },
    { auto: true },
  ],
})

const emailNovo = () => `tela-${Date.now()}-${Math.floor(Math.random() * 1e6)}@exemplo.com`

async function semRolagemHorizontal(page: Page) {
  const sobra = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)
  expect(sobra, `rolagem horizontal em ${page.url()}`).toBeLessThanOrEqual(0)
}

async function criarConta(page: Page, nome: string) {
  const email = emailNovo()
  await page.goto('/criar-conta')
  await page.getByLabel('Nome').fill(nome)
  await page.getByLabel('E-mail').fill(email)
  await page.getByLabel('Senha').fill(SENHA)
  await page.getByRole('button', { name: 'Criar conta' }).click()
  await expect(page.getByRole('heading', { name: 'Categorias' })).toBeVisible()
  return email
}

async function entrar(page: Page, email: string, senha: string) {
  await page.getByLabel('E-mail').fill(email)
  await page.getByLabel('Senha').fill(senha)
  await page.getByRole('button', { name: 'Entrar' }).click()
}

test('cadastros de um usuário e isolamento do outro', async ({ page }) => {
  await page.goto('/categorias')
  await expect(page.getByRole('heading', { name: 'Entrar' })).toBeVisible()
  await semRolagemHorizontal(page)

  const email = await criarConta(page, 'Ana')
  await expect(page.getByText('Nada cadastrado ainda')).toBeVisible()

  // erro por campo
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByLabel('Nome')).toHaveAccessibleDescription('Informe o nome.')

  const nomeLongo = 'Supermercado'.repeat(5)
  await page.getByLabel('Nome').fill(nomeLongo)
  await page.getByLabel('Peso').fill('4')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByText('Despesa · Variável · Peso 4')).toBeVisible()
  await semRolagemHorizontal(page)

  await page.getByRole('button', { name: `Editar ${nomeLongo}` }).click()
  await page.getByLabel('Nome').fill('Água')
  await page.getByLabel('Natureza').selectOption('Fixa')
  await page.getByRole('button', { name: 'Salvar alterações' }).click()
  await expect(page.getByText('Despesa · Fixa · Peso 4')).toBeVisible()

  await page.getByLabel('Nome').fill(' agua ')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByRole('alert')).toContainText('já tem uma categoria')

  await page.getByRole('button', { name: 'Desativar Água' }).click()
  await expect(page.getByText('Inativa', { exact: true })).toBeVisible()
  await page.getByRole('button', { name: 'Reativar Água' }).click()
  await expect(page.getByText('Inativa', { exact: true })).toBeHidden()

  await page.getByRole('link', { name: 'Formas de pagamento' }).click()
  await page.getByLabel('Nome').fill('Pix')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByRole('button', { name: 'Editar Pix' })).toBeVisible()
  await page.getByLabel('Nome').fill('Dinheiro')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await page.getByRole('button', { name: 'Excluir Dinheiro' }).click()
  await page.getByRole('button', { name: 'Sim, excluir' }).click()
  await expect(page.getByText('"Dinheiro" foi excluída.')).toBeVisible()
  await expect(page.getByRole('button', { name: 'Editar Dinheiro' })).toBeHidden()
  await semRolagemHorizontal(page)

  await page.getByRole('link', { name: 'Configurações' }).click()
  await expect(page.getByLabel('Limite de atenção da meta (%)')).toHaveValue('85')
  // o ano é o do fuso do app, que na virada do ano difere do UTC
  const ano = new Intl.DateTimeFormat('en', { year: 'numeric', timeZone: 'America/Sao_Paulo' }).format(new Date())
  await expect(page.getByLabel('Ano inicial')).toHaveValue(ano)
  await page.getByLabel('Limite de atenção da meta (%)').fill('101')
  await page.getByRole('button', { name: 'Salvar' }).click()
  await expect(page.getByLabel('Limite de atenção da meta (%)')).toHaveAccessibleDescription(/de 1 a 100\./)
  await page.getByLabel('Limite de atenção da meta (%)').fill('70')
  await page.getByLabel('Ano inicial').fill('2030')
  await page.getByRole('button', { name: 'Salvar' }).click()
  await expect(page.getByText('Configurações salvas.')).toBeVisible()
  await page.reload()
  await expect(page.getByLabel('Limite de atenção da meta (%)')).toHaveValue('70')
  await expect(page.getByRole('listitem')).toHaveCount(36)
  await expect(page.getByRole('listitem').first()).toHaveText('janeiro de 2030')
  await expect(page.getByRole('listitem').last()).toHaveText('dezembro de 2032')
  await semRolagemHorizontal(page)

  await page.getByRole('button', { name: 'Sair' }).click()
  await criarConta(page, 'Bruno')
  await expect(page.getByText('Nada cadastrado ainda')).toBeVisible()
  await expect(page.getByText('Água')).toBeHidden()

  await page.getByRole('button', { name: 'Sair' }).click()
  await entrar(page, email, SENHA)
  await expect(page.getByRole('button', { name: 'Editar Água' })).toBeVisible()
})

test('recupera a senha pelo e-mail e exclui a conta', async ({ page, request }) => {
  const email = await criarConta(page, 'Carla')
  await page.getByRole('button', { name: 'Sair' }).click()

  await page.getByRole('link', { name: 'Esqueci minha senha' }).click()
  await page.getByLabel('E-mail da sua conta').fill(email)
  await page.getByRole('button', { name: 'Enviar link' }).click()
  await expect(page.getByRole('status')).toContainText('Se houver uma conta')
  await semRolagemHorizontal(page)

  let link = ''
  await expect(async () => {
    const busca = await (await request.get(`${EMAILS}/search?query=${encodeURIComponent(`to:"${email}"`)}`)).json()
    const mensagem = await (await request.get(`${EMAILS}/message/${busca.messages[0].ID}`)).json()
    link = mensagem.Text.match(/http\S+#codigo=[\w-]+/)[0]
  }).toPass()

  await page.goto(link)
  await page.getByLabel('Nova senha').fill('curta')
  await page.getByRole('button', { name: 'Salvar nova senha' }).click()
  await expect(page.getByLabel('Nova senha')).toHaveAccessibleDescription(/8 caracteres/)
  await semRolagemHorizontal(page)
  await page.getByLabel('Nova senha').fill('senha-nova-456')
  await page.getByRole('button', { name: 'Salvar nova senha' }).click()
  await expect(page.getByText('Senha trocada.')).toBeVisible()

  await page.goto(link)
  await page.getByLabel('Nova senha').fill('senha-nova-789')
  await page.getByRole('button', { name: 'Salvar nova senha' }).click()
  await expect(page.getByRole('alert')).toContainText('não vale mais')

  await page.getByRole('link', { name: 'Voltar para a entrada' }).click()
  await entrar(page, email, SENHA)
  await expect(page.getByRole('alert')).toContainText('E-mail ou senha incorretos.')
  await entrar(page, email, 'senha-nova-456')

  await page.getByRole('link', { name: 'Minha conta' }).click()
  await semRolagemHorizontal(page)
  await page.getByLabel('Sua senha').fill('errada-123')
  await page.getByRole('button', { name: 'Excluir minha conta' }).click()
  await page.getByRole('button', { name: 'Sim, apagar tudo' }).click()
  await expect(page.getByLabel('Sua senha')).toHaveAccessibleDescription(/Senha incorreta/)
  await page.getByLabel('Sua senha').fill('senha-nova-456')
  await page.getByRole('button', { name: 'Excluir minha conta' }).click()
  await page.getByRole('button', { name: 'Sim, apagar tudo' }).click()
  await expect(page.getByText('Sua conta e todos os seus dados foram excluídos.')).toBeVisible()
  await entrar(page, email, 'senha-nova-456')
  await expect(page.getByRole('alert')).toContainText('E-mail ou senha incorretos.')
})

test('avisa quando o servidor não responde', async ({ page }) => {
  await criarConta(page, 'Dani')
  await page.route('**/api/v1/**', (rota) => rota.abort())
  await page.getByRole('link', { name: 'Formas de pagamento' }).click()
  await expect(page.getByRole('alert')).toContainText('Não foi possível falar com o servidor')
  await page.unroute('**/api/v1/**')
  await page.getByRole('button', { name: 'Tentar de novo' }).click()
  await expect(page.getByText('Nada cadastrado ainda')).toBeVisible()
})
