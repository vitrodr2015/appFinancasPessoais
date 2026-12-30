import { formatarData, formatarReais } from '../formatos'
import { inicial } from '../inicial'
import { classeDoTipo, TIPOS, type ItemAutomatico } from '../lancamento'
import { SeloExemplo } from './Exemplos'

/** LAN-06: os fixos e as parcelas incluídos no mês. */
export function ItensAutomaticos({ itens }: { itens: ItemAutomatico[] }) {
  return (
    <section aria-labelledby="titulo-automaticos">
      <h2 id="titulo-automaticos">Fixos e parcelas do mês</h2>
      {itens.length === 0 ? (
        <p className="cartao vazio">
          Nenhum fixo ou parcela conta neste mês. O que for trocado por um lançamento também não aparece aqui.
        </p>
      ) : (
        <ul className="lista lado">
          {itens.map((item) => (
            <li key={`${item.origem}-${item.origemId}-${item.data}`} className="cartao">
              <div
                className="titulo-item"
                {...inicial(item.descricao, item.tipo === 'RECEITA' ? 'receita' : item.origemId)}
              >
                <strong>{item.descricao}</strong>
                <span className="selo">{item.origem === 'FIXO' ? 'Fixo' : 'Parcela'}</span>
                {item.exemplo && <SeloExemplo />}
                {item.atrasada && <span className="selo atraso">Atrasada</span>}
                <small>
                  {item.categoria} ({TIPOS[item.tipo]}) · {item.formaPagamento}
                </small>
                <small>{quando(item)}</small>
                {item.exemplo && <small>Não entra em nenhuma conta.</small>}
              </div>
              <span className={`valor ${classeDoTipo(item.tipo)}`}>{formatarReais(item.valor)}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

function quando({ origem, data, faturaVenceEm }: ItemAutomatico) {
  if (origem === 'PARCELA') {
    return faturaVenceEm ? `Na fatura que vence em ${formatarData(data)}` : `Vence em ${formatarData(data)}`
  }
  return faturaVenceEm
    ? `Dia ${formatarData(data)}, na fatura que vence em ${formatarData(faturaVenceEm)}`
    : `Dia ${formatarData(data)}`
}
