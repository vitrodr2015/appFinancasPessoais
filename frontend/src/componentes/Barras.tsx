import { formatarReais } from '../formatos'

/** {@code barra} vem pronta do servidor, de 0 a 100: a tela só desenha. */
export type Serie = { nome: string; valor: string; barra: string; tom: 'receita' | 'despesa' | 'neutro' | 'atencao' }

/** Gráfico de barras deitadas. Cada barra tem o valor escrito ao lado, que é o texto equivalente dela. */
export function Barras({ itens }: { itens: { chave: string; rotulo: string; series: Serie[] }[] }) {
  return (
    <ul className="barras">
      {itens.map((item) => (
        <li key={item.chave}>
          <strong>{item.rotulo}</strong>
          {item.series.map((s) => (
            <div key={s.nome} className="serie">
              <span>
                {s.nome}: <span className={s.valor.startsWith('-') ? 'negativo' : undefined}>{formatarReais(s.valor)}</span>
              </span>
              <Barra tamanho={s.barra} tom={s.valor.startsWith('-') ? 'despesa' : s.tom} />
            </div>
          ))}
        </li>
      ))}
    </ul>
  )
}

export function Barra({ tamanho, tom }: { tamanho: string; tom: Serie['tom'] }) {
  return (
    <span className="trilho" aria-hidden="true">
      <span className={`barra ${tom}`} style={{ width: `${tamanho}%` }} />
    </span>
  )
}
