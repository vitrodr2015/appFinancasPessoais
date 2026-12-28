import { Link } from 'react-router'
import { formatarData, formatarMes, formatarReais } from '../formatos'

export type Divida = {
  contratos: number
  parcelasRestantes: number
  atrasadas: number
  saldo: string
  quitacao: string | null
  meses: { mes: string; quantidade: number; total: string }[]
}

/** VIS-09. Vale a partir de hoje, qualquer que seja o mês escolhido. */
export function DividaParcelada({ divida }: { divida: Divida }) {
  return (
    <section className="cartao" aria-labelledby="titulo-divida">
      <h2 id="titulo-divida">Dívida parcelada</h2>
      {divida.contratos === 0 ? (
        <p className="vazio">
          Nenhum parcelamento. Para acompanhar a dívida, <Link to="/parcelamentos">cadastre um parcelamento</Link>.
        </p>
      ) : (
        <>
          <dl className="resumo">
            <dt>Saldo a pagar</dt>
            <dd>{formatarReais(divida.saldo)}</dd>
            <dt>Parcelas restantes</dt>
            <dd>{divida.parcelasRestantes}</dd>
            {divida.atrasadas > 0 && (
              <>
                <dt className="negativo">Parcelas atrasadas</dt>
                <dd className="negativo">{divida.atrasadas}</dd>
              </>
            )}
            <dt>Quitação</dt>
            <dd>{divida.quitacao ? formatarData(divida.quitacao) : 'Tudo pago'}</dd>
          </dl>
          <h3>Parcelas a pagar nos próximos 12 meses</h3>
          <ul className="meses">
            {divida.meses.map((m) => (
              <li key={m.mes}>
                <span>{formatarMes(m.mes)}</span> <strong>{formatarReais(m.total)}</strong>
                <small className="dica"> {m.quantidade === 1 ? '1 parcela' : `${m.quantidade} parcelas`}</small>
              </li>
            ))}
          </ul>
        </>
      )}
    </section>
  )
}
