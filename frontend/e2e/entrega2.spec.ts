import type { Page } from '@playwright/test'
import { criarConta, expect, semRolagemHorizontal, test } from './apoio'

/** Hoje no fuso do app, que na virada do mês difere do UTC. */
const hoje = () => new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo' }).format(new Date())

function proximoMes(data: string) {
  const [ano, mes] = data.split('-').map(Number)
  return mes === 12 ? `${ano + 1}-01` : `${ano}-${String(mes + 1).padStart(2, '0')}`
}

const reais = (texto: string) => new RegExp(`${texto.startsWith('-') ? '-' : ''}R\\$\\s${texto.replace('-', '').replaceAll('.', '\\.')}`)

const indicador = (page: Page, nome: string) => page.getByRole('region', { name: nome, exact: true })

async function cadastrar(page: Page, nome: string, tipo?: string) {
  await page.getByLabel('Nome', { exact: true }).fill(nome)
  if (tipo) await page.getByLabel('Tipo', { exact: true }).selectOption(tipo)
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByRole('button', { name: `Editar ${nome}` })).toBeVisible()
}

async function lancar(page: Page, descricao: string, categoria: string, valor: string) {
  await page.getByLabel('Descrição', { exact: true }).fill(descricao)
  await page.getByLabel('Categoria', { exact: true }).selectOption(categoria)
  await page.getByLabel('Forma de pagamento', { exact: true }).selectOption('Pix')
  await page.getByLabel('Valor (R$)', { exact: true }).fill(valor)
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByText(`"${descricao}" foi salvo.`)).toBeVisible()
}

