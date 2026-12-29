import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { useSessao } from '../contextoDaSessao'

/** Moldura dos textos que abrem com ou sem login. */
export function Documento({ titulo, children }: { titulo: string; children: ReactNode }) {
  const { sessao } = useSessao()
  return (
    <main className="documento">
      <p className="marca">Minhas finanças</p>
      <article className="cartao">
        <h1>{titulo}</h1>
        {children}
      </article>
      <p className="ligacoes">
        {sessao ? (
          <Link to="/visao-geral">Voltar ao app</Link>
        ) : (
          <>
            <Link to="/criar-conta">Criar conta</Link>
            <Link to="/entrar">Entrar</Link>
          </>
        )}
      </p>
    </main>
  )
}
