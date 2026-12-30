import type { Page } from '@playwright/test'
import { abrir, abrirTela, criarConta, expect, semRolagemHorizontal, test } from './apoio'

/** As datas são relativas a hoje, no fuso do app, para o teste valer em qualquer dia. */
const hoje = () => new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo' }).format(new Date())

function somarMeses(mes: string, quantos: number) {
  const [ano, m] = mes.split('-').map(Number)
  const total = ano * 12 + (m - 1) + quantos
  return `${Math.floor(total / 12)}-${String((total % 12) + 1).padStart(2, '0')}`
}

const br = (data: string) => data.split('-').reverse().join('/')

const reais = (texto: string) => new RegExp(`R\\$\\s${texto.replaceAll('.', '\\.')}`)

async function cadastrar(page: Page, nome: string, tipo: string) {
  await abrir(page, 'Nova categoria')
  await page.getByLabel('Nome', { exact: true }).fill(nome)
  await page.getByLabel('Tipo', { exact: true }).selectOption(tipo)
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByRole('button', { name: `Editar ${nome}` })).toBeVisible()
}

async function escolher(page: Page, categoria: string) {
  await page.getByLabel('Categoria', { exact: true }).selectOption(categoria)
  await page.getByLabel('Forma de pagamento', { exact: true }).selectOption('Pix')
}

