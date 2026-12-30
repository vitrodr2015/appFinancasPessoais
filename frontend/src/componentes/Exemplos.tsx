import { useState } from 'react'
import { Link } from 'react-router'
import { comoErroDeApi } from '../api'
import { useSessao } from '../contextoDaSessao'
import { Erro } from './Avisos'
import { Gaveta } from './Gaveta'

export function SeloExemplo() {
  return <span className="selo exemplo">Exemplo</span>
}

/** Nas listas: avisa que há registros de demonstração no meio. */
export function AvisoDeExemplos({ itens }: { itens: { exemplo?: boolean }[] }) {
  return itens.some((i) => i.exemplo) ? (
    <p className="aviso aviso-exemplo">
      Itens "Exemplo" não entram em nenhuma conta. Apague-os na tela <Link to="/visao-geral">Início</Link>.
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
        <section className="cartao faixa" aria-labelledby="titulo-primeiro-uso">
          <h2 id="titulo-primeiro-uso">Primeiros passos</h2>
          <p>As categorias e formas de pagamento mais comuns já estão prontas: é só lançar.</p>
          <div className="botoes">
            <Gaveta rotulo="Ver os passos">
              <ol>
                <li>Registrar o que entra e o que sai em "Novo lançamento".</li>
                <li>
                  Ajustar as <Link to="/categorias">categorias</Link> ao seu jeito: dá para editar, desativar e excluir.
                </li>
                <li>
                  <Link to="/formas-de-pagamento">Cadastrar seus cartões</Link>, para acompanhar as faturas.
                </li>
              </ol>
              <p>
                O <Link to="/ajuda">manual de uso</Link> explica cada tela.
                {!temExemplos && ' Os dados de exemplo mostram o app preenchido e não entram em nenhuma conta.'}
              </p>
            </Gaveta>
            {!temExemplos && (
              <button type="button" className="secundario" disabled={ocupado} onClick={() => void chamar('POST')}>
                {ocupado ? 'Adicionando...' : 'Adicionar dados de exemplo'}
              </button>
            )}
          </div>
        </section>
      )}
      {temExemplos && (
        <section className="cartao faixa aviso-exemplo" aria-labelledby="titulo-exemplos">
          <h2 id="titulo-exemplos">Há dados de exemplo</h2>
          <p>Marcados como "Exemplo" nas listas, não entram em nenhuma conta.</p>
          <button type="button" className="secundario" disabled={ocupado} onClick={() => void chamar('DELETE')}>
            {ocupado ? 'Removendo...' : 'Remover exemplos'}
          </button>
        </section>
      )}
    </>
  )
}
