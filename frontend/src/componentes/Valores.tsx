import type { ReactNode } from 'react'

/** Pares de rótulo e valor. Valor comprido desce para a linha de baixo em vez de alargar a tela. */
export function Valores({ itens }: { itens: [string, ReactNode, boolean?][] }) {
  return (
    <dl className="resumo">
      {itens.map(([rotulo, valor, negativo]) => (
        <div key={rotulo} className="linha">
          <dt>{rotulo}</dt>
          <dd className={negativo ? 'negativo' : undefined}>{valor}</dd>
        </div>
      ))}
    </dl>
  )
}
