import type { Locator, Page } from '@playwright/test'
import { abrir, abrirTela, api, botaoDeDetalhe, criarContaComProntos, expect, semRolagemHorizontal, test } from './apoio'

/** As datas são relativas a hoje, no fuso do app, para o teste valer em qualquer dia. */
const hoje = () => new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo' }).format(new Date())

function somarMeses(mes: string, quantos: number) {
  const [ano, m] = mes.split('-').map(Number)
  const total = ano * 12 + (m - 1) + quantos
  return `${Math.floor(total / 12)}-${String((total % 12) + 1).padStart(2, '0')}`
}

const regiao = (page: Page, nome: string) => page.getByRole('region', { name: nome, exact: true })

type Cadastro = { id: number; nome: string }

const PRONTAS = [
  'Água',
  'Alimentação',
  'Educação',
  'Guardar na reserva',
  'Internet e telefone',
  'Lazer',
  'Luz',
  'Moradia',
  'Outras receitas',
  'Outros',
  'Retirar da reserva',
  'Salário',
  'Saúde',
  'Transporte',
]

/** VIS-12: cada parte essencial aparece inteira na primeira tela, sem rolar. */
async function essencialNaPrimeiraTela(page: Page) {
  await expect(regiao(page, 'Pede atenção')).toBeVisible()
  await page.evaluate(() => window.scrollTo(0, 0))
  const partes: Locator[] = [
    page.getByLabel('Mês', { exact: true }),
    page.getByRole('link', { name: 'Novo lançamento' }),
    ...['Receitas', 'Despesas', 'Saldo após a reserva', 'Reserva do mês'].map((nome) => regiao(page, nome)),
    regiao(page, 'Pede atenção'),
  ]
  for (const parte of partes) await expect(parte).toBeInViewport({ ratio: 1 })
  await nadaAtrasDaBarra(page, partes)
  await semRolagemHorizontal(page)
}

/** VIS-16: no celular, a barra inferior conta como área ocupada. O "+" dela é o atalho de novo lançamento. */
async function nadaAtrasDaBarra(page: Page, partes: Locator[]) {
  const barra = page.getByRole('navigation', { name: 'Principal' })
  if (page.viewportSize()!.width >= 768) return
  const topo = (await barra.boundingBox())!.y
  for (const parte of partes) {
    if (await parte.evaluate((e) => e.closest('nav') !== null)) continue
    const caixa = (await parte.boundingBox())!
    expect(caixa.y + caixa.height, `atrás da barra: ${parte}`).toBeLessThanOrEqual(topo)
  }
}

/** Um mês com tudo o que pede atenção, nomes compridos e valores grandes. */
async function mesCheio(page: Page) {
  const mes = hoje().slice(0, 7)
  const anterior = somarMeses(mes, -1)
  const categorias = (await api(page, 'GET', '/categorias')) as Cadastro[]
  const id = (nome: string) => categorias.find((c) => c.nome === nome)!.id
  const pix = ((await api(page, 'GET', '/formas-pagamento')) as Cadastro[]).find((f) => f.nome === 'Pix')!.id
  const longo = 'Cartão muitolongomuitolongomuitolongo'
  const cartoes: number[] = []
  for (const n of [1, 2, 3, 4, 5]) {
    const cartao = (await api(page, 'POST', '/formas-pagamento', {
      nome: `${longo} ${n}`,
      cartao: true,
      diaFechamento: 1,
      diaVencimento: 10,
    })) as Cadastro
    cartoes.push(cartao.id)
  }
  const lancar = (data: string, categoria: string, forma: number, valor: string) =>
    api(page, 'POST', '/lancamentos', {
      data,
      descricao: 'Compra com um nome bem comprido para o mês',
      categoriaId: id(categoria),
      formaPagamentoId: forma,
      valor,
    })
  // no cartão que fecha dia 1, a compra do mês anterior vence neste
  for (const cartao of cartoes) await lancar(`${anterior}-15`, 'Internet e telefone', cartao, '9999999999999.99')
  for (const categoria of ['Moradia', 'Água', 'Luz', 'Alimentação']) await lancar(`${mes}-01`, categoria, pix, '850')
  await lancar(`${mes}-01`, 'Salário', pix, '1000')
  await api(page, 'POST', '/parcelamentos', {
    nome: 'Geladeira muitolongomuitolongomuitolongo',
    categoriaId: id('Moradia'),
    formaPagamentoId: pix,
    valorParcela: '9999999999999.99',
    quantidade: 12,
    data: `${somarMeses(mes, -4)}-01`,
    jaPagas: 0,
  })
  await page.reload()
}

