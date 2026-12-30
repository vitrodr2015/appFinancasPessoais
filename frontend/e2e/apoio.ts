import { expect, test as base, type Page } from '@playwright/test'

export { expect }

export const SENHA = 'senha-boa-123'

// Falha o teste se a tela lançar erro ou escrever no console algo que não seja uma resposta 4xx/5xx esperada.
export const test = base.extend<{ consoleLimpo: void }>({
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

export async function semRolagemHorizontal(page: Page) {
  const sobra = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)
  expect(sobra, `rolagem horizontal em ${page.url()}`).toBeLessThanOrEqual(0)
}

/** A tela inicial aparece no menu como "Início" e cumprimenta a pessoa pelo nome (VIS-16 e VIS-17). */
export const SAUDACAO = /^Olá, /
const noMenu = (link: string) => (link === 'Visão geral' ? 'Início' : link)

const menuPrincipal = (page: Page) => page.getByRole('navigation', { name: 'Principal' })

/** No celular, o que não está na barra inferior fica atrás de "Mais". */
async function abrirMais(page: Page) {
  const mais = menuPrincipal(page).getByRole('button', { name: 'Mais', exact: true })
  if ((await mais.isVisible()) && (await mais.getAttribute('aria-expanded')) !== 'true') await mais.click()
}

/** Segue o link do menu: lateral no computador, barra inferior no celular. */
export async function seguirLink(page: Page, link: string) {
  await expect(menuPrincipal(page)).toBeVisible()
  const destino = menuPrincipal(page).getByRole('link', { name: noMenu(link), exact: true })
  if (!(await destino.isVisible())) await abrirMais(page)
  await destino.click()
}

export async function sair(page: Page) {
  await expect(menuPrincipal(page)).toBeVisible()
  await abrirMais(page)
  await page.getByRole('button', { name: 'Sair' }).click()
}

/** O botão que abre um trecho: o nome dele, ou "Ver mais" dele nos cartões da tela inicial. */
export function botaoDeDetalhe(page: Page, botao: string) {
  const nome = botao.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  return page.getByRole('button', { name: new RegExp(`^(Ver (mais|menos): )?${nome}$`) })
}

/** Abre o trecho fechado atrás do botão; se já estiver aberto, deixa como está. */
export async function abrir(page: Page, botao: string) {
  const gaveta = botaoDeDetalhe(page, botao)
  if ((await gaveta.getAttribute('aria-expanded')) !== 'true') await gaveta.click()
  await expect(gaveta).toHaveAttribute('aria-expanded', 'true')
}

/** Segue o link do menu e só volta com a tela nova na frente: campos como "Nome" existem em mais de uma. */
export async function abrirTela(page: Page, link: string, titulo = link) {
  await seguirLink(page, link)
  const nome = titulo === 'Visão geral' ? SAUDACAO : titulo
  await expect(page.getByRole('heading', { name: nome, exact: true, level: 1 })).toBeVisible()
}

/** Cria a conta pela tela. Ela vem com as categorias e formas prontas (CAD-09) e abre na visão do mês. */
export async function criarContaComProntos(page: Page, nome: string) {
  const email = emailNovo()
  await page.goto('/criar-conta')
  await page.getByLabel('Nome').fill(nome)
  await page.getByLabel('E-mail').fill(email)
  await page.getByLabel('Senha').fill(SENHA)
  await page.getByRole('button', { name: 'Criar conta' }).click()
  await expect(page.getByRole('heading', { name: SAUDACAO, level: 1 })).toBeVisible()
  return email
}

/** Chama a API como o usuário que está na tela, para preparar dados sem passar pelos formulários. */
export async function api(page: Page, metodo: 'GET' | 'POST' | 'PUT' | 'DELETE', caminho: string, corpo?: unknown) {
  const token = await page.evaluate(() => JSON.parse(localStorage.getItem('financas.sessao')!).token as string)
  const resposta = await page.request.fetch(`/api/v1${caminho}`, {
    method: metodo,
    headers: { Authorization: `Bearer ${token}` },
    data: corpo,
  })
  expect(resposta.ok(), `${metodo} ${caminho}: ${await resposta.text()}`).toBe(true)
  return resposta.status() === 204 ? undefined : resposta.json()
}

/** Conta sem categoria nem forma de pagamento, para o teste montar só o que precisa. Termina em Categorias. */
export async function criarConta(page: Page, nome: string) {
  const email = await criarContaComProntos(page, nome)
  for (const caminho of ['/categorias', '/formas-pagamento']) {
    for (const item of (await api(page, 'GET', caminho)) as { id: number }[]) {
      await api(page, 'DELETE', `${caminho}/${item.id}`)
    }
  }
  await abrirTela(page, 'Categorias')
  return email
}
