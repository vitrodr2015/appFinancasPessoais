
import { MAIORES } from '../inicial'

type Fatia = { categoriaId: number; inicio: string; fatia: string }

// raio em que a volta do círculo mede 100, a mesma medida das fatias do servidor
const RAIO = 15.9155

/** VIS-17: rosca das despesas. Começo e tamanho de cada fatia vêm do servidor; a lista ao lado diz os valores. */
export function Rosca({ fatias, total }: { fatias: Fatia[]; total: string }) {
  return (
    <div className="rosca">
      <div className="desenho">
        <svg viewBox="0 0 42 42" role="img" aria-label="Rosca das despesas por categoria, com os valores na lista">
          <circle className="trilha" cx="21" cy="21" r={RAIO} />
          {fatias.map((f, i) => (
            <circle
              key={f.categoriaId}
              className={`fatia ${i < MAIORES ? `tom-${i}` : 'tom-demais'}`}
              cx="21"
              cy="21"
              r={RAIO}
              strokeDasharray={`${f.fatia} 100`}
              strokeDashoffset={`-${f.inicio}`}
            />
          ))}
        </svg>
      </div>
      {/* total comprido não cabe no furo: vai para baixo do desenho */}
      <p className={total.length > 12 ? 'centro fora' : 'centro'}>
        <strong>{total}</strong> <small>no mês</small>
      </p>
    </div>
  )
}
