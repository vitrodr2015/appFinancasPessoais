import type { ReactNode } from 'react'
import { formatarData, formatarReais } from '../formatos'
import { TIPOS, type Lancamento } from '../lancamento'

export function ItemDeLancamento({ lancamento, children }: { lancamento: Lancamento; children?: ReactNode }) {
  const { descricao, data, categoria, tipo, formaPagamento, valor, observacao } = lancamento
  return (
    <li className="cartao">
      <div className="titulo-item">
        <strong>{descricao}</strong>
        <small>
          {formatarData(data)} · {categoria} ({TIPOS[tipo]}) · {formaPagamento}
        </small>
        {observacao && <small className="observacao">{observacao}</small>}
      </div>
      <span className="valor">{formatarReais(valor)}</span>
      {children}
    </li>
  )
}
