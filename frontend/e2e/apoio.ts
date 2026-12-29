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

/** Segue o link do menu e só volta com a tela nova na frente: campos como "Nome" existem em mais de uma. */
export async function abrirTela(page: Page, link: string, titulo = link) {
  await page.getByRole('navigation', { name: 'Principal' }).getByRole('link', { name: link, exact: true }).click()
  await expect(page.getByRole('heading', { name: titulo, exact: true, level: 1 })).toBeVisible()
}

export async function criarConta(page: Page, nome: string) {
  const email = emailNovo()
  await page.goto('/criar-conta')
  await page.getByLabel('Nome').fill(nome)
  await page.getByLabel('E-mail').fill(email)
  await page.getByLabel('Senha').fill(SENHA)
  await page.getByRole('button', { name: 'Criar conta' }).click()
  await expect(page.getByRole('heading', { name: 'Categorias' })).toBeVisible()
  return email
}
