import { Link } from 'react-router'
import { ESTADOS, NATUREZAS, SELOS, tomDoEstado, type Estado } from '../estados'
import { formatarDecimal, formatarMes, formatarReais } from '../formatos'
import { Barra, Barras } from './Barras'
import { Valores } from './Valores'

export type Variacao = { valor: string; percentual: string | null }

type MetaNoIndicador = {
  categoriaId: number
  categoria: string
  meta: string
  realizado: string
  percentual: string | null
  estado: Estado
  barra: string
}

export type Graficos = {
  variacao: { mesAnterior: string; receitas: Variacao; despesas: Variacao }
  historico: { mes: string; receitas: string; despesas: string; barraReceitas: string; barraDespesas: string }[]
  despesasPorCategoria: {
    categoriaId: number
    categoria: string
    total: string
    percentual: string
    barra: string
    /** VIS-17: trecho desta categoria na rosca, de 0 a 100. */
    inicio: string
    fatia: string
  }[]
  /** VIS-17: o que passa das maiores, já somado; nulo quando todas cabem na amostra. */
  demaisDespesas: { quantidade: number; total: string; percentual: string } | null
  indicadores: {
    metaDeGastos: { meta: string; realizado: string; percentual: string | null; estado: Estado; barra: string }
    reserva: {
      meta: string | null
      guardado: string
      falta: string | null
      cobertura: string | null
      percentual: string | null
      barra: string
    }
    categorias: MetaNoIndicador[]
    /** As que têm meta ou gasto, da mais urgente para a menos. */
    emDestaque: MetaNoIndicador[]
  }
  natureza: {
    natureza: keyof typeof NATUREZAS
    meta: string
    realizado: string
    diferenca: string
    barraMeta: string
    barraRealizado: string
  }[]
}

const porCento = (valor: string | null) => (valor === null ? '—' : `${formatarDecimal(valor)}%`)
const reais = (valor: string | null) => (valor === null ? '—' : formatarReais(valor))

/** O servidor manda o sinal de menos; o de mais é só apresentação. */
const comSinal = (valor: string, texto: string) => (/[1-9]/.test(valor) && !valor.startsWith('-') ? `+${texto}` : texto)

/** VIS-03. */
export function TextoDaVariacao({ variacao, mesAnterior }: { variacao: Variacao; mesAnterior: string }) {
  const { valor, percentual } = variacao
  return (
    <small className="dica variacao">
      Contra {formatarMes(mesAnterior)}: {comSinal(valor, formatarReais(valor))} (
      {percentual === null ? '—' : comSinal(percentual, porCento(percentual))})
    </small>
  )
}

/** VIS-04. */
export function Historico({ historico }: Pick<Graficos, 'historico'>) {
  return (
    <section className="cartao" aria-labelledby="titulo-historico">
      <h2 id="titulo-historico">Receitas e despesas em 12 meses</h2>
      <Barras
        itens={historico.map((m) => ({
          chave: m.mes,
          rotulo: formatarMes(m.mes),
          series: [
            { nome: 'Receitas', valor: m.receitas, barra: m.barraReceitas, tom: 'receita' },
            { nome: 'Despesas', valor: m.despesas, barra: m.barraDespesas, tom: 'despesa' },
          ],
        }))}
      />
    </section>
  )
}

/** VIS-05. */
export function DespesasPorCategoria({ despesasPorCategoria }: Pick<Graficos, 'despesasPorCategoria'>) {
  return (
    <section className="cartao" aria-labelledby="titulo-despesas-categoria">
      <h2 id="titulo-despesas-categoria">Despesas por categoria</h2>
      {despesasPorCategoria.length === 0 ? (
        <p className="vazio">Sem despesas neste mês.</p>
      ) : (
        <ul className="barras">
          {despesasPorCategoria.map((d) => (
            <li key={d.categoriaId} className="serie">
              <span>
                {d.categoria}: {formatarReais(d.total)} ({porCento(d.percentual)})
              </span>
              <Barra tamanho={d.barra} tom="despesa" />
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

/** VIS-06. */
export function MetasEReserva({ indicadores }: Pick<Graficos, 'indicadores'>) {
  const { metaDeGastos, reserva, categorias } = indicadores

  return (
    <>
      <section className="cartao" aria-labelledby="titulo-meta-de-gastos">
        <h2 id="titulo-meta-de-gastos">Meta de gastos</h2>
        <p>
          <span className={SELOS[metaDeGastos.estado]}>{ESTADOS[metaDeGastos.estado]}</span>
        </p>
        <Valores
          itens={[
            ['Total das metas', formatarReais(metaDeGastos.meta)],
            ['Realizado', formatarReais(metaDeGastos.realizado)],
            ['Percentual usado', porCento(metaDeGastos.percentual)],
          ]}
        />
        <Barra tamanho={metaDeGastos.barra} tom={tomDoEstado(metaDeGastos.estado)} />
      </section>

      <section className="cartao" aria-labelledby="titulo-indicador-reserva">
        <h2 id="titulo-indicador-reserva">Reserva de emergência</h2>
        {reserva.meta === null && (
          <p className="vazio">Sem despesas nos 3 meses anteriores, ainda não há meta para a reserva.</p>
        )}
        <Valores
          itens={[
            ['Guardado', formatarReais(reserva.guardado), reserva.guardado.startsWith('-')],
            ['Meta', reais(reserva.meta)],
            ['Percentual alcançado', porCento(reserva.percentual)],
            ['Falta', reais(reserva.falta)],
            ['Cobertura em meses', reserva.cobertura === null ? '—' : formatarDecimal(reserva.cobertura)],
          ]}
        />
        <Barra tamanho={reserva.barra} tom="neutro" />
      </section>

      <section className="cartao" aria-labelledby="titulo-metas-categoria">
        <h2 id="titulo-metas-categoria">Metas por categoria</h2>
        {categorias.length === 0 ? (
          <p className="vazio">
            Nenhuma categoria de despesa. <Link to="/metas">Ver as metas</Link>.
          </p>
        ) : (
          <ul className="barras">
            {categorias.map((c) => (
              <li key={c.categoriaId} className="serie">
                <span>
                  <strong>{c.categoria}</strong> <span className={SELOS[c.estado]}>{ESTADOS[c.estado]}</span>
                </span>
                <span>
                  {formatarReais(c.realizado)} de {formatarReais(c.meta)} ({porCento(c.percentual)})
                </span>
                <Barra tamanho={c.barra} tom={tomDoEstado(c.estado)} />
              </li>
            ))}
          </ul>
        )}
      </section>
    </>
  )
}

/** VIS-07. */
export function FixosEVariaveis({ natureza }: Pick<Graficos, 'natureza'>) {
  return (
    <section className="cartao" aria-labelledby="titulo-natureza">
      <h2 id="titulo-natureza">Fixos e variáveis: meta e realizado</h2>
      <Barras
        itens={natureza.map((n) => ({
          chave: n.natureza,
          rotulo: NATUREZAS[n.natureza],
          series: [
            { nome: 'Meta', valor: n.meta, barra: n.barraMeta, tom: 'neutro' },
            { nome: 'Realizado', valor: n.realizado, barra: n.barraRealizado, tom: 'despesa' },
          ],
        }))}
      />
    </section>
  )
}
