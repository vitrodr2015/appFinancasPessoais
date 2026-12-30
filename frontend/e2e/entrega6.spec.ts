import type { Page } from '@playwright/test'
import { abrir, abrirTela, criarConta, expect, SAUDACAO, semRolagemHorizontal, test } from './apoio'

/** As datas são relativas a hoje, no fuso do app, para o teste valer em qualquer dia. */
const hoje = () => new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo' }).format(new Date())

function mesAnterior(mes: string) {
  const [ano, m] = mes.split('-').map(Number)
  return m === 1 ? `${ano - 1}-12` : `${ano}-${String(m - 1).padStart(2, '0')}`
}

const br = (data: string) => data.split('-').reverse().join('/')

const reais = (texto: string) => new RegExp(`R\\$\\s${texto.replaceAll('.', '\\.')}`)

const regiao = (page: Page, nome: string) => page.getByRole('region', { name: nome, exact: true })

const linha = (bloco: ReturnType<Page['locator']>, rotulo: string) =>
  bloco.locator('.linha').filter({ has: bloco.page().getByText(rotulo, { exact: true }) })

async function lancar(page: Page, descricao: string, data: string, categoria: string, valor: string) {
  await abrir(page, 'Novo lançamento')
  await page.getByLabel('Data', { exact: true }).fill(data)
  await page.getByLabel('Descrição', { exact: true }).fill(descricao)
  await page.getByLabel('Categoria', { exact: true }).selectOption(categoria)
  await page.getByLabel('Forma de pagamento', { exact: true }).selectOption('Pix')
  await page.getByLabel('Valor (R$)', { exact: true }).fill(valor)
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByText(`"${descricao}" foi salvo`)).toBeVisible()
}

test('termos, privacidade e ajuda', async ({ page }) => {
  await page.goto('/criar-conta')
  await page.getByRole('link', { name: 'Termos de uso' }).click()
  await expect(page.getByRole('heading', { name: 'Termos de uso', level: 1 })).toBeVisible()
  await semRolagemHorizontal(page)
  await page.getByRole('link', { name: 'Política de privacidade' }).click()
  await expect(page.getByRole('heading', { name: 'Política de privacidade', level: 1 })).toBeVisible()
  await semRolagemHorizontal(page)

  // abrem direto pelo endereço, sem sessão
  await page.goto('/privacidade')
  await expect(page.getByRole('heading', { name: 'Política de privacidade', level: 1 })).toBeVisible()
  await page.goto('/termos')
  await expect(page.getByRole('link', { name: 'Criar conta' })).toBeVisible()

  await criarConta(page, 'Irene')
  await abrirTela(page, 'Ajuda')
  await expect(page.getByRole('heading', { name: 'Primeiros passos' })).toBeVisible()
  await semRolagemHorizontal(page)
  await page.getByRole('link', { name: 'Termos de uso' }).click()
  await page.getByRole('link', { name: 'Voltar ao app' }).click()
  await expect(page.getByRole('heading', { name: SAUDACAO, level: 1 })).toBeVisible()
})

test('primeiro uso e dados de exemplo', async ({ page }) => {
  await criarConta(page, 'Joana')
  await abrirTela(page, 'Visão geral')
  const primeiros = regiao(page, 'Primeiros passos')
  await expect(primeiros).toBeVisible()
  await semRolagemHorizontal(page)

  await page.getByRole('button', { name: 'Adicionar dados de exemplo' }).click()
  await expect(regiao(page, 'Há dados de exemplo')).toBeVisible()
  await expect(page.getByRole('button', { name: 'Adicionar dados de exemplo' })).toBeHidden()
  for (const nome of ['Receitas', 'Despesas', 'Saldo após a reserva', 'Reserva do mês']) {
    await expect(regiao(page, nome).locator('.numero')).toHaveText(reais('0,00'))
  }
  await abrir(page, 'Resumo e recentes')
  await expect(page.getByText('Exemplo', { exact: true }).first()).toBeVisible()
  await abrir(page, 'Dívida parcelada')
  await expect(regiao(page, 'Dívida parcelada')).toContainText('Nenhum parcelamento.')
  await abrir(page, 'Despesas por categoria')
  await expect(regiao(page, 'Despesas por categoria')).toContainText('Sem despesas neste mês.')
  await semRolagemHorizontal(page)

  // nas listas: marcados, sem ações e fora das escolhas
  for (const tela of ['Lançamentos', 'Fixos', 'Parcelamentos', 'Categorias', 'Formas de pagamento']) {
    await abrirTela(page, tela)
    await expect(page.getByText('Exemplo', { exact: true }).first()).toBeVisible()
    await expect(page.getByText('não entram em nenhuma conta')).toBeVisible()
    await expect(page.getByRole('button', { name: /^(Editar|Excluir|Desativar) / })).toHaveCount(0)
    await semRolagemHorizontal(page)
  }
  await abrirTela(page, 'Lançamentos')
  await expect(page.getByText('é preciso ter ao menos uma')).toBeVisible()

  await abrirTela(page, 'Visão geral')
  await page.getByRole('button', { name: 'Remover exemplos' }).click()
  await expect(regiao(page, 'Há dados de exemplo')).toBeHidden()
  await expect(page.getByText('Exemplo', { exact: true })).toHaveCount(0)
  await expect(primeiros).toBeVisible()
  await semRolagemHorizontal(page)
})

