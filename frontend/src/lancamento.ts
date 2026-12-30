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
  /** RN14: demonstração, fora das contas. */
  exemplo?: boolean
}

export type Categoria = { id: number; nome: string; tipo: Tipo; ativa: boolean; exemplo?: boolean }

export type Forma = {
  id: number
  nome: string
  ativa: boolean
  cartao: boolean
  diaFechamento: number | null
  diaVencimento: number | null
  exemplo?: boolean
}

/** LAN-06: fixo ou parcela que conta no mês sem lançamento. */
export type ItemAutomatico = {
  origem: 'FIXO' | 'PARCELA'
  origemId: number
  descricao: string
  data: string
  categoria: string
  formaPagamento: string
  tipo: Tipo
  valor: string
  faturaVenceEm: string | null
  contaEm: string
  atrasada: boolean
  exemplo?: boolean
}

/** VIS-14: verde e "+" só em receita, vermelho e "−" só em despesa; o sinal é desenhado pelo estilo. */
export const classeDoTipo = (tipo: Tipo) => (tipo === 'RECEITA' ? 'receita' : tipo === 'DESPESA' ? 'despesa' : '')
