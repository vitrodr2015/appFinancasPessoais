import type { ReactNode } from 'react'
import { formatarData, formatarMes, formatarReais } from '../formatos'
import { inicial } from '../inicial'
import { classeDoTipo, TIPOS, type Lancamento, type Tipo } from '../lancamento'
import { SeloExemplo } from './Exemplos'

/** Valor muito comprido desce para a própria linha em vez de espremer o nome. */
const classeDoValor = (texto: string, tipo: Tipo) =>
  ['valor', classeDoTipo(tipo), texto.length > 16 && 'longo'].filter(Boolean).join(' ')

export function ItemDeLancamento({ lancamento, children }: { lancamento: Lancamento; children?: ReactNode }) {
  const { descricao, data, categoria, tipo, formaPagamento, valor, observacao, faturaVenceEm, contaEm, exemplo } =
    lancamento
  return (
    <li className="cartao">
      <div
        className="titulo-item"
        {...inicial(descricao, tipo === 'RECEITA' ? 'receita' : lancamento.categoriaId)}
      >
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
      <span className={classeDoValor(formatarReais(valor), tipo)}>{formatarReais(valor)}</span>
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
