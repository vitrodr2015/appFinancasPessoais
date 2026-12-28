import type { ReactNode } from 'react'

/** Moldura das telas de quem ainda não entrou. */
export function TelaDeAcesso({ titulo, children }: { titulo: string; children: ReactNode }) {
  return (
    <main className="acesso">
      <p className="marca">Minhas finanças</p>
      <div className="cartao">
        <h1>{titulo}</h1>
        {children}
      </div>
    </main>
  )
}
