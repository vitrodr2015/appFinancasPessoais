import { ESTADOS, SELOS, tomDoEstado } from '../estados'
import { formatarData, formatarDecimal, formatarReais } from '../formatos'
import { inicial, MAIORES } from '../inicial'
import { classeDoTipo, type Lancamento } from '../lancamento'
import { Barra } from './Barras'
import { SeloExemplo } from './Exemplos'
import type { Graficos } from './GraficosDoPainel'
import { Rosca } from './Rosca'

/** As amostras dos cartões da tela inicial (VIS-17). Os mesmos números do detalhe, já prontos do servidor. */

export function PreviaDasFaturas({
  faturas,
}: {
  faturas: { formaPagamentoId: number; cartao: string; venceEm: string; total: string }[]
}) {
  if (faturas.length === 0) return <p className="vazio">Nenhum cartão cadastrado.</p>
  return (
    <ul className="linhas">
      {faturas.map((f, i) => (
        <li key={f.formaPagamentoId} {...inicial(f.cartao, i)}>
          <span className="nome">
            <strong>{f.cartao}</strong>
            <small>vence em {formatarData(f.venceEm)}</small>
          </span>
          <strong className="valor gasto">{formatarReais(f.total)}</strong>
        </li>
      ))}
    </ul>
  )
}

/** Cabem poucas na amostra: as primeiras da ordem de urgência do servidor. */
const METAS_NA_AMOSTRA = 4

export function PreviaDasMetas({ emDestaque }: { emDestaque: Graficos['indicadores']['emDestaque'] }) {
  const comMeta = emDestaque.slice(0, METAS_NA_AMOSTRA)
  if (comMeta.length === 0) return <p className="vazio">Sem metas neste mês.</p>
  return (
    <ul className="metas">
      {comMeta.map((c) => (
        <li key={c.categoriaId}>
          <strong>{c.categoria}</strong>
          {c.estado !== 'DENTRO' && <span className={SELOS[c.estado]}>{ESTADOS[c.estado]}</span>}
          <span className="de">
            {formatarReais(c.realizado)} de {formatarReais(c.meta)}
          </span>
          <Barra tamanho={c.barra} tom={tomDoEstado(c.estado)} />
        </li>
      ))}
    </ul>
  )
}

export function PreviaDosGastos({
  despesasPorCategoria,
  demaisDespesas,
  total,
}: {
  despesasPorCategoria: Graficos['despesasPorCategoria']
  demaisDespesas: Graficos['demaisDespesas']
  total: string
}) {
  if (despesasPorCategoria.length === 0) return <p className="vazio">Sem despesas neste mês.</p>
  return (
    <>
      <Rosca fatias={despesasPorCategoria} total={formatarReais(total)} />
      <ul className="linhas">
        {despesasPorCategoria.slice(0, MAIORES).map((d, i) => (
          <li key={d.categoriaId} {...inicial(d.categoria, i)}>
            <span className="nome">
              <strong>{d.categoria}</strong>
              <small>{formatarDecimal(d.percentual)}% dos gastos</small>
            </span>
            <strong className="valor">{formatarReais(d.total)}</strong>
          </li>
        ))}
        {demaisDespesas && (
          <li {...inicial('+', 'demais')}>
            <span className="nome">
              <strong>Demais categorias ({demaisDespesas.quantidade})</strong>
              <small>{formatarDecimal(demaisDespesas.percentual)}% dos gastos</small>
            </span>
            <strong className="valor">{formatarReais(demaisDespesas.total)}</strong>
          </li>
        )}
      </ul>
    </>
  )
}

export function PreviaDosLancamentos({ recentes }: { recentes: Lancamento[] }) {
  if (recentes.length === 0) return <p className="vazio">Nada lançado neste mês.</p>
  return (
    <ul className="linhas">
      {recentes.map((l) => (
        <li key={l.id} {...inicial(l.descricao, l.tipo === 'RECEITA' ? 'receita' : l.categoriaId)}>
          <span className="nome">
            <strong>{l.descricao}</strong>
            <small>
              {formatarData(l.data)} · {l.categoria} {l.exemplo && <SeloExemplo />}
            </small>
          </span>
          <strong className={`valor ${classeDoTipo(l.tipo)}`}>{formatarReais(l.valor)}</strong>
        </li>
      ))}
    </ul>
  )
}
