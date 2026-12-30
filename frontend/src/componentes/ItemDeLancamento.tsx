import type { ReactNode } from 'react'
import { formatarData, formatarMes, formatarReais } from '../formatos'
import { TIPOS, type Lancamento } from '../lancamento'
import { SeloExemplo } from './Exemplos'

/** Valor muito comprido desce para a própria linha em vez de espremer o nome. */
const classeDoValor = (texto: string) => (texto.length > 16 ? 'valor longo' : 'valor')

export function ItemDeLancamento({ lancamento, children }: { lancamento: Lancamento; children?: ReactNode }) {
  const { descricao, data, categoria, tipo, formaPagamento, valor, observacao, faturaVenceEm, contaEm, exemplo } =
    lancamento
  return (
    <li className="cartao">
      <div className="titulo-item">
        <strong>{descricao}</strong>
        {exemplo && <SeloExemplo />}
        <small>
          {formatarData(data)} · {categoria} ({TIPOS[tipo]}) · {formaPagamento} ·{' '}
          {exemplo
            ? 'Não entra em nenhuma conta.'
            : faturaVenceEm
              ? `Fatura que vence em ${formatarData(faturaVenceEm)}: entra em ${formatarMes(contaEm)}`
              : `Entra em ${formatarMes(contaEm)}`}
        </small>
      </div>
      <span className={classeDoValor(formatarReais(valor))}>{formatarReais(valor)}</span>
      {observacao && (
        <details className="extra">
          <summary>Observação</summary>
          <p className="observacao">{observacao}</p>
        </details>
      )}
      {children}
    </li>
  )
}
