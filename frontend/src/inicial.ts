/**
 * VIS-17: o círculo com a inicial das linhas. Vai em atributos e é desenhado pelo estilo, para não entrar no texto
 * da linha nem ser lido em voz alta. {@code tom} escolhe uma das cores.
 */
export function inicial(nome: string, tom: number | 'receita' | 'demais') {
  return {
    'data-inicial': [...nome.trim()][0]?.toUpperCase() ?? '',
    'data-tom': typeof tom === 'number' ? tom % TONS : tom,
  }
}

export const TONS = 4

/** Na amostra dos gastos, quantas categorias têm linha e cor próprias; o servidor soma as demais. */
export const MAIORES = 3
