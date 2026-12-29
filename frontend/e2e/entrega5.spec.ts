import type { Page } from '@playwright/test'
import { criarConta, expect, semRolagemHorizontal, test } from './apoio'

/** As datas são relativas a hoje, no fuso do app, para o teste valer em qualquer dia. */
const hoje = () => new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo' }).format(new Date())

function mesAnterior(mes: string) {
  const [ano, m] = mes.split('-').map(Number)
  return m === 1 ? `${ano - 1}-12` : `${ano}-${String(m - 1).padStart(2, '0')}`
}

const reais = (texto: string) =>
  new RegExp(`${texto.startsWith('-') ? '-' : ''}R\\$\\s${texto.replace('-', '').replaceAll('.', '\\.')}`)

const regiao = (page: Page, nome: string) => page.getByRole('region', { name: nome, exact: true })

/** A linha "rótulo: valor" dentro de um bloco. */
const linha = (bloco: ReturnType<Page['locator']>, rotulo: string) =>
  bloco.locator('.linha').filter({ has: bloco.page().getByText(rotulo, { exact: true }) })

async function cadastrar(page: Page, nome: string, tipo: string, natureza = 'Variável') {
  await page.getByLabel('Nome', { exact: true }).fill(nome)
  await page.getByLabel('Tipo', { exact: true }).selectOption(tipo)
  await page.getByLabel('Natureza').selectOption(natureza)
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByRole('button', { name: `Editar ${nome}` })).toBeVisible()
}

async function lancar(page: Page, descricao: string, data: string, categoria: string, valor: string) {
  await page.getByLabel('Data', { exact: true }).fill(data)
  await page.getByLabel('Descrição', { exact: true }).fill(descricao)
  await page.getByLabel('Categoria', { exact: true }).selectOption(categoria)
  await page.getByLabel('Forma de pagamento', { exact: true }).selectOption('Pix')
  await page.getByLabel('Valor (R$)', { exact: true }).fill(valor)
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByText(`"${descricao}" foi salvo`)).toBeVisible()
}

