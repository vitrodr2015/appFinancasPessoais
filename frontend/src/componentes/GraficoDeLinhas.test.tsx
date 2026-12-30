import { render, screen } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { GraficoDeLinhas } from './GraficoDeLinhas'

const meses = [
  { chave: '2027-01', rotulo: '01/2027', curto: 'jan' },
  { chave: '2027-02', rotulo: '02/2027', curto: 'fev' },
]

const pontos = (container: HTMLElement) => container.querySelector('polyline')!.getAttribute('points')

describe('gráfico de linhas (REL-05 e REL-06)', () => {
  it('desenha o que o servidor mandou e diz os valores para o leitor de tela', () => {
    const { container } = render(
      <GraficoDeLinhas
        meses={meses}
        linhas={[{ nome: 'Receitas', tom: 'receita', pontos: [{ valor: '0.00', barra: '0.0' }, { valor: '50.00', barra: '100.0' }] }]}
      />,
    )
    expect(pontos(container)).toBe('5,95 15,5')
    expect(screen.getAllByRole('listitem').map((l) => l.textContent?.replace(/\s/g, ' '))).toEqual([
      '01/2027: Receitas R$ 0,00',
      '02/2027: Receitas R$ 50,00',
    ])
    expect(screen.getByText(/Topo do gráfico/)).toHaveTextContent(/50,00/)
  })

  it('com valor negativo, o zero fica no meio', () => {
    const { container } = render(
      <GraficoDeLinhas
        meses={meses}
        linhas={[{ nome: 'Saldo', tom: 'neutro', pontos: [{ valor: '-100.00', barra: '100.0' }, { valor: '50.00', barra: '50.0' }] }]}
      />,
    )
    expect(pontos(container)).toBe('5,95 15,27.5')
    expect(screen.getByText(/Ponto mais distante de zero/)).toHaveTextContent(/-R\$\s100,00/)
  })
})
