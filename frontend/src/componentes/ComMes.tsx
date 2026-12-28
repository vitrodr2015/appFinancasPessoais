import type { ReactNode } from 'react'
import { useMesEscolhido, type Meses } from '../contextoDoMes'
import { useCarregar } from '../ganchos'
import { Carregando, FalhaAoCarregar } from './Avisos'
import { Selecao } from './Campo'

/** VIS-01: seletor de mês e, abaixo, o conteúdo dele, recriado a cada troca para nada do outro mês ficar na tela. */
export function ComMes({ children }: { children: (mes: string, meses: Meses) => ReactNode }) {
  const carga = useCarregar<Meses>('/meses')
  const { escolhido, escolher } = useMesEscolhido()

  if (!carga.dados) {
    return carga.erro ? <FalhaAoCarregar mensagem={carga.erro} aoTentar={carga.recarregar} /> : <Carregando />
  }
  const { atual, meses } = carga.dados
  // o mês escolhido pode ter saído da lista se o ano inicial mudou
  const mes = meses.some((m) => m.valor === escolhido) ? escolhido! : atual

  return (
    <>
      <div className="seletor-de-mes">
        <Selecao
          rotulo="Mês"
          value={mes}
          opcoes={meses.map((m): [string, string] => [m.valor, m.rotulo])}
          aoMudar={escolher}
        />
      </div>
      <div key={mes}>{children(mes, carga.dados)}</div>
    </>
  )
}
