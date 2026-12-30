import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { Carregando, FalhaAoCarregar } from '../componentes/Avisos'
import { ComMes } from '../componentes/ComMes'
import { DividaParcelada, type Divida } from '../componentes/DividaParcelada'
import { AvisoDeUso } from '../componentes/Exemplos'
import { Gaveta } from '../componentes/Gaveta'
import {
  DespesasPorCategoria,
  FixosEVariaveis,
  Historico,
  MetasEReserva,
  TextoDaVariacao,
  type Graficos,
  type Variacao,
} from '../componentes/GraficosDoPainel'
import { ItemDeLancamento } from '../componentes/ItemDeLancamento'
import { ItensAutomaticos } from '../componentes/ItensAutomaticos'
import { PedeAtencao, type Atencao } from '../componentes/PedeAtencao'
import { formatarData, formatarReais } from '../formatos'
import { useCarregar } from '../ganchos'
import type { ItemAutomatico, Lancamento } from '../lancamento'

type Painel = Graficos & {
  primeiroUso: boolean
  temExemplos: boolean
  receitas: string
  despesas: string
  guardado: string
  retirado: string
  reservaDoMes: string
  saldo: string
  quantidade: number
  recentes: Lancamento[]
  automaticos: ItemAutomatico[]
  divida: Divida
  faturas: { formaPagamentoId: number; cartao: string; venceEm: string; total: string }[]
  atencao: Atencao
}

export function VisaoGeral() {
  return (
    <>
      <div className="cabecalho">
        <h1>Visão geral</h1>
        <Link className="botao" to="/lancamentos?novo=1">
          Novo lançamento
        </Link>
      </div>
      <ComMes>{(mes) => <Resumo mes={mes} />}</ComMes>
    </>
  )
}

/** VIS-12: o essencial do mês em uma tela; o restante abre pelos botões de detalhar. */
function Resumo({ mes }: { mes: string }) {
  const carga = useCarregar<Painel>(`/painel?mes=${mes}`)
  if (carga.erro) return <FalhaAoCarregar mensagem={carga.erro} aoTentar={carga.recarregar} />
  if (!carga.dados) return <Carregando />
  const painel = carga.dados
  const variacao = (v: Variacao) => <TextoDaVariacao variacao={v} mesAnterior={painel.variacao.mesAnterior} />

  return (
    <>
      <AvisoDeUso primeiroUso={painel.primeiroUso} temExemplos={painel.temExemplos} aoMudar={carga.recarregar} />

      <div className="indicadores">
        <Indicador titulo="Receitas" valor={painel.receitas}>
          {variacao(painel.variacao.receitas)}
        </Indicador>
        <Indicador titulo="Despesas" valor={painel.despesas}>
          {variacao(painel.variacao.despesas)}
        </Indicador>
        <Indicador titulo="Saldo após a reserva" valor={painel.saldo} />
        <Indicador titulo="Reserva do mês" valor={painel.reservaDoMes} />
      </div>

      <PedeAtencao atencao={painel.atencao} />

      <section aria-labelledby="titulo-detalhar">
        <h2 id="titulo-detalhar" className="so-leitor">
          Detalhar o mês
        </h2>
        <div className="gavetas">
          <Gaveta rotulo="Resumo e recentes">
            <ResumoERecentes painel={painel} />
          </Gaveta>
          <Gaveta rotulo="12 meses">
            <Historico historico={painel.historico} />
          </Gaveta>
          <Gaveta rotulo="Despesas por categoria">
            <DespesasPorCategoria despesasPorCategoria={painel.despesasPorCategoria} />
          </Gaveta>
          <Gaveta rotulo="Metas e reserva">
            <MetasEReserva indicadores={painel.indicadores} />
          </Gaveta>
          <Gaveta rotulo="Fixos e variáveis">
            <FixosEVariaveis natureza={painel.natureza} />
          </Gaveta>
          <Gaveta rotulo="Faturas do mês">
            <Faturas faturas={painel.faturas} />
          </Gaveta>
          <Gaveta rotulo="Fixos e parcelas">
            <ItensAutomaticos itens={painel.automaticos} />
          </Gaveta>
          <Gaveta rotulo="Dívida parcelada">
            <DividaParcelada divida={painel.divida} />
          </Gaveta>
        </div>
      </section>
    </>
  )
}

/** VIS-08. */
function ResumoERecentes({ painel }: { painel: Painel }) {
  return (
    <>
      <section className="cartao" aria-labelledby="titulo-resumo">
        <h2 id="titulo-resumo">Resumo do mês</h2>
        <dl className="resumo">
          <dt>Lançamentos</dt>
          <dd>{painel.quantidade}</dd>
          <dt>Guardado</dt>
          <dd>{formatarReais(painel.guardado)}</dd>
          <dt>Retirado da reserva</dt>
          <dd>{formatarReais(painel.retirado)}</dd>
        </dl>
      </section>

      <section aria-labelledby="titulo-recentes">
        <h2 id="titulo-recentes">Lançamentos recentes</h2>
        {painel.recentes.length === 0 ? (
          <p className="cartao vazio">Nenhum lançamento neste mês. Use "Novo lançamento" para registrar o primeiro.</p>
        ) : (
          <>
            <ul className="lista lado">
              {painel.recentes.map((lancamento) => (
                <ItemDeLancamento key={lancamento.id} lancamento={lancamento} />
              ))}
            </ul>
            <p>
              <Link to="/lancamentos">Ver todos os lançamentos do mês</Link>
            </p>
          </>
        )}
      </section>
    </>
  )
}

/** CAD-04. */
function Faturas({ faturas }: { faturas: Painel['faturas'] }) {
  return (
    <section className="cartao" aria-labelledby="titulo-faturas">
      <h2 id="titulo-faturas">Faturas do mês</h2>
      {faturas.length === 0 ? (
        <p className="vazio">
          Nenhum cartão. Para acompanhar faturas, <Link to="/formas-de-pagamento">cadastre um cartão</Link>.
        </p>
      ) : (
        <dl className="resumo">
          {faturas.map((f) => (
            <div key={f.formaPagamentoId} className="linha">
              <dt>
                {f.cartao}
                <small className="dica"> vence em {formatarData(f.venceEm)}</small>
              </dt>
              <dd>{formatarReais(f.total)}</dd>
            </div>
          ))}
        </dl>
      )}
    </section>
  )
}

function Indicador({ titulo, valor, children }: { titulo: string; valor: string; children?: ReactNode }) {
  const negativo = valor.startsWith('-')
  const texto = formatarReais(valor)
  // valor muito comprido diminui a letra em vez de quebrar os dígitos
  const classes = ['numero', negativo && 'negativo', texto.length > 18 && 'longo'].filter(Boolean).join(' ')
  return (
    <section className="cartao" aria-label={titulo}>
      <h2>{titulo}</h2>
      <p className={classes}>{texto}</p>
      {negativo && <small className="negativo">Valor negativo</small>}
      {children}
    </section>
  )
}
