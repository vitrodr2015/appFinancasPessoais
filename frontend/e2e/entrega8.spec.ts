import type { Page } from '@playwright/test'
import { abrirTela, api, criarContaComProntos, expect, sair, SAUDACAO, semRolagemHorizontal, test } from './apoio'

const hoje = () => new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo' }).format(new Date())

const PRINCIPAL = 'rgb(48, 54, 99)'
const ACAO = 'rgb(75, 87, 181)'
const DESTAQUE = 'rgb(238, 240, 250)'

const celular = (page: Page) => page.viewportSize()!.width < 768
const menu = (page: Page) => page.getByRole('navigation', { name: 'Principal' })
const regiao = (page: Page, nome: string) => page.getByRole('region', { name: nome, exact: true })

type Cadastro = { id: number; nome: string }

/** Cinco categorias com despesa: o bastante para as cores da rosca darem a volta. */
async function mesComDespesas(page: Page) {
  const categorias = (await api(page, 'GET', '/categorias')) as Cadastro[]
  const id = (nome: string) => categorias.find((c) => c.nome === nome)!.id
  const pix = ((await api(page, 'GET', '/formas-pagamento')) as Cadastro[]).find((f) => f.nome === 'Pix')!.id
  const data = `${hoje().slice(0, 7)}-01`
  for (const [categoria, valor] of [
    ['Salário', '5000'],
    ['Moradia', '500'],
    ['Alimentação', '400'],
    ['Lazer', '300'],
    ['Transporte', '200'],
    ['Saúde', '100'],
  ]) {
    await api(page, 'POST', '/lancamentos', {
      data,
      descricao: categoria,
      categoriaId: id(categoria),
      formaPagamentoId: pix,
      valor,
    })
  }
  await page.reload()
}

test('cores, fonte do próprio app e valores em destaque', async ({ page, baseURL }) => {
  const deFora: string[] = []
  const fontes: string[] = []
  page.on('request', (r) => {
    if (!r.url().startsWith(baseURL!) && !r.url().startsWith('data:')) deFora.push(r.url())
    if (r.resourceType() === 'font') fontes.push(r.url())
  })
  await criarContaComProntos(page, 'Rute')
  await mesComDespesas(page)

  // VIS-14: topo (ou menu), botões, item selecionado, receitas e despesas
  if (celular(page)) {
    await expect(page.locator('.barra-do-mes')).toHaveCSS('background-color', PRINCIPAL)
    await expect(menu(page).getByRole('link', { name: 'Novo lançamento' })).toHaveCSS('background-color', ACAO)
    await expect(menu(page).getByRole('link', { name: 'Início' })).toHaveCSS('color', ACAO)
    await expect(menu(page).getByRole('link', { name: 'Início' })).toHaveCSS('background-color', DESTAQUE)
  } else {
    await expect(page.locator('.lateral')).toHaveCSS('background-color', PRINCIPAL)
    await expect(page.getByRole('link', { name: 'Novo lançamento' })).toHaveCSS('background-color', ACAO)
    await expect(menu(page).getByRole('link', { name: 'Início' })).toHaveCSS('background-color', ACAO)
  }
  await expect(regiao(page, 'Saldo após a reserva')).toHaveCSS('background-color', PRINCIPAL)
  await expect(regiao(page, 'Receitas').locator('.numero')).toHaveCSS('color', 'rgb(20, 122, 72)')
  await expect(regiao(page, 'Despesas').locator('.numero')).toHaveCSS('color', 'rgb(179, 38, 30)')

  // VIS-15
  await expect(page.locator('body')).toHaveCSS('font-family', /Inter Variable/)
  // a fonte carregou de verdade, e não só está pedida no estilo
  await expect
    .poll(() =>
      page.evaluate(() =>
        [...document.fonts].some((f) => f.family.includes('Inter Variable') && f.status === 'loaded'),
      ),
    )
    .toBe(true)
  expect(fontes.length).toBeGreaterThan(0)
  expect(deFora).toEqual([])
  for (const nome of ['Receitas', 'Despesas', 'Saldo após a reserva', 'Reserva do mês']) {
    const [rotulo, valor] = await regiao(page, nome).evaluate((secao) =>
      ['h2', '.numero'].map((alvo) => {
        const estilo = getComputedStyle(secao.querySelector(alvo)!)
        return { tamanho: parseFloat(estilo.fontSize), peso: Number(estilo.fontWeight) }
      }),
    )
    expect(valor.tamanho).toBeGreaterThan(rotulo.tamanho)
    expect(valor.peso).toBeGreaterThanOrEqual(800)
    expect(valor.peso).toBeGreaterThan(rotulo.peso)
  }
})

