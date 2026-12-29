import { useState } from 'react'
import { Link } from 'react-router'
import { comoErroDeApi } from '../api'
import { useSessao } from '../contextoDaSessao'
import { Erro } from './Avisos'

export function SeloExemplo() {
  return <span className="selo exemplo">Exemplo</span>
}

/** Nas listas: avisa que há registros de demonstração no meio. */
export function AvisoDeExemplos({ itens }: { itens: { exemplo?: boolean }[] }) {
  return itens.some((i) => i.exemplo) ? (
    <p className="aviso aviso-exemplo">
      Os itens marcados como "Exemplo" são só demonstração e não entram em nenhuma conta. Você pode apagá-los na{' '}
      <Link to="/visao-geral">Visão geral</Link>.
    </p>
  ) : null
}

type Props = { primeiroUso: boolean; temExemplos: boolean; aoMudar: () => void }

/** VIS-10: o que fazer no primeiro uso e o aviso de que há exemplos. */
export function AvisoDeUso({ primeiroUso, temExemplos, aoMudar }: Props) {
  const { api } = useSessao()
  const [ocupado, setOcupado] = useState(false)
  const [erro, setErro] = useState('')

  async function chamar(metodo: 'POST' | 'DELETE') {
    setErro('')
    setOcupado(true)
    try {
      await api(metodo, '/exemplos')
      aoMudar()
    } catch (falha) {
      setErro(comoErroDeApi(falha).message)
    } finally {
      setOcupado(false)
    }
  }

  return (
    <>
      <Erro mensagem={erro} />
      {primeiroUso && (
        <section className="cartao" aria-labelledby="titulo-primeiro-uso">
          <h2 id="titulo-primeiro-uso">Primeiros passos</h2>
          <ol>
            <li>
              <Link to="/categorias">Cadastrar categorias</Link>, como as de receitas e de gastos.
            </li>
            <li>
              <Link to="/formas-de-pagamento">Cadastrar como você paga</Link>, incluindo os cartões.
            </li>
            <li>Registrar o que entra e o que sai em Lançamentos.</li>
          </ol>
          <p>
            O <Link to="/ajuda">manual de uso</Link> explica cada tela.
          </p>
          {!temExemplos && (
            <>
              <p>Se quiser ver o app preenchido antes, adicione dados de exemplo. Eles não entram em nenhuma conta.</p>
              <button type="button" className="secundario" disabled={ocupado} onClick={() => void chamar('POST')}>
                {ocupado ? 'Adicionando...' : 'Adicionar dados de exemplo'}
              </button>
            </>
          )}
        </section>
      )}
      {temExemplos && (
        <section className="cartao aviso-exemplo" aria-labelledby="titulo-exemplos">
          <h2 id="titulo-exemplos">Há dados de exemplo</h2>
          <p>
            Eles aparecem nas listas com a marca "Exemplo" e não entram em nenhuma conta, por isso os totais não os
            somam.
          </p>
          <button type="button" className="secundario" disabled={ocupado} onClick={() => void chamar('DELETE')}>
            {ocupado ? 'Removendo...' : 'Remover exemplos'}
          </button>
        </section>
      )}
    </>
  )
}
