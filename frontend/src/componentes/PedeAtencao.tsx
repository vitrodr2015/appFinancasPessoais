import { useState } from 'react'
import { ESTADOS, SELOS, type Estado } from '../estados'
import { formatarData, formatarReais } from '../formatos'

/** VIS-12: já vem filtrado e em ordem do servidor. */
export type Atencao = {
  faturas: { formaPagamentoId: number; cartao: string; venceEm: string; total: string }[]
  categorias: { categoriaId: number; categoria: string; estado: Estado; realizado: string; meta: string }[]
  atrasadas: { parcelamentoId: number; descricao: string; vencimento: string; valor: string }[]
}

/** No celular o estilo deixa só o primeiro de cada grupo à vista, para o mês caber na tela. */
const PRINCIPAIS = 2

type Item = { chave: string; nome: string; detalhe: string; estado?: Estado; valor: string }

export function PedeAtencao({ atencao }: { atencao: Atencao }) {
  const { faturas, categorias, atrasadas } = atencao
  const nada = faturas.length === 0 && categorias.length === 0 && atrasadas.length === 0

  return (
    <section className={nada ? 'cartao atencoes' : 'cartao atencoes ha-atencao'} aria-labelledby="titulo-atencao">
      <h2 id="titulo-atencao">Pede atenção</h2>
      {nada ? (
        <p className="vazio">Nada por enquanto: sem faturas, metas estouradas ou parcelas atrasadas.</p>
      ) : (
        <div className="grupos">
          <Grupo
            titulo="Faturas do mês"
            todos="as faturas"
            itens={faturas.map((f) => ({
              chave: String(f.formaPagamentoId),
              nome: f.cartao,
              detalhe: `vence em ${formatarData(f.venceEm)}`,
              valor: f.total,
            }))}
          />
          <Grupo
            titulo="Metas no limite"
            todos="as categorias"
            itens={categorias.map((c) => ({
              chave: String(c.categoriaId),
              nome: c.categoria,
              detalhe: `meta ${formatarReais(c.meta)}`,
              estado: c.estado,
              valor: c.realizado,
            }))}
          />
          <Grupo
            titulo="Parcelas atrasadas"
            todos="as parcelas atrasadas"
            itens={atrasadas.map((p) => ({
              chave: `${p.parcelamentoId} ${p.descricao}`,
              nome: p.descricao,
              detalhe: `venceu em ${formatarData(p.vencimento)}`,
              valor: p.valor,
            }))}
          />
        </div>
      )}
    </section>
  )
}

function Grupo({ titulo, todos, itens }: { titulo: string; todos: string; itens: Item[] }) {
  const [aberto, setAberto] = useState(false)
  if (itens.length === 0) return null

  return (
    <div className="grupo">
      <div className="titulo-grupo">
        <h3>{titulo}</h3>
        {itens.length > 1 && (
          <button
            type="button"
            // com só os principais, o botão só faz falta onde o segundo fica escondido
            className={itens.length > PRINCIPAIS ? 'secundario' : 'secundario so-no-celular'}
            aria-label={aberto ? `Ver menos ${todos}` : `Ver todas (${itens.length}) ${todos}`}
            aria-expanded={aberto}
            onClick={() => setAberto(!aberto)}
          >
            {aberto ? 'Ver menos' : `Ver todas (${itens.length})`}
          </button>
        )}
      </div>
      <ul className={aberto ? 'itens-de-atencao abertos' : 'itens-de-atencao'}>
        {(aberto ? itens : itens.slice(0, PRINCIPAIS)).map((item) => (
          <li key={item.chave}>
            <span className="nome" title={item.nome}>
              {item.nome}
            </span>
            <strong className="valor">{formatarReais(item.valor)}</strong>
            <small>
              {item.estado && <span className={SELOS[item.estado]}>{ESTADOS[item.estado]}</span>} {item.detalhe}
            </small>
          </li>
        ))}
      </ul>
    </div>
  )
}
