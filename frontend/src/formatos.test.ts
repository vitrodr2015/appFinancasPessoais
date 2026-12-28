import { describe, expect, it } from 'vitest'
import { formatarData, formatarMes, formatarReais, valorParaCampo, valorParaEnvio } from './formatos'

describe('valor digitado', () => {
  it.each([
    ['1.234,56', '1234.56'],
    ['1234,56', '1234.56'],
    ['1234.56', '1234.56'],
    [' R$ 1.000.000,00 ', '1000000.00'],
    ['1.234', '1234'],
    ['10,5', '10.5'],
    ['10', '10'],
    ['0', '0'],
    ['-5,00', '-5.00'],
    ['9.999.999.999.999,99', '9999999999999.99'],
  ])('%s vira %s', (digitado, enviado) => {
    expect(valorParaEnvio(digitado)).toBe(enviado)
  })

  it('não arredonda nem adivinha: o servidor é que recusa', () => {
    expect(valorParaEnvio('10,005')).toBe('10.005')
    expect(valorParaEnvio('0.005')).toBe('0.005')
    expect(valorParaEnvio('1,234.56')).toBe('1,234.56')
    expect(valorParaEnvio('1.23.456')).toBe('1.23.456')
    expect(valorParaEnvio('abc')).toBe('abc')
    expect(valorParaEnvio('  ')).toBeNull()
  })
})

describe('apresentação', () => {
  it('mostra reais e datas sem perder centavos', () => {
    expect(formatarReais('9999999999999.99')).toMatch(/^R\$\s9\.999\.999\.999\.999,99$/)
    expect(formatarReais('12345678901234567.89')).toMatch(/12\.345\.678\.901\.234\.567,89$/)
    expect(formatarReais('-500.00')).toMatch(/^-R\$\s500,00$/)
    expect(valorParaCampo('1234.50')).toBe('1.234,50')
    expect(valorParaEnvio(valorParaCampo('9999999999999.99'))).toBe('9999999999999.99')
    expect(formatarData('2027-03-05')).toBe('05/03/2027')
    expect(formatarMes('2027-03')).toBe('03/2027')
  })
})
