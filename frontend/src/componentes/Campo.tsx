import { useId, type InputHTMLAttributes, type ReactNode, type SelectHTMLAttributes, type TextareaHTMLAttributes } from 'react'

type Moldura = {
  rotulo: string
  erro?: string
  dica?: string
}

function Moldado({
  rotulo,
  erro,
  dica,
  children,
}: Moldura & { children: (id: string, descricao: string | undefined) => ReactNode }) {
  const id = useId()
  const descricao = [dica && `${id}-dica`, erro && `${id}-erro`].filter(Boolean).join(' ') || undefined
  return (
    <div className="campo">
      <label htmlFor={id}>{rotulo}</label>
      {children(id, descricao)}
      {dica && (
        <small id={`${id}-dica`} className="dica">
          {dica}
        </small>
      )}
      {erro && (
        <small id={`${id}-erro`} className="erro-campo">
          {erro}
        </small>
      )}
    </div>
  )
}

export function Campo({
  rotulo,
  erro,
  dica,
  aoMudar,
  ...resto
}: Moldura & { aoMudar: (valor: string) => void } & InputHTMLAttributes<HTMLInputElement>) {
  return (
    <Moldado rotulo={rotulo} erro={erro} dica={dica}>
      {(id, descricao) => (
        <input
          id={id}
          aria-describedby={descricao}
          aria-invalid={erro ? true : undefined}
          onChange={(e) => aoMudar(e.target.value)}
          {...resto}
        />
      )}
    </Moldado>
  )
}

export function Selecao({
  rotulo,
  erro,
  dica,
  aoMudar,
  opcoes,
  ...resto
}: Moldura & {
  aoMudar: (valor: string) => void
  /** Em lista quando a ordem importa e as chaves são números, que um objeto reordenaria. */
  opcoes: Record<string, string> | [string, string][]
} & SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <Moldado rotulo={rotulo} erro={erro} dica={dica}>
      {(id, descricao) => (
        <select
          id={id}
          aria-describedby={descricao}
          aria-invalid={erro ? true : undefined}
          onChange={(e) => aoMudar(e.target.value)}
          {...resto}
        >
          {(Array.isArray(opcoes) ? opcoes : Object.entries(opcoes)).map(([valor, texto]) => (
            <option key={valor} value={valor}>
              {texto}
            </option>
          ))}
        </select>
      )}
    </Moldado>
  )
}

export function AreaDeTexto({
  rotulo,
  erro,
  dica,
  aoMudar,
  ...resto
}: Moldura & { aoMudar: (valor: string) => void } & TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return (
    <Moldado rotulo={rotulo} erro={erro} dica={dica}>
      {(id, descricao) => (
        <textarea
          id={id}
          aria-describedby={descricao}
          aria-invalid={erro ? true : undefined}
          onChange={(e) => aoMudar(e.target.value)}
          {...resto}
        />
      )}
    </Moldado>
  )
}

export function Marcacao({
  rotulo,
  erro,
  dica,
  aoMudar,
  ...resto
}: Moldura & { aoMudar: (marcado: boolean) => void } & InputHTMLAttributes<HTMLInputElement>) {
  const id = useId()
  const descricao = [dica && `${id}-dica`, erro && `${id}-erro`].filter(Boolean).join(' ') || undefined
  return (
    <div className="campo">
      <div className="marcacao">
        <input
          id={id}
          type="checkbox"
          aria-describedby={descricao}
          aria-invalid={erro ? true : undefined}
          onChange={(e) => aoMudar(e.target.checked)}
          {...resto}
        />
        <label htmlFor={id}>{rotulo}</label>
      </div>
      {dica && (
        <small id={`${id}-dica`} className="dica">
          {dica}
        </small>
      )}
      {erro && (
        <small id={`${id}-erro`} className="erro-campo">
          {erro}
        </small>
      )}
    </div>
  )
}
