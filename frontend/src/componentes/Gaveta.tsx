import { useEffect, useId, useRef, useState, type ReactNode } from 'react'

type Props = {
  /** Diz o que o botão abre. */
  rotulo: string
  /** Quando o mesmo rótulo se repete na tela, o nome completo para o leitor de tela. */
  nome?: string
  /** Botão cheio, para a ação principal da tela. */
  destaque?: boolean
  /** Sem estes dois, a gaveta cuida do próprio estado. */
  aberta?: boolean
  aoAlternar?: (aberta: boolean) => void
  children: ReactNode
}

/**
 * Botão que abre e fecha um trecho da tela e informa em que estado está (VIS-12 e VIS-13). O conteúdo só existe
 * enquanto está aberto.
 */
export function Gaveta({ rotulo, nome, destaque, aberta, aoAlternar, children }: Props) {
  const [propria, setPropria] = useState(false)
  const id = useId()
  const corpo = useRef<HTMLDivElement>(null)
  const pediu = useRef(false)
  const estaAberta = aberta ?? propria

  // traz o que abriu para a vista, só quando foi o próprio botão que pediu
  useEffect(() => {
    if (estaAberta && pediu.current) corpo.current?.scrollIntoView?.({ block: 'nearest' })
    pediu.current = false
  }, [estaAberta])

  return (
    <>
      <button
        type="button"
        className={destaque ? 'gaveta-botao' : 'gaveta-botao secundario'}
        aria-label={nome}
        aria-expanded={estaAberta}
        aria-controls={id}
        onClick={() => {
          pediu.current = !estaAberta
          setPropria(!estaAberta)
          aoAlternar?.(!estaAberta)
        }}
      >
        {rotulo}
      </button>
      <div ref={corpo} id={id} className="gaveta" hidden={!estaAberta}>
        {estaAberta && children}
      </div>
    </>
  )
}