test('navegação: barra inferior com "Mais" no celular e menu lateral no computador', async ({ page }) => {
  await criarContaComProntos(page, 'Sara')
  const OUTRAS = [
    'Fixos',
    'Parcelamentos',
    'Conferência',
    'Categorias',
    'Formas de pagamento',
    'Configurações',
    'Minha conta',
    'Ajuda',
  ]

  if (!celular(page)) {
    for (const grupo of ['Planejamento', 'Cadastros', 'Conta']) {
      await expect(menu(page).getByRole('group', { name: grupo })).toBeVisible()
    }
    for (const tela of ['Lançamentos', 'Relatórios', 'Metas', ...OUTRAS]) {
      const link = menu(page).getByRole('link', { name: tela, exact: true })
      await link.press('Enter')
      await expect(page.getByRole('heading', { name: tela, exact: true, level: 1 })).toBeVisible()
      await expect(link).toHaveAttribute('aria-current', 'page')
      await expect(menu(page).locator('[aria-current]')).toHaveCount(1)
      await semRolagemHorizontal(page)
    }
    await sair(page)
    await expect(page.getByRole('heading', { name: 'Entrar' })).toBeVisible()
    return
  }

  const mais = menu(page).getByRole('button', { name: 'Mais', exact: true })
  for (const nome of ['Início', 'Lançamentos', 'Relatórios', 'Metas', 'Novo lançamento']) {
    await expect(menu(page).getByRole('link', { name: nome, exact: true })).toBeInViewport({ ratio: 1 })
  }
  await expect(menu(page).getByRole('link', { name: 'Fixos' })).toBeHidden()

  // pelo teclado: abre, fecha com Esc e o foco volta
  await mais.press('Enter')
  await expect(mais).toHaveAttribute('aria-expanded', 'true')
  await page.keyboard.press('Tab')
  await expect(menu(page).getByRole('link', { name: 'Fixos' })).toBeFocused()
  await page.keyboard.press('Escape')
  await expect(mais).toHaveAttribute('aria-expanded', 'false')
  await expect(mais).toBeFocused()

  for (const tela of OUTRAS) {
    await mais.click()
    await menu(page).getByRole('link', { name: tela, exact: true }).click()
    await expect(page.getByRole('heading', { name: tela, exact: true, level: 1 })).toBeVisible()
    await expect(mais).toHaveAttribute('aria-expanded', 'false')
    await expect(mais).toHaveAttribute('aria-current', 'true')
    await semRolagemHorizontal(page)

    // o fim da tela não fica atrás da barra
    await expect(page.getByText('Carregando...')).toHaveCount(0)
    await page.evaluate(() => window.scrollTo(0, document.documentElement.scrollHeight))
    const barra = (await menu(page).boundingBox())!
    const fim = await page.evaluate(() =>
      Math.max(
        ...[...document.querySelectorAll('main *')]
          .filter((e) => e.checkVisibility())
          .map((e) => e.getBoundingClientRect().bottom),
      ),
    )
    expect(fim, `fim de ${tela}`).toBeLessThanOrEqual(barra.y)
  }

  // o "+" abre o formulário, também para quem já está em Lançamentos
  await abrirTela(page, 'Lançamentos')
  await expect(page.getByLabel('Descrição', { exact: true })).toBeHidden()
  await menu(page).getByRole('link', { name: 'Novo lançamento' }).click()
  await expect(page.getByLabel('Descrição', { exact: true })).toBeVisible()

  await sair(page)
  await expect(page.getByRole('heading', { name: 'Entrar' })).toBeVisible()
})

