import { useState } from 'react'
import { Carregando, FalhaAoCarregar } from '../componentes/Avisos'
import { Selecao } from '../componentes/Campo'
import { Gaveta } from '../componentes/Gaveta'
import { GraficoDeLinhas } from '../componentes/GraficoDeLinhas'
import { Valores } from '../componentes/Valores'
import type { Meses } from '../contextoDoMes'
import { NATUREZAS } from '../estados'
import { formatarDecimal, formatarMes, formatarReais } from '../formatos'
import { useCarregar } from '../ganchos'

type Totais = {
  receitas: string
  despesas: string
  saldo: string
  reservaDoMes: string
  percentualPoupado: string | null
  saldoDaReserva: string
}

type Comparacao = { meta: string; realizado: string; diferenca: string }

type Relatorio = {
  ano: number
  meses: (Totais & { mes: string; barraReceitas: string; barraDespesas: string; barraReserva: string })[]
  total: Totais
  categorias: (Comparacao & { categoriaId: number; categoria: string })[]
  natureza: (Comparacao & { natureza: keyof typeof NATUREZAS })[]
}

const NOMES_CURTOS = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez']

export function Relatorios() {
  const carga = useCarregar<Meses>('/meses')
  return (
    <>
      <h1>Relatórios</h1>
      {carga.dados ? (
        <Escolha meses={carga.dados} />
      ) : carga.erro ? (
        <FalhaAoCarregar mensagem={carga.erro} aoTentar={carga.recarregar} />
      ) : (
        <Carregando />
      )}
    </>
  )
}

function Escolha({ meses }: { meses: Meses }) {
  const [ano, setAno] = useState(meses.atual.slice(0, 4))
  const anos = [...new Set(meses.meses.map((m) => m.valor.slice(0, 4)))].sort()
  return (
    <>
      <div className="seletor-de-mes">
        <Selecao rotulo="Ano" value={ano} opcoes={anos.map((a): [string, string] => [a, a])} aoMudar={setAno} />
      </div>
      <DoAno key={ano} ano={ano} />
    </>
  )
}

const itensDosTotais = (t: Totais, rotuloDaReserva: string): [string, string, boolean?][] => [
  ['Receitas', formatarReais(t.receitas)],
  ['Despesas', formatarReais(t.despesas)],
  ['Saldo após a reserva', formatarReais(t.saldo), t.saldo.startsWith('-')],
  ['Percentual poupado', t.percentualPoupado === null ? '—' : `${formatarDecimal(t.percentualPoupado)}%`],
  [rotuloDaReserva, formatarReais(t.reservaDoMes), t.reservaDoMes.startsWith('-')],
  ['Saldo da reserva', formatarReais(t.saldoDaReserva), t.saldoDaReserva.startsWith('-')],
]

const itensDaComparacao = (c: Comparacao): [string, string, boolean?][] => [
  ['Meta', formatarReais(c.meta)],
  ['Realizado', formatarReais(c.realizado)],
  ['Diferença (meta − realizado)', formatarReais(c.diferenca), c.diferenca.startsWith('-')],
]

function DoAno({ ano }: { ano: string }) {
  const carga = useCarregar<Relatorio>(`/relatorios?ano=${ano}`)
  if (carga.erro) return <FalhaAoCarregar mensagem={carga.erro} aoTentar={carga.recarregar} />
  if (!carga.dados) return <Carregando />
  const { total, meses, categorias, natureza } = carga.dados
  const mesesDoGrafico = meses.map((m) => ({
    chave: m.mes,
    rotulo: formatarMes(m.mes),
    curto: NOMES_CURTOS[Number(m.mes.slice(5)) - 1],
  }))
  const semMovimento = [total.receitas, total.despesas, total.reservaDoMes].every((v) => v === '0.00')

  return (
    <>
      {semMovimento && (
        <p className="cartao vazio">Nada registrado em {ano}. O que você lançar aparece aqui.</p>
      )}
      <section className="cartao totais" aria-labelledby="titulo-total">
        <h2 id="titulo-total">Total de {ano}</h2>
        <Valores itens={itensDosTotais(total, 'Reserva do ano')} />
      </section>

      <section className="cartao" aria-labelledby="titulo-grafico">
        <h2 id="titulo-grafico">Gráfico de receitas e despesas</h2>
        <GraficoDeLinhas
          meses={mesesDoGrafico}
          linhas={[
            {
              nome: 'Receitas',
              tom: 'receita',
              pontos: meses.map((m) => ({ valor: m.receitas, barra: m.barraReceitas })),
            },
            {
              nome: 'Despesas',
              tom: 'despesa',
              pontos: meses.map((m) => ({ valor: m.despesas, barra: m.barraDespesas })),
            },
          ]}
        />
        <small className="dica">Os meses que ainda não chegaram mostram o que já está previsto.</small>
      </section>

      <div className="gavetas">
        <Gaveta rotulo="Valores mês a mês">
          <section className="cartao" aria-labelledby="titulo-meses">
            <h2 id="titulo-meses">Mês a mês</h2>
            <ul className="ano">
              {meses.map((m) => (
                <li key={m.mes}>
                  <h3>{formatarMes(m.mes)}</h3>
                  <Valores itens={itensDosTotais(m, 'Reserva do mês')} />
                </li>
              ))}
            </ul>
          </section>
        </Gaveta>
        <Gaveta rotulo="Saldo da reserva">
          <section className="cartao" aria-labelledby="titulo-reserva">
            <h2 id="titulo-reserva">Gráfico do saldo da reserva</h2>
            <GraficoDeLinhas
              meses={mesesDoGrafico}
              linhas={[
                {
                  nome: 'Saldo',
                  tom: 'neutro',
                  pontos: meses.map((m) => ({ valor: m.saldoDaReserva, barra: m.barraReserva })),
                },
              ]}
            />
          </section>
        </Gaveta>
        <Gaveta rotulo="Despesas por categoria">
          <section className="cartao" aria-labelledby="titulo-categorias">
            <h2 id="titulo-categorias">Despesas por categoria no ano</h2>
            {categorias.length === 0 ? (
              <p className="vazio">Nenhuma categoria de despesa.</p>
            ) : (
              <ul className="ano">
                {categorias.map((c) => (
                  <li key={c.categoriaId}>
                    <h3>{c.categoria}</h3>
                    <Valores itens={itensDaComparacao(c)} />
                  </li>
                ))}
              </ul>
            )}
          </section>
        </Gaveta>
        <Gaveta rotulo="Fixos e variáveis">
          {natureza.map((n) => (
            <section key={n.natureza} className="cartao" aria-label={`${NATUREZAS[n.natureza]} no ano`}>
              <h2>{NATUREZAS[n.natureza]} no ano</h2>
              <Valores itens={itensDaComparacao(n)} />
            </section>
          ))}
        </Gaveta>
      </div>
    </>
  )
}
