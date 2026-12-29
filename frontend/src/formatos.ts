// Só conversão de texto: nenhum valor em dinheiro passa por número do JavaScript nem é calculado aqui.

const REAIS = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const DECIMAL = new Intl.NumberFormat('pt-BR', { minimumFractionDigits: 2 })

// o Intl formata o texto decimal com todas as casas, sem converter para ponto flutuante
const exato = (valor: string) => valor as Intl.StringNumericLiteral

export const formatarReais = (valor: string) => REAIS.format(exato(valor))

/** "1234.50" vindo do servidor vira "1.234,50" no campo de edição. */
export const valorParaCampo = (valor: string) => DECIMAL.format(exato(valor))

/**
 * Lê o valor digitado no formato brasileiro (ou com ponto nos centavos). O que não for reconhecido
 * segue como foi digitado, para o servidor recusar e explicar.
 */
export function valorParaEnvio(texto: string): string | null {
  const limpo = texto.trim().replace(/^R\$\s*/, '')
  if (limpo === '') return null
  if (/^-?(\d{1,3}(\.\d{3})+|\d+),\d+$/.test(limpo)) return limpo.replaceAll('.', '').replace(',', '.')
  if (/^-?[1-9]\d{0,2}(\.\d{3})+$/.test(limpo)) return limpo.replaceAll('.', '')
  return limpo
}

export const formatarData = (data: string) => data.split('-').reverse().join('/')

export const formatarMes = (mes: string) => formatarData(mes)

/** Percentual e cobertura vêm do servidor com ponto; aqui só muda o separador. */
export const formatarDecimal = (valor: string) => valor.replace('.', ',')
