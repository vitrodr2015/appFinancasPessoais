import { useState, type FormEvent } from 'react'
import { Erro } from '../componentes/Avisos'
import { Campo } from '../componentes/Campo'
import { Gaveta } from '../componentes/Gaveta'
import { useSessao } from '../contextoDaSessao'
import { useEnvio } from '../ganchos'

export function Conta() {
  const { sessao, api, sair } = useSessao()
  const envio = useEnvio()
  const [senha, setSenha] = useState('')
  const [confirmando, setConfirmando] = useState(false)

  function excluir(evento: FormEvent) {
    evento.preventDefault()
    if (!confirmando) {
      setConfirmando(true)
      return
    }
    void envio.enviar(async () => {
      try {
        await api('DELETE', '/auth/conta', { senha })
      } catch (falha) {
        setConfirmando(false)
        throw falha
      }
      sair('Sua conta e todos os seus dados foram excluídos.')
    })
  }

  return (
    <>
      <h1>Minha conta</h1>
      <section className="cartao">
        <p>
          <strong>{sessao?.usuario.nome}</strong>
          <br />
          {sessao?.usuario.email}
        </p>
      </section>

      <div className="gavetas uma">
        <Gaveta rotulo="Excluir conta" aoAlternar={() => setConfirmando(false)}>
          <form className="cartao" onSubmit={excluir} noValidate>
            <h2>Excluir conta</h2>
            <p>Apaga sua conta e tudo o que você cadastrou. Não há como desfazer.</p>
            <Erro mensagem={envio.erro} />
            <Campo
              rotulo="Sua senha"
              type="password"
              autoComplete="current-password"
              value={senha}
              erro={envio.campos.senha}
              aoMudar={setSenha}
            />
            {confirmando && <p role="alert">Tem certeza? Clique de novo para apagar tudo.</p>}
            <div className="botoes">
              <button type="submit" className="perigo" disabled={envio.enviando}>
                {envio.enviando ? 'Excluindo...' : confirmando ? 'Sim, apagar tudo' : 'Excluir minha conta'}
              </button>
              {confirmando && (
                <button type="button" className="secundario" onClick={() => setConfirmando(false)}>
                  Cancelar
                </button>
              )}
            </div>
          </form>
        </Gaveta>
      </div>
    </>
  )
}
