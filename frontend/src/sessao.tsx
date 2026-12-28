import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { chamarApi, ErroDeApi } from './api'
import { ContextoDaSessao, type Sessao } from './contextoDaSessao'

const CHAVE = 'financas.sessao'

function lerSessao(): Sessao | null {
  try {
    const guardada = JSON.parse(localStorage.getItem(CHAVE) ?? 'null') as Sessao | null
    return guardada?.token && guardada.usuario ? guardada : null
  } catch {
    return null
  }
}

export function ProvedorDeSessao({ children }: { children: ReactNode }) {
  const [sessao, setSessao] = useState<Sessao | null>(lerSessao)
  const [aviso, setAviso] = useState('')

  const entrar = useCallback((nova: Sessao) => {
    localStorage.setItem(CHAVE, JSON.stringify(nova))
    setAviso('')
    setSessao(nova)
  }, [])

  const sair = useCallback((mensagem = '') => {
    localStorage.removeItem(CHAVE)
    setAviso(mensagem)
    setSessao(null)
  }, [])

  // outra aba entrou ou saiu: esta acompanha, para não mostrar dados do usuário anterior
  useEffect(() => {
    const aoMudar = (evento: StorageEvent) => {
      if (evento.key === CHAVE || evento.key === null) setSessao(lerSessao())
    }
    window.addEventListener('storage', aoMudar)
    return () => window.removeEventListener('storage', aoMudar)
  }, [])

  const token = sessao?.token
  const api = useCallback(
    async <T,>(metodo: string, caminho: string, corpo?: unknown, sinal?: AbortSignal): Promise<T> => {
      try {
        return await chamarApi<T>(metodo, caminho, corpo, token, sinal)
      } catch (erro) {
        // uma resposta atrasada de uma sessão antiga não pode derrubar a atual
        if (erro instanceof ErroDeApi && erro.status === 401 && lerSessao()?.token === token) {
          sair('Sua sessão expirou. Entre de novo.')
        }
        throw erro
      }
    },
    [token, sair],
  )

  const valor = useMemo(() => ({ sessao, aviso, entrar, sair, api }), [sessao, aviso, entrar, sair, api])
  return <ContextoDaSessao.Provider value={valor}>{children}</ContextoDaSessao.Provider>
}
