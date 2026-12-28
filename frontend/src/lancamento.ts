export type Tipo = 'DESPESA' | 'RECEITA' | 'GUARDAR' | 'RETIRAR'

export const TIPOS: Record<Tipo, string> = {
  DESPESA: 'Despesa',
  RECEITA: 'Receita',
  GUARDAR: 'Guardar',
  RETIRAR: 'Retirar',
}

/** Como a API devolve. O valor é texto, para não perder centavos. */
export type Lancamento = {
  id: number
  data: string
  descricao: string
  categoriaId: number
  categoria: string
  formaPagamentoId: number
  formaPagamento: string
  tipo: Tipo
  valor: string
  observacao: string | null
  /** Só no cartão. */
  faturaVenceEm: string | null
  /** AAAA-MM: o mês em que o lançamento entra. */
  contaEm: string
}