test('lançamentos e resumo do mês', async ({ page }) => {
  await criarConta(page, 'Elisa')

  await page.getByRole('link', { name: 'Visão geral' }).click()
  await expect(page.getByLabel('Mês', { exact: true })).toHaveValue(hoje().slice(0, 7))
  for (const nome of ['Receitas', 'Despesas', 'Saldo após a reserva', 'Reserva do mês']) {
    await expect(indicador(page, nome)).toContainText(reais('0,00'))
  }
  await expect(page.getByText('Nenhum lançamento neste mês.')).toBeVisible()
  await semRolagemHorizontal(page)

  await page.getByRole('link', { name: 'Novo lançamento' }).click()
  await expect(page.getByText('é preciso ter ao menos uma')).toBeVisible()
  await semRolagemHorizontal(page)

  await page.getByRole('link', { name: 'Categorias', exact: true }).first().click()
  await cadastrar(page, 'Salário', 'Receita')
  await cadastrar(page, 'Mercado', 'Despesa')
  await cadastrar(page, 'Guardei', 'Guardar')
  await cadastrar(page, 'Saque', 'Retirar')
  await page.getByRole('link', { name: 'Formas de pagamento' }).click()
  await cadastrar(page, 'Pix')

  await page.getByRole('link', { name: 'Visão geral' }).click()
  await page.getByRole('link', { name: 'Novo lançamento' }).click()
  await expect(page.getByLabel('Data', { exact: true })).toBeFocused()
  await expect(page.getByLabel('Data', { exact: true })).toHaveValue(hoje())

  // avisos no próprio formulário
  await page.getByLabel('Data', { exact: true }).fill('')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByLabel('Data', { exact: true })).toHaveAccessibleDescription('Informe a data.')
  await expect(page.getByLabel('Descrição', { exact: true })).toHaveAccessibleDescription('Informe a descrição.')
  await expect(page.getByLabel('Categoria', { exact: true })).toHaveAccessibleDescription('Escolha a categoria.')
  await expect(page.getByLabel('Forma de pagamento', { exact: true })).toHaveAccessibleDescription('Escolha a forma de pagamento.')
  await expect(page.getByLabel('Valor (R$)', { exact: true })).toHaveAccessibleDescription(/Informe o valor\./)
  await semRolagemHorizontal(page)
  await page.getByLabel('Data', { exact: true }).fill(hoje())
  for (const [digitado, aviso] of [
    ['0', /maior que zero/],
    ['abc', /só com números/],
    ['10,005', /no máximo 2 casas/],
  ] as const) {
    await page.getByLabel('Valor (R$)', { exact: true }).fill(digitado)
    await page.getByRole('button', { name: 'Adicionar' }).click()
    await expect(page.getByLabel('Valor (R$)', { exact: true })).toHaveAccessibleDescription(aviso)
  }

  await lancar(page, 'Pagamento', 'Salário (Receita)', '5.000,00')
  await lancar(page, 'Feira', 'Mercado (Despesa)', '3200')
  await lancar(page, 'Poupança', 'Guardei (Guardar)', '500')
  await lancar(page, 'Resgate', 'Saque (Retirar)', '100.00')
  await expect(page.getByRole('region', { name: 'Totais por categoria' })).toContainText(reais('3.200,00'))
  await expect(page.getByRole('region', { name: 'Totais por forma de pagamento' })).toContainText(reais('5.000,00'))
  await semRolagemHorizontal(page)

  await page.getByRole('link', { name: 'Visão geral' }).click()
  await expect(indicador(page, 'Receitas')).toContainText(reais('5.000,00'))
  await expect(indicador(page, 'Despesas')).toContainText(reais('3.200,00'))
  await expect(indicador(page, 'Saldo após a reserva')).toContainText(reais('1.400,00'))
  await expect(indicador(page, 'Reserva do mês')).toContainText(reais('400,00'))
  await semRolagemHorizontal(page)

  // edição: valor exato, textos longos e mudança de mês
  const longa = 'Supermercado'.repeat(8)
  const seguinte = proximoMes(hoje())
  await page.getByRole('link', { name: 'Lançamentos', exact: true }).click()
  await page.getByRole('button', { name: /^Editar Feira/ }).click()
  await expect(page.getByLabel('Valor (R$)', { exact: true })).toHaveValue('3.200,00')
  await page.getByLabel('Descrição', { exact: true }).fill(longa)
  await page.getByLabel('Valor (R$)', { exact: true }).fill('9.999.999.999.999,99')
  await page.getByLabel('Observação (opcional)').fill('Compra do mês '.repeat(30))
  await page.getByRole('button', { name: 'Salvar alterações' }).click()
  await expect(page.getByRole('listitem').filter({ hasText: longa })).toContainText(reais('9.999.999.999.999,99'))
  await semRolagemHorizontal(page)
  await page.getByRole('link', { name: 'Visão geral' }).click()
  await expect(indicador(page, 'Saldo após a reserva')).toContainText('Valor negativo')
  await semRolagemHorizontal(page)

  await page.getByRole('link', { name: 'Lançamentos', exact: true }).click()
  await page.getByRole('button', { name: new RegExp(`^Editar ${longa}`) }).click()
  await page.getByLabel('Data', { exact: true }).fill(`${seguinte}-01`)
  await page.getByRole('button', { name: 'Salvar alterações' }).click()
  await expect(page.getByText(`foi salvo em ${seguinte.split('-').reverse().join('/')}`)).toBeVisible()
  await expect(page.getByRole('button', { name: new RegExp(`^Editar ${longa}`) })).toBeHidden()

  // o mês escolhido vale para as duas telas
  await page.getByLabel('Mês', { exact: true }).selectOption(seguinte)
  await expect(page.getByRole('button', { name: new RegExp(`^Editar ${longa}`) })).toBeVisible()
  await expect(page.getByLabel('Data', { exact: true })).toHaveValue('')
  await page.getByRole('link', { name: 'Visão geral' }).click()
  await expect(page.getByLabel('Mês', { exact: true })).toHaveValue(seguinte)
  await expect(indicador(page, 'Despesas')).toContainText(reais('9.999.999.999.999,99'))

  await page.getByRole('link', { name: 'Lançamentos', exact: true }).click()
  await page.getByRole('button', { name: new RegExp(`^Excluir ${longa}`) }).click()
  await page.getByRole('button', { name: 'Sim, excluir' }).click()
  await expect(page.getByText(`"${longa}" foi excluído.`)).toBeVisible()
  await expect(page.getByText('Nenhum lançamento neste mês.')).toBeVisible()

  // o tipo de uma categoria usada não muda
  await page.getByRole('link', { name: 'Categorias', exact: true }).click()
  await page.getByRole('button', { name: 'Editar Salário' }).click()
  await page.getByLabel('Tipo', { exact: true }).selectOption('Despesa')
  await page.getByRole('button', { name: 'Salvar alterações' }).click()
  await expect(page.getByLabel('Tipo', { exact: true })).toHaveAccessibleDescription(/o tipo não pode mudar/)

  // carregando e falha
  let soltar = () => {}
  const preso = new Promise<void>((resolver) => (soltar = resolver))
  await page.route('**/api/v1/painel**', async (rota) => {
    await preso
    await rota.abort()
  })
  await page.getByRole('link', { name: 'Visão geral' }).click()
  await expect(page.getByText('Carregando...')).toBeVisible()
  soltar()
  await expect(page.getByRole('alert')).toContainText('Não foi possível falar com o servidor')
  await semRolagemHorizontal(page)
  await page.unroute('**/api/v1/painel**')
  await page.getByRole('button', { name: 'Tentar de novo' }).click()
  await expect(indicador(page, 'Receitas')).toBeVisible()
})
