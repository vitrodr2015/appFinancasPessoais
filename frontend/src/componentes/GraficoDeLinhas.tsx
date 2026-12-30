import { formatarReais } from '../formatos'

/** {@code barra} vem pronta do servidor, de 0 a 100, e é o tamanho do valor sem o sinal. */
export type Linha = {
  nome: string
  tom: 'receita' | 'despesa' | 'neutro'
  pontos: { valor: string; barra: string }[]
}

type Props = { meses: { chave: string; rotulo: string; curto: string }[]; linhas: Linha[] }

// desenho em uma grade de 120 × 100, esticada até o tamanho disponível
const x = (indice: number) => indice * 10 + 5

/**
 * REL-05 e REL-06: valores mês a mês em linhas. Cada série tem traço e marcador próprios, para não depender da cor,
 * e os valores também vão em uma lista só para o leitor de tela.
 */
export function GraficoDeLinhas({ meses, linhas }: Props) {
  const pontos = linhas.flatMap((l) => l.pontos)
  // com algum negativo, o zero vai para o meio
  const temNegativo = pontos.some((p) => p.valor.startsWith('-'))
  const y = (p: { valor: string; barra: string }) => {
    const tamanho = Number(p.barra)
    if (!temNegativo) return 95 - tamanho * 0.9
    return 50 - (p.valor.startsWith('-') ? -tamanho : tamanho) * 0.45
  }
  const zero = temNegativo ? 50 : 95
  const extremo = pontos.find((p) => p.barra === '100.0')

  return (
    <figure className="grafico">
      <figcaption>
        <div className="legenda">
          {linhas.map((l) => (
            <span key={l.nome}>
              <svg className={`serie-${l.tom}`} viewBox="0 0 30 10" width="30" height="10" aria-hidden="true">
                <path className="traco" d="M0 5H30" />
                <path className="marca-do-ponto" d="M15 5h0.01" />
              </svg>
              {l.nome}
            </span>
          ))}
        </div>
        {extremo && (
          <small className="dica">
            {temNegativo ? 'Ponto mais distante de zero' : 'Topo do gráfico'}: {formatarReais(extremo.valor)}
          </small>
        )}
      </figcaption>
      <svg className="area" viewBox="0 0 120 100" preserveAspectRatio="none" aria-hidden="true">
        <path className="eixo" d={`M0 ${zero}H120`} />
        {linhas.map((l) => (
          <g key={l.nome} className={`serie-${l.tom}`}>
            <polyline className="traco" points={l.pontos.map((p, i) => `${x(i)},${y(p)}`).join(' ')} />
            {l.pontos.map((p, i) => (
              <path key={meses[i].chave} className="marca-do-ponto" d={`M${x(i)} ${y(p)}h0.01`} />
            ))}
          </g>
        ))}
      </svg>
      <div className="meses-do-grafico" aria-hidden="true">
        {meses.map((m) => (
          <span key={m.chave}>{m.curto}</span>
        ))}
      </div>
      <ul className="so-leitor">
        {meses.map((m, i) => (
          <li key={m.chave}>
            {m.rotulo}: {linhas.map((l) => `${l.nome} ${formatarReais(l.pontos[i].valor)}`).join('; ')}
          </li>
        ))}
      </ul>
    </figure>
  )
}
