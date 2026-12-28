import type { ReactNode } from 'react'
import { formatarData, formatarMes, formatarReais } from '../formatos'
import { TIPOS, type Lancamento } from '../lancamento'

export function ItemDeLancamento({ lancamento, children }: { lancamento: Lancamento; children?: ReactNode }) {
  const { descricao, data, categoria, tipo, formaPagamento, valor, observacao, faturaVenceEm, contaEm } =
    lancamento
  return (
    <li className="cartao">
      <div className="titulo-item">
        <strong>{descricao}</strong>
        <small>
          {formatarData(data)} · {categoria} ({TIPOS[tipo]}) · {formaPagamento}
        </small>
        <small>
          {faturaVenceEm
            ? `Fatura que vence em ${formatarData(faturaVenceEm)}: entra em ${formatarMes(contaEm)}`
            : `Entra em ${formatarMes(contaEm)}`}
        </small>
        {observacao && <small className="observacao">{observacao}</small>}
      </div>
      <span className="valor">{formatarReais(valor)}</span>
      {children}
    </li>
  )
}