test('plano, metas e conferência do mês', async ({ page }) => {
  await criarConta(page, 'Helena')
  const mes = hoje().slice(0, 7)
  const longa = `Moradia ${'muitolongo'.repeat(4)}`

  // telas vazias
  await page.getByRole('link', { name: 'Metas', exact: true }).click()
  await expect(page.getByLabel('Renda mensal (R$)')).toHaveValue('0,00')
  await expect(page.getByLabel('Meses de despesa na reserva')).toHaveValue('6')
  await expect(page.getByText('Nenhuma categoria de despesa.')).toBeVisible()
  await semRolagemHorizontal(page)
  await page.getByRole('link', { name: 'Conferência', exact: true }).click()
  await expect(page.getByText('Nenhuma categoria de despesa para conferir.')).toBeVisible()
  await expect(linha(regiao(page, 'Reserva de emergência'), 'Média de despesa')).toContainText('—')
  await semRolagemHorizontal(page)

  await page.getByRole('link', { name: 'Categorias', exact: true }).click()
  await cadastrar(page, 'Mercado', 'Despesa')
  await cadastrar(page, longa, 'Despesa', 'Fixa')
  await page.getByRole('link', { name: 'Formas de pagamento' }).click()
  // o campo "Nome" também existe na tela anterior: só preencher depois da troca
  await expect(page.getByRole('heading', { name: 'Formas de pagamento', level: 1 })).toBeVisible()
  await page.getByLabel('Nome', { exact: true }).fill('Pix')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByRole('button', { name: 'Editar Pix' })).toBeVisible()

  // MET-01 a MET-04: erros por campo, depois o plano certo
  await page.getByRole('link', { name: 'Metas', exact: true }).click()
  await page.getByLabel('Guardar por mês').selectOption('Um percentual')
  await page.getByLabel('Percentual a guardar (%)').fill('101')
  await page.getByLabel('Meses de despesa na reserva').fill('0')
  await page.getByRole('button', { name: 'Salvar plano' }).click()
  await expect(page.getByLabel('Meses de despesa na reserva')).toHaveAccessibleDescription(/Informe de 1 a 60 meses/)
  await page.getByLabel('Meses de despesa na reserva').fill('6')
  await page.getByRole('button', { name: 'Salvar plano' }).click()
  await expect(page.getByLabel('Percentual a guardar (%)')).toHaveAccessibleDescription(/percentual de 0 a 100\./)
  await semRolagemHorizontal(page)

  await page.getByLabel('Guardar por mês').selectOption('Um valor fixo')
  await page.getByLabel('Modo').selectOption('Contas primeiro')
  await page.getByLabel('Renda mensal (R$)').fill('4.500,00')
  await page.getByLabel('Valor a guardar (R$)').fill('500')
  await page.getByLabel('Já guardado (R$)').fill('1.000')
  await page.getByRole('button', { name: 'Salvar plano' }).click()
  await expect(page.getByText('Plano salvo.')).toBeVisible()

  // MET-05: sugeridas, edição e volta
  const planejamento = regiao(page, 'Planejamento do mês')
  await expect(linha(planejamento, 'Para dividir nas metas')).toContainText(reais('4.000,00'))
  await expect(linha(planejamento, 'Renda (informada no plano)')).toContainText(reais('4.500,00'))
  const categorias = regiao(page, 'Metas por categoria')
  const mercado = categorias.getByRole('listitem').filter({ hasText: 'Mercado' })
  await expect(mercado).toContainText(reais('2.000,00'))
  await semRolagemHorizontal(page)

  await page.getByLabel('Meta de Mercado (R$)').fill('-1')
  await page.getByRole('button', { name: 'Salvar meta de Mercado' }).click()
  await expect(page.getByLabel('Meta de Mercado (R$)')).toHaveAccessibleDescription(/não pode ser negativo/)
  await page.getByLabel('Meta de Mercado (R$)').fill('9.999.999.999.999,99')
  await page.getByRole('button', { name: 'Salvar meta de Mercado' }).click()
  await expect(page.getByText('Meta de Mercado salva.')).toBeVisible()
  await expect(mercado).toContainText('Editada')
  await expect(linha(planejamento, 'Total das metas')).toContainText(reais('10.000.000.001.999,99'))
  await semRolagemHorizontal(page)

  await page.getByRole('button', { name: 'Voltar à sugerida em Mercado' }).click()
  await expect(page.getByText('Meta de Mercado voltou à sugerida.')).toBeVisible()
  await expect(page.getByLabel('Meta de Mercado (R$)')).toHaveValue('2.000,00')
  await page.getByLabel('Meta de Mercado (R$)').fill('100')
  await page.getByRole('button', { name: 'Salvar meta de Mercado' }).click()
  await expect(mercado).toContainText('Editada')

  // MET-06: o ano acompanha a meta editada
  const ano = regiao(page, 'Totais por mês e do ano')
  await expect(ano.getByLabel('Ano', { exact: true })).toHaveValue(mes.slice(0, 4))
  await expect(ano.getByRole('listitem')).toHaveCount(13)
  const doMes = ano.getByRole('listitem').filter({ hasText: mes.split('-').reverse().join('/') })
  await expect(linha(doMes, 'Metas')).toContainText(reais('2.100,00'))
  await semRolagemHorizontal(page)

  await page.getByRole('link', { name: 'Lançamentos', exact: true }).click()
  await lancar(page, 'Antiga', `${mesAnterior(mes)}-01`, 'Mercado (Despesa)', '300')
  await lancar(page, 'Feira', hoje(), 'Mercado (Despesa)', '90')

  // CON-01 a CON-05
  await page.getByRole('link', { name: 'Conferência', exact: true }).click()
  const fechamento = regiao(page, 'As contas fecham?')
  await expect(fechamento).toContainText(/Sobram R\$\s1\.900,00 sem destino/)
  const item = regiao(page, 'Por categoria').getByRole('listitem').filter({ hasText: 'Mercado' })
  await expect(item).toContainText('Atenção')
  await expect(linha(item, 'Média de 3 meses')).toContainText(reais('300,00'))
  await expect(linha(item, 'Realizado')).toContainText(reais('90,00'))
  await expect(linha(item, 'Percentual da meta')).toContainText('90,0%')
  const reserva = regiao(page, 'Reserva de emergência')
  await expect(linha(reserva, 'Meta (6 meses)')).toContainText(reais('1.800,00'))
  await expect(linha(reserva, 'Guardado')).toContainText(reais('1.000,00'))
  await expect(linha(reserva, 'Falta')).toContainText(reais('800,00'))
  await expect(linha(reserva, 'Meses para completar')).toContainText('2')
  await expect(linha(reserva, 'Cobertura em meses')).toContainText('3,3')
  await expect(linha(regiao(page, 'Gastos variáveis'), 'Realizado')).toContainText(reais('90,00'))
  await expect(linha(regiao(page, 'Gastos fixos'), 'Meta')).toContainText(reais('2.000,00'))
  await semRolagemHorizontal(page)

  // RN13: meta zero sem gasto é "Sem meta"
  await page.getByRole('link', { name: 'Metas', exact: true }).first().click()
  await page.getByLabel(`Meta de ${longa} (R$)`).fill('0')
  await page.getByRole('button', { name: `Salvar meta de ${longa}` }).click()
  await expect(page.getByText(`Meta de ${longa} salva.`)).toBeVisible()
  await page.getByRole('link', { name: 'Conferência', exact: true }).click()
  const semMeta = regiao(page, 'Por categoria').getByRole('listitem').filter({ hasText: longa })
  await expect(semMeta).toContainText('Sem meta')
  await expect(linha(semMeta, 'Percentual da meta')).toContainText('—')
  await semRolagemHorizontal(page)

  // carregando e falha nas duas telas
  for (const [tela, caminho] of [
    ['Metas', '**/api/v1/metas?**'],
    ['Conferência', '**/api/v1/conferencia**'],
  ] as const) {
    await page.getByRole('link', { name: 'Visão geral' }).click()
    let soltar = () => {}
    const preso = new Promise<void>((resolver) => (soltar = resolver))
    await page.route(caminho, async (rota) => {
      await preso
      await rota.abort()
    })
    await page.getByRole('link', { name: tela, exact: true }).first().click()
    await expect(page.getByText('Carregando...').first()).toBeVisible()
    soltar()
    await expect(page.getByRole('alert')).toContainText('Não foi possível falar com o servidor')
    await semRolagemHorizontal(page)
    await page.unroute(caminho)
    await page.getByRole('button', { name: 'Tentar de novo' }).click()
    await expect(regiao(page, 'Por categoria').or(regiao(page, 'Metas por categoria'))).toBeVisible()
  }
})
