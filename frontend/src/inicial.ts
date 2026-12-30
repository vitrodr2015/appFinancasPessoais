/**
 * VIS-17: o círculo com a inicial das linhas. Vai em atributos e é desenhado pelo estilo, para não entrar no texto
 * da linha nem ser lido em voz alta. {@code tom} escolhe uma das cores.
 */
export function inicial(nome: string, tom: number | 'receita') {
  return {
    'data-inicial': [...nome.trim()][0]?.toUpperCase() ?? '',
    'data-tom': tom === 'receita' ? tom : tom % TONS,
  }
}

export const TONS = 4

/** Na rosca, a última fatia encosta na primeira: não pode repetir a cor dela. */
export const tomDaFatia = (indice: number, quantas: number) =>
  indice > 0 && indice === quantas - 1 && indice % TONS === 0 ? 2 : indice % TONS