test('conta nova já vem pronta e lança sem cadastrar nada', async ({ page }) => {
  await criarContaComProntos(page, 'Lia')

  // VIS-12 e VIS-10: entra na visão do mês atual, com o aviso de primeiro uso e sem rolar
  await expect(page.getByLabel('Mês', { exact: true })).toHaveValue(hoje().slice(0, 7))
  await expect(regiao(page, 'Primeiros passos')).toBeVisible()
  await essencialNaPrimeiraTela(page)
  await abrir(page, 'Ver os passos')
  await expect(regiao(page, 'Primeiros passos')).toContainText('manual de uso')

  await page.getByRole('link', { name: 'Novo lançamento' }).click()
  await page.getByLabel('Descrição', { exact: true }).fill('Feira')
  await page.getByLabel('Categoria', { exact: true }).selectOption('Alimentação (Despesa)')
  await page.getByLabel('Forma de pagamento', { exact: true }).selectOption('Dinheiro')
  await page.getByLabel('Valor (R$)', { exact: true }).fill('25')
  await page.getByRole('button', { name: 'Adicionar' }).click()
  await expect(page.getByText('"Feira" foi salvo.')).toBeVisible()
  await expect(page.getByLabel('Descrição', { exact: true })).toBeHidden()

  await abrirTela(page, 'Visão geral')
  await expect(regiao(page, 'Despesas')).toContainText(/R\$\s25,00/)
  await expect(regiao(page, 'Primeiros passos')).toBeHidden()

  await abrirTela(page, 'Categorias')
  for (const nome of PRONTAS) await expect(page.getByRole('button', { name: `Editar ${nome}` })).toBeVisible()
  await expect(page.getByRole('button', { name: /^Editar / })).toHaveCount(14)
  await abrirTela(page, 'Formas de pagamento')
  await expect(page.getByRole('button', { name: /^Editar / })).toHaveCount(2)
})

test('o essencial do mês cabe na primeira tela com o mês cheio e com exemplos', async ({ page }) => {
  await criarContaComProntos(page, 'Maria Aparecida de Nome Muito Comprido da Silva')
  await essencialNaPrimeiraTela(page)

  // o aviso de exemplos, junto do de primeiro uso, não empurra o essencial para fora
  await page.getByRole('button', { name: 'Adicionar dados de exemplo' }).click()
  await expect(regiao(page, 'Há dados de exemplo')).toBeVisible()
  await essencialNaPrimeiraTela(page)

  await mesCheio(page)
  await expect(regiao(page, 'Saldo após a reserva')).toContainText('Valor negativo')
  const atencao = regiao(page, 'Pede atenção')
  await essencialNaPrimeiraTela(page)

  // os principais (um por grupo no celular, dois no computador), e o restante por botão
  const porGrupo = page.viewportSize()!.width < 768 ? 1 : 2
  await expect(atencao.getByRole('listitem')).toHaveCount(3 * porGrupo)
  const faturas = atencao.getByRole('button', { name: 'Ver todas (5) as faturas' })
  await expect(faturas).toHaveAttribute('aria-expanded', 'false')
  await faturas.click()
  await expect(atencao.getByRole('listitem')).toHaveCount(5 + 2 * porGrupo)
  await semRolagemHorizontal(page)
  await atencao.getByRole('button', { name: 'Ver menos as faturas' }).click()
  await expect(atencao.getByRole('listitem')).toHaveCount(3 * porGrupo)
  await expect(atencao.getByRole('button', { name: /^Ver todas \(\d+\) as parcelas atrasadas/ })).toBeVisible()
  await expect(atencao.getByRole('button', { name: /^Ver todas \(\d+\) as categorias/ })).toBeVisible()

  // VIS-12: detalhar pelo teclado, com o estado informado
  for (const [botao, conteudo] of [
    ['Resumo e recentes', 'Lançamentos recentes'],
    ['12 meses', 'Receitas e despesas em 12 meses'],
    ['Despesas por categoria', 'Despesas por categoria'],
    ['Metas e reserva', 'Metas por categoria'],
    ['Fixos e variáveis', 'Fixos e variáveis: meta e realizado'],
    ['Faturas do mês', 'Faturas do mês'],
    ['Fixos e parcelas', 'Fixos e parcelas do mês'],
    ['Dívida parcelada', 'Dívida parcelada'],
  ] as const) {
    const gaveta = botaoDeDetalhe(page, botao)
    await expect(gaveta).toHaveAttribute('aria-expanded', 'false')
    await gaveta.press('Enter')
    await expect(gaveta).toHaveAttribute('aria-expanded', 'true')
    await expect(regiao(page, conteudo)).toBeVisible()
    await semRolagemHorizontal(page)
    await gaveta.press('Enter')
    await expect(regiao(page, conteudo)).toBeHidden()
  }
})

