import { Link } from 'react-router'
import { Carregando, FalhaAoCarregar } from '../componentes/Avisos'
import { Barra } from '../componentes/Barras'
import { ComMes } from '../componentes/ComMes'
import { Gaveta } from '../componentes/Gaveta'
import { Valores } from '../componentes/Valores'
import { ESTADOS, NATUREZAS, SELOS, tomDoEstado, type Estado } from '../estados'
import { formatarDecimal, formatarMes, formatarReais } from '../formatos'
import { useCarregar } from '../ganchos'
import { inicial } from '../inicial'

type Categoria = {
  categoriaId: number
  categoria: string
  ativa: boolean
  meta: string
  media: string | null
  realizado: string
  percentual: string | null
  estado: Estado
  parcelas: string
  livre: string
  barra: string
}

type Dados = {
  fechamento: {
    situacao: 'FECHA' | 'SOBRA' | 'PASSA'
    renda: string
    aporte: string
    metas: string
    diferenca: string
    mensagem: string
  }
  categorias: Categoria[]
  reserva: {
    media: string | null
    mesesDesejados: number
    meta: string | null
    guardado: string
    falta: string | null
    mesesParaCompletar: number | null
    previsao: string | null
    cobertura: string | null
  }
  natureza: { natureza: 'FIXA' | 'VARIAVEL'; meta: string; realizado: string; diferenca: string }[]
}

const SEM_VALOR = '—'
const reais = (valor: string | null) => (valor === null ? SEM_VALOR : formatarReais(valor))
const negativo = (valor: string) => valor.startsWith('-')

export function Conferencia() {
  return (
    <>
      <h1>Conferência</h1>
      <p className="dica linha-fina">
        O planejado em <Link to="/metas">Metas</Link> contra o que aconteceu.
      </p>
      <ComMes>{(mes) => <DoMes mes={mes} />}</ComMes>
    </>
  )
}

function DoMes({ mes }: { mes: string }) {
  const carga = useCarregar<Dados>(`/conferencia?mes=${mes}`)
  if (carga.erro) return <FalhaAoCarregar mensagem={carga.erro} aoTentar={carga.recarregar} />
  if (!carga.dados) return <Carregando />
  const { fechamento, categorias, reserva, natureza } = carga.dados

  return (
    <>
      <section className="cartao" aria-labelledby="titulo-fechamento">
        <h2 id="titulo-fechamento">As contas fecham?</h2>
        <p className={`aviso ${fechamento.situacao === 'FECHA' ? 'aviso-sucesso' : 'aviso-erro'}`}>
          {fechamento.mensagem}
        </p>
        <Valores
          itens={[
            ['Renda', formatarReais(fechamento.renda)],
            ['A guardar', formatarReais(fechamento.aporte)],
            ['Total das metas', formatarReais(fechamento.metas)],
            ['Diferença', formatarReais(fechamento.diferenca), negativo(fechamento.diferenca)],
          ]}
        />
      </section>

      <div className="gavetas">
        <Gaveta rotulo="Reserva de emergência">
          <section className="cartao" aria-labelledby="titulo-reserva">
            <h2 id="titulo-reserva">Reserva de emergência</h2>
            {reserva.media === null && (
              <p className="vazio">
                Não há despesas nos 3 meses anteriores a este, então ainda não dá para calcular a meta da reserva.
              </p>
            )}
            <Valores
              itens={[
                ['Média de despesa', reais(reserva.media)],
                [`Meta (${reserva.mesesDesejados} meses)`, reais(reserva.meta)],
                ['Guardado', formatarReais(reserva.guardado), negativo(reserva.guardado)],
                ['Falta', reais(reserva.falta)],
                ['Meses para completar', reserva.mesesParaCompletar ?? SEM_VALOR],
                ['Previsão', reserva.previsao === null ? SEM_VALOR : formatarMes(reserva.previsao)],
                ['Cobertura em meses', reserva.cobertura === null ? SEM_VALOR : formatarDecimal(reserva.cobertura)],
              ]}
            />
          </section>
        </Gaveta>
        <Gaveta rotulo="Fixos e variáveis">
          {natureza.map((n) => (
            <section key={n.natureza} className="cartao" aria-label={NATUREZAS[n.natureza]}>
              <h2>{NATUREZAS[n.natureza]}</h2>
              <Valores
                itens={[
                  ['Meta', formatarReais(n.meta)],
                  ['Realizado', formatarReais(n.realizado)],
                  ['Diferença', formatarReais(n.diferenca), negativo(n.diferenca)],
                ]}
              />
            </section>
          ))}
        </Gaveta>
      </div>

      <section aria-labelledby="titulo-categorias">
        <h2 id="titulo-categorias">Por categoria</h2>
        {categorias.length === 0 ? (
          <p className="cartao vazio">
            Nenhuma categoria de despesa para conferir. <Link to="/categorias">Cadastre uma categoria</Link>.
          </p>
        ) : (
          <ul className="lista colunas compacta">
            {categorias.map((c) => (
              <li key={c.categoriaId} className={c.ativa ? 'cartao' : 'cartao inativa'}>
                <div className="titulo-item" {...inicial(c.categoria, c.categoriaId)}>
                  <strong>{c.categoria}</strong>
                  <span className={SELOS[c.estado]}>{ESTADOS[c.estado]}</span>
                  {!c.ativa && <span className="selo">Inativa</span>}
                </div>
                <span className="de">
                  {formatarReais(c.realizado)} de {formatarReais(c.meta)}
                </span>
                <Barra tamanho={c.barra} tom={tomDoEstado(c.estado)} />
                <Gaveta rotulo="Detalhar" nome={`Detalhar ${c.categoria}`}>
                  <Valores
                    itens={[
                      ['Meta', formatarReais(c.meta)],
                      ['Média de 3 meses', reais(c.media)],
                      ['Realizado', formatarReais(c.realizado)],
                      ['Percentual da meta', c.percentual === null ? SEM_VALOR : `${formatarDecimal(c.percentual)}%`],
                      ['Tomado por parcelas', formatarReais(c.parcelas)],
                      ['Livre da meta', formatarReais(c.livre), negativo(c.livre)],
                    ]}
                  />
                </Gaveta>
              </li>
            ))}
          </ul>
        )}
      </section>
    </>
  )
}
