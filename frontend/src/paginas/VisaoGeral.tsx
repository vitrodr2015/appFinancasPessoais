import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { Carregando, FalhaAoCarregar } from '../componentes/Avisos'
import { ComMes } from '../componentes/ComMes'
import { DividaParcelada, type Divida } from '../componentes/DividaParcelada'
import { AvisoDeUso } from '../componentes/Exemplos'
import { GraficosDoPainel, TextoDaVariacao, type Graficos, type Variacao } from '../componentes/GraficosDoPainel'
import { ItemDeLancamento } from '../componentes/ItemDeLancamento'
import { ItensAutomaticos } from '../componentes/ItensAutomaticos'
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

      <GraficosDoPainel dados={painel} />

      <section className="cartao" aria-labelledby="titulo-faturas">
        <h2 id="titulo-faturas">Faturas do mês</h2>
        {painel.faturas.length === 0 ? (
          <p className="vazio">
            Nenhum cartão. Para acompanhar faturas, <Link to="/formas-de-pagamento">cadastre um cartão</Link>.
          </p>
        ) : (
          <dl className="resumo">
            {painel.faturas.map((f) => (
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

      <ItensAutomaticos itens={painel.automaticos} />

      <DividaParcelada divida={painel.divida} />

      <section aria-labelledby="titulo-recentes">
        <h2 id="titulo-recentes">Lançamentos recentes</h2>
        {painel.recentes.length === 0 ? (
          <p className="cartao vazio">
            Nenhum lançamento neste mês. Use "Novo lançamento" para registrar o primeiro. Se ainda não cadastrou,
            crie antes uma <Link to="/categorias">categoria</Link> e uma{' '}
            <Link to="/formas-de-pagamento">forma de pagamento</Link>.
          </p>
        ) : (
          <>
            <ul className="lista">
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

function Indicador({ titulo, valor, children }: { titulo: string; valor: string; children?: ReactNode }) {
  const negativo = valor.startsWith('-')
  return (
    <section className="cartao" aria-label={titulo}>
      <h2>{titulo}</h2>
      <p className={negativo ? 'numero negativo' : 'numero'}>{formatarReais(valor)}</p>
      {negativo && <small className="negativo">Valor negativo</small>}
      {children}
    </section>
  )
}
