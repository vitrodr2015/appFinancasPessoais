import { useCallback, useEffect, useState, useSyncExternalStore } from 'react'
import { comoErroDeApi, type Campos } from './api'
import { useSessao } from './contextoDaSessao'

type Carga<T> = { dados: T | null; erro: string }

/** Busca os dados de uma tela. Enquanto não há dados nem erro, está carregando. */
export function useCarregar<T>(caminho: string) {
  const { api } = useSessao()
  const [carga, setCarga] = useState<Carga<T>>({ dados: null, erro: '' })
  const [tentativa, setTentativa] = useState(0)

  useEffect(() => {
    const controle = new AbortController()
    api<T>('GET', caminho, undefined, controle.signal).then(
      (dados) => {
        if (!controle.signal.aborted) setCarga({ dados, erro: '' })
      },
      (erro) => {
        if (!controle.signal.aborted) setCarga((atual) => ({ ...atual, erro: comoErroDeApi(erro).message }))
      },
    )
    return () => controle.abort()
  }, [api, caminho, tentativa])

  const recarregar = useCallback(() => {
    setCarga((atual) => ({ ...atual, erro: '' }))
    setTentativa((n) => n + 1)
  }, [])
  const definir = useCallback((dados: T) => setCarga({ dados, erro: '' }), [])

  return { ...carga, recarregar, definir }
}

/** Estado de um envio: em andamento, erro geral e erros por campo. */
export function useEnvio() {
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState('')
  const [campos, setCampos] = useState<Campos>({})

  const limpar = useCallback(() => {
    setErro('')
    setCampos({})
  }, [])

  const enviar = useCallback(
    async (acao: () => Promise<void>) => {
      limpar()
      setEnviando(true)
      try {
        await acao()
      } catch (falha) {
        const erroDaApi = comoErroDeApi(falha)
        setErro(erroDaApi.message)
        setCampos(erroDaApi.campos)
      } finally {
        setEnviando(false)
      }
    },
    [limpar],
  )

  return { enviando, erro, campos, enviar, limpar }
}

/** Mesma largura em que o estilo passa de celular para computador. */
const CELULAR = '(max-width: 47.99rem)'

function observarLargura(aoMudar: () => void) {
  const consulta = window.matchMedia?.(CELULAR)
  consulta?.addEventListener('change', aoMudar)
  return () => consulta?.removeEventListener('change', aoMudar)
}

/** VIS-16: a navegação é outra no celular. Sem suporte à consulta (nos testes de unidade), vale o computador. */
export const useCelular = () =>
  useSyncExternalStore(observarLargura, () => window.matchMedia?.(CELULAR).matches ?? false)
