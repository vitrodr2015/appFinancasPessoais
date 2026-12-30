import { useEffect, useId, useRef, useState, type ReactNode } from 'react'

type Props = {
  titulo: string
  /** O que "Ver mais" abre; completa o nome do botão. */
  detalhe: string
  /** Sem amostra, o cartão começa recolhido: só o título e "Ver mais". */
  previa?: ReactNode
  children: ReactNode
}

/** VIS-17: cartão da tela inicial, com uma amostra e "Ver mais", que troca a amostra pelo detalhe (VIS-12). */
export function CartaoDoInicio({ titulo, detalhe, previa, children }: Props) {
  const [aberto, setAberto] = useState(false)
  const id = useId()
  const corpo = useRef<HTMLDivElement>(null)

  // traz o que abriu para a vista
  useEffect(() => {
    if (aberto) corpo.current?.scrollIntoView?.({ block: 'nearest' })
  }, [aberto])

  return (
    <section className={aberto ? 'destaque aberto' : 'destaque cartao'} aria-labelledby={`${id}-titulo`}>
      <div className="topo-do-destaque">
        <h2 id={`${id}-titulo`} className={aberto ? 'so-leitor' : undefined}>
          {titulo}
        </h2>
        <button
          type="button"
          className="ver-mais"
          aria-label={`${aberto ? 'Ver menos' : 'Ver mais'}: ${detalhe}`}
          aria-expanded={aberto}
          aria-controls={id}
          onClick={() => setAberto(!aberto)}
        >
          {aberto ? 'Ver menos' : 'Ver mais'}
        </button>
      </div>
      {!aberto && previa}
      <div ref={corpo} id={id} hidden={!aberto}>
        {aberto && children}
      </div>
    </section>
  )
}
