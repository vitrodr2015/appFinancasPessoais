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
