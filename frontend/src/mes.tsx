import { useMemo, useState, type ReactNode } from 'react'
import { ContextoDoMes } from './contextoDoMes'

/** Guarda o mês escolhido, o mesmo para a visão geral e os lançamentos. */
export function ProvedorDoMes({ children }: { children: ReactNode }) {
  const [escolhido, setEscolhido] = useState<string | null>(null)
  const valor = useMemo(() => ({ escolhido, escolher: setEscolhido }), [escolhido])
  return <ContextoDoMes.Provider value={valor}>{children}</ContextoDoMes.Provider>
}
