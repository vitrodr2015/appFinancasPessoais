import { createContext, useContext } from 'react'

export type Usuario = { id: number; nome: string; email: string }
export type Sessao = { token: string; expiraEm: string; usuario: Usuario }

type Valor = {
  sessao: Sessao | null
  /** Explica por que a pessoa voltou para a tela de entrada. */
  aviso: string
  entrar: (sessao: Sessao) => void
  sair: (mensagem?: string) => void
  api: <T>(metodo: string, caminho: string, corpo?: unknown, sinal?: AbortSignal) => Promise<T>
}

export const ContextoDaSessao = createContext<Valor | null>(null)

export function useSessao(): Valor {
  const valor = useContext(ContextoDaSessao)
  if (!valor) throw new Error('useSessao precisa do ProvedorDeSessao')
  return valor
}
