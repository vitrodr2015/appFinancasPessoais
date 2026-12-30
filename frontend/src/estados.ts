// RN13: como cada estado aparece na tela.
export type Estado = 'DENTRO' | 'ATENCAO' | 'ESTOUROU' | 'SEM_META'

export const ESTADOS: Record<Estado, string> = {
  DENTRO: 'Dentro',
  ATENCAO: 'Atenção',
  ESTOUROU: 'Estourou',
  SEM_META: 'Sem meta',
}

export const SELOS: Record<Estado, string> = {
  DENTRO: 'selo',
  ATENCAO: 'selo atencao',
  ESTOUROU: 'selo atraso',
  SEM_META: 'selo',
}

export const NATUREZAS = { FIXA: 'Gastos fixos', VARIAVEL: 'Gastos variáveis' }

/** A barra de uma meta muda de cor junto com o selo do estado. */
export const tomDoEstado = (estado: Estado) =>
  estado === 'ESTOUROU' ? 'despesa' : estado === 'ATENCAO' ? 'atencao' : 'neutro'
