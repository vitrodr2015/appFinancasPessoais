import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import { App } from './App'
import { inteiroOuTexto } from './api'

type Chamada = { metodo: string; caminho: string; corpo: unknown; token: string | null }
type Resposta = [status: number, corpo?: unknown]

function servidor(responder: (chamada: Chamada) => Resposta | Promise<Resposta>) {
  const chamadas: Chamada[] = []
  vi.stubGlobal('fetch', async (url: string, opcoes: RequestInit) => {
    const cabecalhos = opcoes.headers as Record<string, string>
    const chamada: Chamada = {
      metodo: opcoes.method!,
      caminho: url.replace('/api/v1', ''),
      corpo: opcoes.body ? JSON.parse(opcoes.body as string) : undefined,
      token: cabecalhos.Authorization?.replace('Bearer ', '') ?? null,
    }
    chamadas.push(chamada)
    const [status, corpo] = await responder(chamada)
    return new Response(corpo === undefined ? null : JSON.stringify(corpo), { status })
  })
  return chamadas
}

function logado(token = 'token-da-ana', nome = 'Ana') {
  localStorage.setItem(
    'financas.sessao',
    JSON.stringify({ token, expiraEm: '', usuario: { id: 1, nome, email: 'a@b.com' } }),
  )
}

function abrir(rota: string) {
  render(
    <MemoryRouter initialEntries={[rota]}>
      <App />
    </MemoryRouter>,
  )
  return userEvent.setup()
}

const mercado = { id: 7, nome: 'Mercado', tipo: 'DESPESA', natureza: 'VARIAVEL', peso: 3, ativa: true }

