type Props = {
  /** Identifica o registro nos rótulos dos botões. */
  nome: string
  confirmando: boolean
  ocupado: boolean
  aoEditar: () => void
  aoPedirExclusao: () => void
  aoExcluir: () => void
  aoCancelar: () => void
}

/** Editar e excluir, com confirmação no próprio item. */
export function AcoesDoItem(props: Props) {
  const { nome, confirmando, ocupado, aoEditar, aoPedirExclusao, aoExcluir, aoCancelar } = props
  return confirmando ? (
    <div className="botoes" role="group" aria-label={`Confirmar exclusão de ${nome}`}>
      <span>Excluir de vez?</span>
      <button type="button" className="perigo" disabled={ocupado} onClick={aoExcluir}>
        Sim, excluir
      </button>
      <button type="button" className="secundario" onClick={aoCancelar}>
        Cancelar
      </button>
    </div>
  ) : (
    <div className="botoes">
      <button type="button" className="secundario" aria-label={`Editar ${nome}`} onClick={aoEditar}>
        Editar
      </button>
      <button type="button" className="secundario" aria-label={`Excluir ${nome}`} onClick={aoPedirExclusao}>
        Excluir
      </button>
    </div>
  )
}