test('fixos, parcelamentos, o mês montado e a dívida', async ({ page }) => {
  await criarConta(page, 'Gabriela')
  const mes = hoje().slice(0, 7)
  const anterior = somarMeses(mes, -1)

  await abrirTela(page, 'Fixos')
  await expect(page.getByText('Para cadastrar um fixo, é preciso')).toBeVisible()
  await expect(page.getByText('Nenhum fixo cadastrado.')).toBeVisible()
  await semRolagemHorizontal(page)
  await abrirTela(page, 'Parcelamentos')
  await expect(page.getByText('Para cadastrar um parcelamento, é preciso')).toBeVisible()
  await expect(page.getByText('Nenhum parcelamento cadastrado.')).toBeVisible()
  await semRolagemHorizontal(page)
  await abrirTela(page, 'Visão geral')
  await abrir(page, 'Dívida parcelada')
  await expect(page.getByRole('region', { name: 'Dívida parcelada' })).toContainText('Nenhum parcelamento.')
  await abrir(page, 'Fixos e parcelas')
  await expect(page.getByText('Nenhum fixo ou parcela conta neste mês.')).toBeVisible()

  await abrirTela(page, 'Categorias')
  await cadastrar(page, 'Contas', 'Despesa')
  await cadastrar(page, 'Renda', 'Receita')
  await abrirTela(page, 'Formas de pagamento')
  await abrir(page, 'Nova forma de pagamento')
  await page.getByLabel('Nome', { exact: true }).fill('Pix')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByRole('button', { name: 'Editar Pix' })).toBeVisible()

  // FIX-01: erros por campo, depois o cadastro certo
  await abrirTela(page, 'Fixos')
  await abrir(page, 'Novo fixo')
  await page.getByLabel('Dia do mês').fill('32')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByLabel('Nome', { exact: true })).toHaveAccessibleDescription(/Informe o nome/)
  await expect(page.getByLabel('Dia do mês')).toHaveAccessibleDescription(/Informe um dia de 1 a 31/)
  await semRolagemHorizontal(page)

  await page.getByLabel('Nome', { exact: true }).fill('Água')
  await escolher(page, 'Contas (Despesa)')
  await page.getByLabel('Valor (R$)').fill('150')
  await page.getByLabel('Dia do mês').fill('31')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByRole('status').filter({ hasText: 'foi salvo' })).toHaveText('"Água" foi salvo.')
  const agua = page.getByRole('listitem').filter({ hasText: 'Todo dia 31' })
  await expect(agua).toContainText(`Em ${br(mes)}: conta`)
  await expect(agua).toContainText(reais('150,00'))
  await semRolagemHorizontal(page)

  await page.getByRole('button', { name: 'Editar Água' }).click()
  await page.getByLabel('Valor (R$)').fill('160,00')
  await page.getByRole('button', { name: 'Salvar alterações' }).click()
  await expect(agua).toContainText(reais('160,00'))

  // PAR-01 e PAR-02: começou no mês passado, nada pago
  await abrirTela(page, 'Parcelamentos')
  await abrir(page, 'Novo parcelamento')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByLabel('Número de parcelas')).toHaveAccessibleDescription(/Informe de 1 a 60/)
  const nome = `Celular ${'muitolongo'.repeat(4)}`
  await page.getByLabel('Nome', { exact: true }).fill(nome)
  await escolher(page, 'Contas')
  await page.getByLabel('Valor da parcela (R$)').fill('200')
  await page.getByLabel('Número de parcelas').fill('12')
  await page.getByLabel('Data do primeiro vencimento').fill(`${anterior}-01`)
  await page.getByRole('button', { name: 'Adicionar' }).click()
  const contrato = page.getByRole('listitem').filter({ hasText: 'Saldo a pagar' })
  await expect(contrato).toContainText(reais('2.400,00'))
  await expect(contrato).toContainText('Pagas 0 de 12')
  await expect(contrato).toContainText(`Próxima: ${nome} 1/12, vence em ${br(`${anterior}-01`)}`)
  await expect(contrato).toContainText(/atrasada/)
  await contrato.getByText(`Ver as parcelas de ${nome}`).click()
  await expect(contrato).toContainText(`${nome} 12/12`)
  await semRolagemHorizontal(page)

  await page.getByRole('button', { name: `Editar ${nome}` }).click()
  await page.getByLabel('Parcelas já pagas').fill('7')
  await page.getByRole('button', { name: 'Salvar alterações' }).click()
  await expect(contrato).toContainText(reais('1.000,00'))
  await expect(contrato).toContainText('Pagas 7 de 12')
  await expect(contrato.locator('.atraso')).toHaveCount(0)

  // LAN-06, RN04: o lançamento "agua" fica no lugar do fixo
  await abrirTela(page, 'Lançamentos')
  await abrir(page, 'Fixos e parcelas do mês')
  const automaticos = page.getByRole('region', { name: 'Fixos e parcelas do mês' })
  await expect(automaticos.getByRole('listitem')).toHaveCount(2)
  await expect(automaticos).toContainText(`${nome} 2/12`)
  await abrir(page, 'Novo lançamento')
  await page.getByLabel('Descrição', { exact: true }).fill('agua')
  await escolher(page, 'Contas (Despesa)')
  await page.getByLabel('Valor (R$)', { exact: true }).fill('172')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(automaticos.getByRole('listitem')).toHaveCount(1)
  await abrir(page, 'Totais do mês')
  await expect(page.getByRole('region', { name: 'Totais por categoria' })).toContainText(reais('372,00'))
  await semRolagemHorizontal(page)

  await abrirTela(page, 'Fixos')
  await expect(agua).toContainText('trocado por lançamento')

  // VIS-09
  await abrirTela(page, 'Visão geral')
  await expect(page.getByRole('region', { name: 'Despesas', exact: true })).toContainText(reais('372,00'))
  await abrir(page, 'Dívida parcelada')
  const divida = page.getByRole('region', { name: 'Dívida parcelada' })
  await expect(divida).toContainText(reais('1.000,00'))
  // as 7 primeiras estão pagas: a 8ª vence 6 meses depois do atual, e a última, 10 meses depois
  await expect(divida).toContainText(br(`${somarMeses(anterior, 11)}-01`))
  await expect(divida.getByRole('listitem')).toHaveCount(12)
  await expect(divida.getByRole('listitem').filter({ hasText: br(somarMeses(mes, 6)) })).toContainText(reais('200,00'))
  await semRolagemHorizontal(page)

  await abrirTela(page, 'Parcelamentos')
  await page.getByRole('button', { name: `Excluir ${nome}` }).click()
  await page.getByRole('button', { name: 'Sim, excluir' }).click()
  await expect(page.getByText('Nenhum parcelamento cadastrado.')).toBeVisible()
  await abrirTela(page, 'Fixos')
  await page.getByRole('button', { name: 'Excluir Água' }).click()
  await page.getByRole('button', { name: 'Sim, excluir' }).click()
  await expect(page.getByText('Nenhum fixo cadastrado.')).toBeVisible()
})