test('as outras telas mostram o essencial e abrem o resto por botão', async ({ page }) => {
  await criarContaComProntos(page, 'Nina')
  await mesCheio(page)

  // em cada tela: o que abre o formulário (ou o detalhe) e o começo do conteúdo cabem na primeira tela
  for (const [tela, botao, essencial] of [
    ['Lançamentos', 'Novo lançamento', 'Lançamentos do mês'],
    ['Fixos', 'Novo fixo', 'Fixos cadastrados'],
    ['Parcelamentos', 'Novo parcelamento', 'Parcelamentos cadastrados'],
    ['Metas', 'Plano da reserva', 'Planejamento do mês'],
    ['Conferência', 'Reserva de emergência', 'As contas fecham?'],
    ['Relatórios', 'Valores mês a mês', 'Gráfico de receitas e despesas'],
    ['Categorias', 'Nova categoria', 'Categorias'],
    ['Formas de pagamento', 'Nova forma de pagamento', 'Formas de pagamento'],
    ['Configurações', 'Meses disponíveis (36)', 'Configurações'],
    ['Minha conta', 'Excluir conta', 'Minha conta'],
  ] as const) {
    await abrirTela(page, tela)
    const gaveta = page.getByRole('button', { name: botao, exact: true })
    await expect(gaveta).toHaveAttribute('aria-expanded', 'false')
    await expect(gaveta).toBeInViewport({ ratio: 1 })
    await expect(page.getByRole('heading', { name: essencial, exact: true }).first()).toBeInViewport({ ratio: 1 })
    await semRolagemHorizontal(page)
    await gaveta.click()
    await expect(gaveta).toHaveAttribute('aria-expanded', 'true')
    await semRolagemHorizontal(page)
  }

  await abrirTela(page, 'Ajuda')
  await expect(page.getByText('Enquanto não houver lançamento')).toBeHidden()
  await page.getByRole('heading', { name: 'Dados de exemplo' }).click()
  await expect(page.getByText('Enquanto não houver lançamento')).toBeVisible()
  await semRolagemHorizontal(page)
})

test('relatório em linhas: ano cheio e ano vazio', async ({ page }) => {
  await criarContaComProntos(page, 'Olga')
  await mesCheio(page)
  await abrirTela(page, 'Relatórios')

  const grafico = regiao(page, 'Gráfico de receitas e despesas')
  await expect(grafico.getByRole('listitem')).toHaveCount(12)
  await expect(grafico.locator('polyline')).toHaveCount(2)
  await expect(grafico.getByText('Receitas', { exact: true })).toBeVisible()
  await expect(grafico.getByText('Despesas', { exact: true })).toBeVisible()
  await expect(grafico.getByText(/Topo do gráfico: R\$/)).toBeVisible()
  await expect(regiao(page, 'Mês a mês')).toBeHidden()
  await semRolagemHorizontal(page)
  await abrir(page, 'Saldo da reserva')
  await expect(regiao(page, 'Gráfico do saldo da reserva').getByRole('listitem')).toHaveCount(12)

  const ano = String(Number(hoje().slice(0, 4)) + 2)
  await page.getByLabel('Ano', { exact: true }).selectOption(ano)
  await expect(page.getByText(`Nada registrado em ${ano}.`)).toBeVisible()
  await expect(regiao(page, 'Gráfico de receitas e despesas').getByRole('listitem')).toHaveCount(12)
  await semRolagemHorizontal(page)
})