describe('acesso', () => {
  it('manda para a entrada quem não está logado', async () => {
    servidor(() => [200, []])
    abrir('/categorias')
    expect(await screen.findByRole('heading', { name: 'Entrar' })).toBeInTheDocument()
  })

  it('mostra o erro de cada campo do cadastro', async () => {
    servidor(() => [400, { mensagem: 'Corrija os campos indicados.', campos: { email: 'Informe o e-mail.' } }])
    const usuario = abrir('/criar-conta')
    await usuario.click(screen.getByRole('button', { name: 'Criar conta' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Corrija os campos indicados.')
    expect(screen.getByLabelText('E-mail')).toHaveAccessibleDescription('Informe o e-mail.')
    expect(screen.getByLabelText('E-mail')).toBeInvalid()
  })

  it('entra, sai e não mostra nada do usuário anterior', async () => {
    logado()
    let liberar: (r: Resposta) => void = () => {}
    servidor(({ metodo, token }) => {
      if (metodo === 'POST') {
        return [200, { token: 'token-do-bruno', expiraEm: '', usuario: { id: 2, nome: 'Bruno', email: 'b@b.com' } }]
      }
      if (token === 'token-da-ana') return [200, [mercado]]
      return new Promise<Resposta>((resolver) => (liberar = resolver))
    })
    const usuario = abrir('/categorias')
    expect(await screen.findByText('Mercado')).toBeInTheDocument()

    await usuario.click(screen.getByRole('button', { name: 'Sair' }))
    expect(screen.getByLabelText('E-mail')).toHaveValue('')
    await usuario.type(screen.getByLabelText('E-mail'), 'b@b.com')
    await usuario.click(screen.getByRole('button', { name: 'Entrar' }))
    // quem entra cai na visão do mês (VIS-12)
    await usuario.click(await screen.findByRole('link', { name: 'Categorias' }))

    expect(await screen.findByText('Carregando...')).toBeInTheDocument()
    expect(screen.queryByText('Mercado')).not.toBeInTheDocument()
    expect(screen.queryByText('Ana')).not.toBeInTheDocument()
    liberar([200, []])
    expect(await screen.findByText(/Nada cadastrado ainda/)).toBeInTheDocument()
  })

  it('volta para a entrada quando o servidor recusa o token', async () => {
    logado()
    servidor(() => [401, { mensagem: 'x', campos: {} }])
    abrir('/categorias')
    expect(await screen.findByText('Sua sessão expirou. Entre de novo.')).toBeInTheDocument()
    expect(localStorage.getItem('financas.sessao')).toBeNull()
  })
})

describe('categorias', () => {
  it('avisa a falha ao carregar e tenta de novo', async () => {
    logado()
    let no_ar = false
    servidor(() => (no_ar ? [200, [mercado]] : [502]))
    const usuario = abrir('/categorias')
    expect(await screen.findByRole('alert')).toHaveTextContent('Não foi possível falar com o servidor')
    no_ar = true
    await usuario.click(screen.getByRole('button', { name: 'Tentar de novo' }))
    expect(await screen.findByText('Despesa · Variável · Peso 3')).toBeInTheDocument()
  })

  it('só oferece peso para despesa e envia o que foi digitado', async () => {
    logado()
    const chamadas = servidor(({ metodo }) => (metodo === 'GET' ? [200, []] : [201, mercado]))
    const usuario = abrir('/categorias')
    await screen.findByText(/Nada cadastrado ainda/)
    await usuario.click(screen.getByRole('button', { name: 'Nova categoria' }))

    await usuario.selectOptions(screen.getByLabelText('Tipo'), 'Receita')
    expect(screen.queryByLabelText('Peso')).not.toBeInTheDocument()
    await usuario.selectOptions(screen.getByLabelText('Tipo'), 'Despesa')
    await usuario.type(screen.getByLabelText('Nome'), 'Mercado')
    await usuario.clear(screen.getByLabelText('Peso'))
    await usuario.type(screen.getByLabelText('Peso'), '3')
    await usuario.click(screen.getByRole('button', { name: 'Adicionar' }))

    expect(await screen.findByText('"Mercado" foi salva.')).toBeInTheDocument()
    expect(chamadas.find((c) => c.metodo === 'POST')?.corpo).toEqual({
      nome: 'Mercado',
      tipo: 'DESPESA',
      natureza: 'VARIAVEL',
      peso: 3,
    })
  })

  it('mostra por que não excluiu a categoria usada', async () => {
    logado()
    servidor(({ metodo }) =>
      metodo === 'GET' ? [200, [mercado]] : [409, { mensagem: 'Já foi usada. Desative-a.', campos: {} }],
    )
    const usuario = abrir('/categorias')
    await usuario.click(await screen.findByRole('button', { name: 'Excluir Mercado' }))
    await usuario.click(screen.getByRole('button', { name: 'Sim, excluir' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Já foi usada. Desative-a.')
    await waitFor(() => expect(screen.getByRole('button', { name: 'Desativar Mercado' })).toBeEnabled())
  })
})

describe('campo de número inteiro', () => {
  it('deixa o servidor julgar o que não é inteiro', () => {
    expect(inteiroOuTexto(' 85 ')).toBe(85)
    expect(inteiroOuTexto('')).toBeNull()
    expect(inteiroOuTexto('1,5')).toBe('1,5')
    expect(inteiroOuTexto('99999999999999999999')).toBe('99999999999999999999')
  })
})

const meses = {
  hoje: '2027-03-10',
  atual: '2027-03',
  meses: [
    { valor: '2027-03', rotulo: 'março de 2027' },
    { valor: '2027-04', rotulo: 'abril de 2027' },
  ],
}
const feira = {
  id: 1,
  data: '2027-03-05',
  descricao: 'Feira',
  categoriaId: 7,
  categoria: 'Mercado',
  formaPagamentoId: 3,
  formaPagamento: 'Pix',
  tipo: 'DESPESA',
  valor: '10.00',
  observacao: null,
  faturaVenceEm: null,
  contaEm: '2027-03',
}
const semVariacao = { valor: '0.00', percentual: null }
const graficos = {
  primeiroUso: false,
  temExemplos: false,
  variacao: { mesAnterior: '2027-02', receitas: semVariacao, despesas: semVariacao },
  historico: [],
  despesasPorCategoria: [],
  demaisDespesas: null,
  indicadores: {
    metaDeGastos: { meta: '0.00', realizado: '0.00', percentual: null, estado: 'SEM_META', barra: '0.0' },
    reserva: { meta: null, guardado: '0.00', falta: null, cobertura: null, percentual: null, barra: '0.0' },
    categorias: [],
    emDestaque: [],
  },
  natureza: [],
}
const painel = (valor: string, recentes: unknown[] = []) => ({
  receitas: '0.00',
  despesas: valor,
  guardado: '0.00',
  retirado: '0.00',
  reservaDoMes: '0.00',
  saldo: valor === '0.00' ? valor : `-${valor}`,
  quantidade: recentes.length,
  recentes,
  faturas: [],
  automaticos: [],
  atencao: { faturas: [], categorias: [], atrasadas: [] },
  divida: { contratos: 0, parcelasRestantes: 0, atrasadas: 0, saldo: '0.00', quitacao: null, meses: [] },
  ...graficos,
})
const doMes = { lancamentos: [], automaticos: [], porCategoria: [], porFormaPagamento: [] }

function cadastros({ caminho }: Chamada): Resposta | null {
  if (caminho === '/meses') return [200, meses]
  if (caminho === '/categorias') return [200, [mercado]]
  if (caminho === '/formas-pagamento') return [200, [{ id: 3, nome: 'Pix', ativa: true }]]
  return null
}

describe('visão geral', () => {
  it('começa no mês atual do servidor e troca de mês', async () => {
    logado()
    const chamadas = servidor(
      (c) =>
        cadastros(c) ?? [
          200,
          c.caminho.startsWith('/lancamentos')
            ? doMes
            : c.caminho.endsWith('2027-03')
              ? painel('10.00', [feira])
              : painel('0.00'),
        ],
    )
    const usuario = abrir('/visao-geral')
    await usuario.click(await screen.findByRole('button', { name: 'Ver mais: Resumo e recentes' }))
    expect(screen.getByText('Feira')).toBeInTheDocument()
    expect(screen.getByLabelText('Mês')).toHaveValue('2027-03')
    expect(screen.getByRole('region', { name: 'Saldo após a reserva' })).toHaveTextContent('Valor negativo')

    await usuario.selectOptions(screen.getByLabelText('Mês'), 'abril de 2027')
    await usuario.click(await screen.findByRole('button', { name: 'Ver mais: Resumo e recentes' }))
    expect(screen.getByText(/Nenhum lançamento neste mês/)).toBeInTheDocument()
    expect(screen.queryByText('Feira')).not.toBeInTheDocument()
    expect(chamadas.at(-1)?.caminho).toBe('/painel?mes=2027-04')

    // a escolha vale também para os lançamentos
    await usuario.click(screen.getByRole('link', { name: 'Lançamentos' }))
    await usuario.click(await screen.findByRole('button', { name: 'Novo lançamento' }))
    expect(screen.getByLabelText('Mês')).toHaveValue('2027-04')
    expect(screen.getByLabelText('Data')).toHaveValue('')
  })
})

describe('lançamentos', () => {
  it('envia o valor como texto, exatamente o digitado, sem tipo', async () => {
    logado()
    const chamadas = servidor(
      (c) => cadastros(c) ?? (c.metodo === 'POST' ? [201, { ...feira, data: '2027-04-01', contaEm: '2027-04' }] : [200, doMes]),
    )
    const usuario = abrir('/lancamentos')
    await usuario.click(await screen.findByRole('button', { name: 'Novo lançamento' }))
    expect(screen.getByLabelText('Data')).toHaveValue('2027-03-10')

    await usuario.type(screen.getByLabelText('Descrição'), 'Feira')
    await usuario.selectOptions(screen.getByLabelText('Categoria'), 'Mercado (Despesa)')
    await usuario.selectOptions(screen.getByLabelText('Forma de pagamento'), 'Pix')
    await usuario.type(screen.getByLabelText('Valor (R$)'), '9.999.999.999.999,99')
    expect(screen.getByLabelText('Valor (R$)')).toHaveAccessibleDescription(/R\$\s9\.999\.999\.999\.999,99/)
    await usuario.click(screen.getByRole('button', { name: 'Adicionar' }))

    expect(await screen.findByText(/foi salvo em 04\/2027/)).toBeInTheDocument()
    expect(chamadas.find((c) => c.metodo === 'POST')?.corpo).toEqual({
      data: '2027-03-10',
      descricao: 'Feira',
      categoriaId: 7,
      formaPagamentoId: 3,
      valor: '9999999999999.99',
      observacao: '',
    })
  })

  it('explica o que fazer sem categoria ou forma de pagamento', async () => {
    logado()
    servidor((c) => (c.caminho === '/meses' ? [200, meses] : [200, c.caminho.startsWith('/lanc') ? doMes : []]))
    abrir('/lancamentos')
    expect(await screen.findByText(/é preciso ter ao menos uma/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Adicionar' })).not.toBeInTheDocument()
  })
})

describe('cartões (CAD-03, CAD-04, LAN-04)', () => {
  const azul = { id: 4, nome: 'Azul', ativa: true, cartao: true, diaFechamento: 5, diaVencimento: 12 }

  it('só pede os dias quando é cartão, envia e mostra o erro de cada campo', async () => {
    logado()
    const chamadas = servidor(({ metodo }) =>
      metodo === 'GET'
        ? [200, [azul]]
        : [400, { mensagem: 'Corrija os campos indicados.', campos: { diaVencimento: 'De 1 a 31.' } }],
    )
    const usuario = abrir('/formas-de-pagamento')
    expect(await screen.findByText('Cartão · fecha dia 5 · vence dia 12')).toBeInTheDocument()
    await usuario.click(screen.getByRole('button', { name: 'Nova forma de pagamento' }))
    expect(screen.queryByLabelText('Dia do fechamento')).not.toBeInTheDocument()

    await usuario.click(screen.getByLabelText('É um cartão de crédito'))
    await usuario.type(screen.getByLabelText('Nome'), 'Roxo')
    await usuario.type(screen.getByLabelText('Dia do fechamento'), '28')
    await usuario.click(screen.getByRole('button', { name: 'Adicionar' }))

    await waitFor(() => expect(screen.getByLabelText('Dia do vencimento')).toBeInvalid())
    expect(chamadas.find((c) => c.metodo === 'POST')?.corpo).toEqual({
      nome: 'Roxo',
      cartao: true,
      diaFechamento: 28,
      diaVencimento: null,
    })
  })

  it('avisa em que fatura e mês a compra salva entra', async () => {
    logado()
    const salvo = { ...feira, data: '2027-03-10', faturaVenceEm: '2027-04-12', contaEm: '2027-04' }
    servidor((c) => {
      if (c.caminho === '/formas-pagamento') return [200, [azul]]
      return cadastros(c) ?? (c.metodo === 'POST' ? [201, salvo] : [200, doMes])
    })
    const usuario = abrir('/lancamentos')
    await usuario.click(await screen.findByRole('button', { name: 'Novo lançamento' }))
    await usuario.selectOptions(screen.getByLabelText('Forma de pagamento'), 'Azul')
    expect(screen.getByLabelText('Forma de pagamento')).toHaveAccessibleDescription(/fecha dia 5 e vence dia 12/)
    await usuario.click(screen.getByRole('button', { name: 'Adicionar' }))

    expect(await screen.findByRole('status')).toHaveTextContent(
      '"Feira" foi salvo na fatura que vence em 12/04/2027 e conta em 04/2027. Escolha esse mês para vê-lo.',
    )
  })
})

describe('visão mensal (VIS-12 e VIS-13)', () => {
  const fatura = (id: number) => ({ formaPagamentoId: id, cartao: `Cartão ${id}`, venceEm: '2027-03-12', total: '10.00' })

  it('mostra as principais coisas que pedem atenção e abre o restante por botão', async () => {
    logado()
    servidor(
      (c) =>
        cadastros(c) ?? [200, { ...painel('0.00'), atencao: { faturas: [1, 2, 3].map(fatura), categorias: [], atrasadas: [] } }],
    )
    const usuario = abrir('/visao-geral')
    const todas = await screen.findByRole('button', { name: 'Ver todas (3) as faturas' })
    expect(todas).toHaveAttribute('aria-expanded', 'false')
    expect(screen.queryByText('Cartão 3')).not.toBeInTheDocument()
    await usuario.click(todas)
    expect(screen.getByText('Cartão 3')).toBeInTheDocument()

    const divida = screen.getByRole('button', { name: 'Dívida parcelada' })
    expect(divida).toHaveAttribute('aria-expanded', 'false')
    await usuario.click(divida)
    expect(divida).toHaveAttribute('aria-expanded', 'true')
    expect(screen.getByRole('region', { name: 'Dívida parcelada' })).toBeInTheDocument()
    await usuario.click(divida)
    expect(screen.queryByRole('region', { name: 'Dívida parcelada' })).not.toBeInTheDocument()
  })

  it('o formulário fica fechado até ser pedido', async () => {
    logado()
    servidor((c) => cadastros(c) ?? [200, doMes])
    const usuario = abrir('/lancamentos')
    const novo = await screen.findByRole('button', { name: 'Novo lançamento' })
    expect(screen.queryByLabelText('Descrição')).not.toBeInTheDocument()
    await usuario.click(novo)
    expect(screen.getByLabelText('Descrição')).toBeInTheDocument()
    expect(screen.getByLabelText('Data')).toHaveFocus()
    await usuario.click(screen.getByRole('button', { name: 'Cancelar' }))
    expect(screen.queryByLabelText('Descrição')).not.toBeInTheDocument()
  })
})
