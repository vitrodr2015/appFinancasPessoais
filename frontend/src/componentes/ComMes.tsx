import type { ReactNode } from 'react'
import { useMesEscolhido, type Meses } from '../contextoDoMes'
import { useCarregar } from '../ganchos'
import { Carregando, FalhaAoCarregar } from './Avisos'
import { Selecao } from './Campo'

type Props = {
  children: (mes: string, meses: Meses) => ReactNode
  /** Título e ação na mesma faixa do seletor; aparecem mesmo enquanto os meses carregam. */
  titulo?: ReactNode
  acao?: ReactNode
}

/** VIS-01: seletor de mês e, abaixo, o conteúdo dele, recriado a cada troca para nada do outro mês ficar na tela. */
export function ComMes({ children, titulo, acao }: Props) {
  const carga = useCarregar<Meses>('/meses')
  const { escolhido, escolher } = useMesEscolhido()

  const dados = carga.dados
  // o mês escolhido pode ter saído da lista se o ano inicial mudou
  const mes = dados && (dados.meses.some((m) => m.valor === escolhido) ? escolhido! : dados.atual)

  return (
    <>
      <div className="barra-do-mes">
        {titulo}
        {dados && <SeletorDeMes meses={dados.meses} mes={mes!} aoMudar={escolher} />}
        {acao}
      </div>
      {dados ? (
        <div key={mes}>{children(mes!, dados)}</div>
      ) : carga.erro ? (
        <FalhaAoCarregar mensagem={carga.erro} aoTentar={carga.recarregar} />
      ) : (
        <Carregando />
      )}
    </>
  )
}

/** VIS-17: setas para o mês vizinho; a lista no meio alcança qualquer mês, por mais distante que seja. */
function SeletorDeMes({ meses, mes, aoMudar }: { meses: Meses['meses']; mes: string; aoMudar: (m: string) => void }) {
  const indice = meses.findIndex((m) => m.valor === mes)
  const seta = (passo: -1 | 1, nome: string) => {
    const vizinho = meses[indice + passo]
    const curto = vizinho?.rotulo.slice(0, 3)
    return (
      <button
        type="button"
        className="seta"
        aria-label={vizinho ? `${nome}: ${vizinho.rotulo}` : nome}
        disabled={!vizinho}
        onClick={() => aoMudar(vizinho.valor)}
      >
        {passo < 0 && <span aria-hidden="true">‹</span>}
        <span className="curto">{curto}</span>
        {passo > 0 && <span aria-hidden="true">›</span>}
      </button>
    )
  }

  return (
    <div className="seletor-de-mes com-setas">
      {seta(-1, 'Mês anterior')}
      <Selecao
        rotulo="Mês"
        value={mes}
        opcoes={meses.map((m): [string, string] => [m.valor, m.rotulo])}
        aoMudar={aoMudar}
      />
      {seta(1, 'Próximo mês')}
    </div>
  )
}
