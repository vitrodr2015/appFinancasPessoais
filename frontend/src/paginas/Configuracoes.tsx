import { useState, type FormEvent } from 'react'
import { inteiroOuTexto } from '../api'
import { Carregando, Erro, FalhaAoCarregar, Sucesso } from '../componentes/Avisos'
import { Campo } from '../componentes/Campo'
import { Gaveta } from '../componentes/Gaveta'
import { useSessao } from '../contextoDaSessao'
import { useCarregar, useEnvio } from '../ganchos'

type Configuracao = {
  limiteAtencao: number
  anoInicial: number
  meses: { valor: string; rotulo: string }[]
}

export function Configuracoes() {
  const carga = useCarregar<Configuracao>('/configuracoes')

  return (
    <>
      <h1>Configurações</h1>
      {carga.dados ? (
        <Formulario inicial={carga.dados} />
      ) : carga.erro ? (
        <FalhaAoCarregar mensagem={carga.erro} aoTentar={carga.recarregar} />
      ) : (
        <Carregando />
      )}
    </>
  )
}

function Formulario({ inicial }: { inicial: Configuracao }) {
  const { api } = useSessao()
  const envio = useEnvio()
  const [limite, setLimite] = useState(String(inicial.limiteAtencao))
  const [ano, setAno] = useState(String(inicial.anoInicial))
  const [meses, setMeses] = useState(inicial.meses)
  const [sucesso, setSucesso] = useState('')

  function salvar(evento: FormEvent) {
    evento.preventDefault()
    setSucesso('')
    void envio.enviar(async () => {
      const salva = await api<Configuracao>('PUT', '/configuracoes', {
        limiteAtencao: inteiroOuTexto(limite),
        anoInicial: inteiroOuTexto(ano),
      })
      setMeses(salva.meses)
      setSucesso('Configurações salvas.')
    })
  }

  return (
    <>
      <Sucesso mensagem={sucesso} />
      <form className="cartao" onSubmit={salvar} noValidate>
        <Erro mensagem={envio.erro} />
        <div className="grade">
          <Campo
            rotulo="Limite de atenção da meta (%)"
            inputMode="numeric"
            value={limite}
            erro={envio.campos.limiteAtencao}
            dica="De 1 a 100. Acima dele, a categoria entra em atenção."
            aoMudar={setLimite}
          />
          <Campo
            rotulo="Ano inicial"
            inputMode="numeric"
            value={ano}
            erro={envio.campos.anoInicial}
            dica="De 2000 a 2100. A lista de meses começa em janeiro dele."
            aoMudar={setAno}
          />
        </div>
        <div className="botoes">
          <button type="submit" disabled={envio.enviando}>
            {envio.enviando ? 'Salvando...' : 'Salvar'}
          </button>
        </div>
      </form>

      <div className="gavetas uma">
        <Gaveta rotulo={`Meses disponíveis (${meses.length})`}>
          <section className="cartao" aria-labelledby="titulo-meses">
            <h2 id="titulo-meses">Meses disponíveis ({meses.length})</h2>
            <ul className="meses">
              {meses.map((mes) => (
                <li key={mes.valor}>{mes.rotulo}</li>
              ))}
            </ul>
          </section>
        </Gaveta>
      </div>
    </>
  )
}
