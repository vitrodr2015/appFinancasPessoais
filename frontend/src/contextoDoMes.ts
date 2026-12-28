import { createContext, useContext } from 'react'

export type Meses = {
  /** Hoje e o mês atual vêm do relógio do servidor. */
  hoje: string
  atual: string
  meses: { valor: string; rotulo: string }[]
}

type Valor = {
  /** Nulo enquanto a pessoa não escolhe: vale o mês atual. */
  escolhido: string | null
  escolher: (mes: string) => void
}

export const ContextoDoMes = createContext<Valor | null>(null)

export function useMesEscolhido(): Valor {
  const valor = useContext(ContextoDoMes)
  if (!valor) throw new Error('useMesEscolhido precisa do ProvedorDoMes')
  return valor
}
