import type { Page } from '@playwright/test'
import { abrir, abrirTela, criarConta, expect, semRolagemHorizontal, test } from './apoio'

/** Os meses da compra são relativos a hoje, no fuso do app, para o teste valer em qualquer data. */
const hoje = () => new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo' }).format(new Date())

function somarMeses(mes: string, quantos: number) {
  const [ano, m] = mes.split('-').map(Number)
  const total = ano * 12 + (m - 1) + quantos
  return `${Math.floor(total / 12)}-${String((total % 12) + 1).padStart(2, '0')}`
}

const br = (data: string) => data.split('-').reverse().join('/')

const reais = (texto: string) => new RegExp(`R\\$\\s${texto.replaceAll('.', '\\.')}`)

async function criarCartao(page: Page, nome: string, fechamento: string, vencimento: string) {
  await abrir(page, 'Nova forma de pagamento')
  await page.getByLabel('Nome', { exact: true }).fill(nome)
  await page.getByLabel('É um cartão de crédito').check()
  await page.getByLabel('Dia do fechamento').fill(fechamento)
  await page.getByLabel('Dia do vencimento').fill(vencimento)
  await page.getByRole('button', { name: 'Adicionar' }).click()
}

test('cartões, faturas e o mês em que a compra conta', async ({ page }) => {
  await criarConta(page, 'Fabio')
  const mes = hoje().slice(0, 7)
  const seguinte = somarMeses(mes, 1)

  await abrirTela(page, 'Visão geral')
  await abrir(page, 'Faturas do mês')
  await expect(page.getByRole('region', { name: 'Faturas do mês' })).toContainText('Nenhum cartão.')

  await abrirTela(page, 'Categorias')
  await abrir(page, 'Nova categoria')
  await page.getByLabel('Nome', { exact: true }).fill('Mercado')
  await page.getByRole('button', { name: 'Adicionar' }).click()

  await abrirTela(page, 'Formas de pagamento')
  await criarCartao(page, 'Cartão sem dias', '', '32')
  await expect(page.getByLabel('Dia do fechamento')).toHaveAccessibleDescription(/Informe o dia do fechamento/)
  await expect(page.getByLabel('Dia do vencimento')).toHaveAccessibleDescription(/Informe o dia do vencimento/)
  await semRolagemHorizontal(page)
  await page.getByLabel('É um cartão de crédito').uncheck()
  await expect(page.getByLabel('Dia do fechamento')).toBeHidden()

  // fecha no dia 1 e vence no dia 10: toda compra vence no mês seguinte
  await criarCartao(page, 'Azul', '1', '10')
  await expect(page.getByText('Cartão · fecha dia 1 · vence dia 10')).toBeVisible()
  for (const n of [2, 3, 4, 5]) {
    await criarCartao(page, `Cartão ${'muitolongo'.repeat(3)} ${n}`, '31', '31')
    await expect(page.getByRole('button', { name: new RegExp(`^Editar Cartão muito.* ${n}$`) })).toBeVisible()
  }
  await criarCartao(page, 'Sexto', '5', '12')
  await expect(page.getByLabel('É um cartão de crédito')).toHaveAccessibleDescription(/já tem 5 cartões/)
  await semRolagemHorizontal(page)

  await abrirTela(page, 'Lançamentos')
  await abrir(page, 'Novo lançamento')
  await page.getByLabel('Descrição', { exact: true }).fill('Feira no cartão')
  await page.getByLabel('Categoria', { exact: true }).selectOption('Mercado (Despesa)')
  await page.getByLabel('Forma de pagamento', { exact: true }).selectOption('Azul')
  await expect(page.getByLabel('Forma de pagamento', { exact: true })).toHaveAccessibleDescription(
    'Cartão que fecha dia 1 e vence dia 10.',
  )
  await page.getByLabel('Valor (R$)', { exact: true }).fill('1.234,56')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByRole('status').filter({ hasText: 'foi salvo' })).toHaveText(
    `"Feira no cartão" foi salvo na fatura que vence em ${br(`${seguinte}-10`)} e conta em ${br(seguinte)}. Escolha esse mês para vê-lo.`,
  )
  await expect(page.getByText('Nenhum lançamento neste mês.')).toBeVisible()
  await semRolagemHorizontal(page)

  await page.getByLabel('Mês', { exact: true }).selectOption(seguinte)
  const item = page.getByRole('listitem').filter({ hasText: 'Feira no cartão' })
  await expect(item).toContainText(br(hoje()))
  await expect(item).toContainText(`Fatura que vence em ${br(`${seguinte}-10`)}: entra em ${br(seguinte)}`)
  await abrir(page, 'Totais do mês')
  await expect(page.getByRole('region', { name: 'Totais por forma de pagamento' })).toContainText('Azul (cartão)')
  await semRolagemHorizontal(page)

  await abrirTela(page, 'Visão geral')
  await abrir(page, 'Faturas do mês')
  const faturas = page.getByRole('region', { name: 'Faturas do mês' })
  await expect(faturas.locator('.linha').filter({ hasText: 'Azul' })).toContainText(reais('1.234,56'))
  await expect(faturas.locator('.linha').filter({ hasText: 'Azul' })).toContainText(`vence em ${br(`${seguinte}-10`)}`)
  await expect(faturas.locator('.linha')).toHaveCount(5)
  await expect(faturas.locator('.linha').filter({ hasText: /muito.* 2/ })).toContainText(reais('0,00'))
  await expect(page.getByRole('region', { name: 'Despesas', exact: true })).toContainText(reais('1.234,56'))
  await semRolagemHorizontal(page)
})