test('gráficos da visão geral e relatórios do ano', async ({ page }) => {
  await criarConta(page, 'Karina')
  const mes = hoje().slice(0, 7)
  const anterior = mesAnterior(mes)
  const longa = `Moradia ${'muitolongo'.repeat(4)}`

  for (const [nome, tipo] of [
    [longa, 'Despesa'],
    ['Salário', 'Receita'],
    ['Guardei', 'Guardar'],
  ] as const) {
    await abrir(page, 'Nova categoria')
    await page.getByLabel('Nome', { exact: true }).fill(nome)
    await page.getByLabel('Tipo', { exact: true }).selectOption(tipo)
    await page.getByRole('button', { name: 'Adicionar' }).click()
    await expect(page.getByRole('button', { name: `Editar ${nome}` })).toBeVisible()
  }
  await abrirTela(page, 'Formas de pagamento')
  await abrir(page, 'Nova forma de pagamento')
  await page.getByLabel('Nome', { exact: true }).fill('Pix')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByRole('button', { name: 'Editar Pix' })).toBeVisible()

  await abrirTela(page, 'Lançamentos')
  await lancar(page, 'Antes', `${anterior}-01`, 'Salário (Receita)', '4000')
  await lancar(page, 'Pagamento', hoje(), 'Salário (Receita)', '5000')
  await lancar(page, 'Contas', hoje(), `${longa} (Despesa)`, '1234,56')
  await lancar(page, 'Sobra', hoje(), 'Guardei (Guardar)', '400')

  await abrirTela(page, 'Visão geral')
  await expect(regiao(page, 'Primeiros passos')).toBeHidden()
  await expect(regiao(page, 'Receitas')).toContainText(new RegExp(`Contra ${br(anterior)}: \\+R\\$\\s1\\.000,00 \\(\\+25,0%\\)`))
  await expect(regiao(page, 'Despesas')).toContainText('(—)')
  await abrir(page, '12 meses')
  await abrir(page, 'Despesas por categoria')
  await abrir(page, 'Metas e reserva')
  await abrir(page, 'Fixos e variáveis')
  const historico = regiao(page, 'Receitas e despesas em 12 meses')
  await expect(historico.getByRole('listitem')).toHaveCount(12)
  await expect(historico.getByRole('listitem').last()).toContainText(reais('5.000,00'))
  await expect(regiao(page, 'Despesas por categoria')).toContainText('(100,0%)')
  await expect(linha(regiao(page, 'Meta de gastos'), 'Realizado')).toContainText(reais('1.234,56'))
  await expect(linha(regiao(page, 'Reserva de emergência'), 'Guardado')).toContainText(reais('400,00'))
  await expect(regiao(page, 'Metas por categoria')).toContainText(longa)
  await expect(regiao(page, 'Fixos e variáveis: meta e realizado')).toContainText('Gastos fixos')
  await semRolagemHorizontal(page)

  await abrirTela(page, 'Relatórios')
  await expect(page.getByLabel('Ano', { exact: true })).toHaveValue(mes.slice(0, 4))
  const total = regiao(page, `Total de ${mes.slice(0, 4)}`)
  // em janeiro, o mês anterior é do outro ano
  const viraOAno = anterior.slice(0, 4) !== mes.slice(0, 4)
  await expect(linha(total, 'Receitas')).toContainText(reais(viraOAno ? '5.000,00' : '9.000,00'))
  await expect(linha(total, 'Despesas')).toContainText(reais('1.234,56'))
  await expect(linha(total, 'Saldo da reserva')).toContainText(reais('400,00'))
  await abrir(page, 'Valores mês a mês')
  await abrir(page, 'Saldo da reserva')
  await abrir(page, 'Despesas por categoria')
  await abrir(page, 'Fixos e variáveis')
  const doMes = regiao(page, 'Mês a mês').getByRole('listitem').filter({ hasText: br(mes) })
  await expect(linha(doMes, 'Percentual poupado')).toContainText('8,0%')
  await expect(regiao(page, 'Mês a mês').getByRole('listitem')).toHaveCount(12)
  await expect(regiao(page, 'Gráfico de receitas e despesas').getByRole('listitem')).toHaveCount(12)
  await expect(regiao(page, 'Gráfico do saldo da reserva').getByRole('listitem')).toHaveCount(12)
  await expect(regiao(page, 'Despesas por categoria no ano')).toContainText(longa)
  await expect(regiao(page, 'Gastos variáveis no ano')).toContainText(reais('1.234,56'))
  await semRolagemHorizontal(page)

  // um ano sem nada
  const outro = String(Number(mes.slice(0, 4)) + 2)
  await page.getByLabel('Ano', { exact: true }).selectOption(outro)
  await expect(page.getByText(`Nada registrado em ${outro}.`)).toBeVisible()

  // carregando e falha
  await abrirTela(page, 'Ajuda')
  let soltar = () => {}
  const preso = new Promise<void>((resolver) => (soltar = resolver))
  await page.route('**/api/v1/relatorios**', async (rota) => {
    await preso
    await rota.abort()
  })
  await abrirTela(page, 'Relatórios')
  await expect(page.getByText('Carregando...')).toBeVisible()
  soltar()
  await expect(page.getByRole('alert')).toContainText('Não foi possível falar com o servidor')
  await semRolagemHorizontal(page)
  await page.unroute('**/api/v1/relatorios**')
  await page.getByRole('button', { name: 'Tentar de novo' }).click()
  await expect(regiao(page, `Total de ${mes.slice(0, 4)}`)).toBeVisible()
})