test('mês pelas setas e pela lista, rosca e círculos com os valores do servidor', async ({ page }) => {
  await criarContaComProntos(page, 'Tais')
  await mesComDespesas(page)
  await expect(page.getByRole('heading', { name: SAUDACAO, level: 1 })).toHaveText('Olá, Tais')

  const mes = page.getByLabel('Mês', { exact: true })
  const atual = hoje().slice(0, 7)
  const meses = await mes.locator('option').evaluateAll((o) => o.map((e) => (e as HTMLOptionElement).value))
  await page.getByRole('button', { name: /^Próximo mês/ }).click()
  await expect(mes).toHaveValue(meses[meses.indexOf(atual) + 1])
  await page.getByRole('button', { name: /^Mês anterior/ }).click()
  await expect(mes).toHaveValue(atual)
  // o mês mais distante continua ao alcance, e nas pontas a seta para
  await mes.selectOption(meses.at(-1)!)
  await expect(page.getByRole('button', { name: /^Próximo mês/ })).toBeDisabled()
  await mes.selectOption(meses[0])
  await expect(page.getByRole('button', { name: /^Mês anterior/ })).toBeDisabled()
  await mes.selectOption(atual)

  // VIS-17: cada fatia tem o começo e o tamanho que o servidor mandou
  const painel = await api(page, 'GET', `/painel?mes=${atual}`)
  const despesas = painel.despesasPorCategoria as { inicio: string; fatia: string; categoria: string }[]
  const gastos = regiao(page, 'Gastos por categoria')
  await expect(gastos.getByRole('img', { name: /Rosca das despesas/ })).toBeVisible()
  const fatias = gastos.locator('circle.fatia')
  await expect(fatias).toHaveCount(5)
  for (const [i, despesa] of despesas.entries()) {
    await expect(fatias.nth(i)).toHaveAttribute('stroke-dasharray', `${despesa.fatia} 100`)
    await expect(fatias.nth(i)).toHaveAttribute('stroke-dashoffset', `-${despesa.inicio}`)
  }
  // o texto equivalente: as 3 maiores, uma a uma, e as demais somadas pelo servidor
  const linhas = gastos.getByRole('listitem')
  await expect(linhas).toHaveCount(4)
  await expect(linhas.first()).toContainText(/Moradia33,3% dos gastosR\$\s500,00/)
  await expect(linhas.first()).toHaveAttribute('data-inicial', 'M')
  await expect(linhas.last()).toContainText(/Demais categorias \(2\)20,0% dos gastosR\$\s300,00/)
  // na rosca, o que não tem linha própria usa um tom neutro só, diferente das 3 cores
  const classes = await fatias.evaluateAll((todas) => todas.map((f) => f.getAttribute('class')!.split(' ')[1]))
  expect(classes).toEqual(['tom-0', 'tom-1', 'tom-2', 'tom-demais', 'tom-demais'])

  const metas = regiao(page, 'Metas').getByRole('listitem')
  if (celular(page)) {
    // no celular, metas e últimos lançamentos começam recolhidos, e "Ver mais" abre o detalhe
    await expect(metas).toHaveCount(0)
    await expect(regiao(page, 'Últimos lançamentos').getByRole('listitem')).toHaveCount(0)
    await page.getByRole('button', { name: 'Ver mais: Metas e reserva' }).click()
    await expect(regiao(page, 'Metas por categoria')).toContainText('Moradia')
    await page.getByRole('button', { name: 'Ver mais: Resumo e recentes' }).click()
    await expect(regiao(page, 'Lançamentos recentes').getByRole('listitem')).toHaveCount(5)
  } else {
    // a amostra das metas vem na ordem de urgência do servidor, e não na do nome
    const destaque = painel.indicadores.emDestaque as { categoria: string }[]
    await expect(metas).toHaveCount(Math.min(4, destaque.length))
    for (const [i, c] of destaque.slice(0, 4).entries()) await expect(metas.nth(i)).toContainText(c.categoria)
    await expect(regiao(page, 'Últimos lançamentos').getByRole('listitem')).toHaveCount(5)
  }
  await semRolagemHorizontal(page)
})
