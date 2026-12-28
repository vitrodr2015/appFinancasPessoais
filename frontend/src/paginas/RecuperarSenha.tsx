import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { chamarApi } from '../api'
import { Erro, Sucesso } from '../componentes/Avisos'
import { Campo } from '../componentes/Campo'
import { TelaDeAcesso } from '../componentes/TelaDeAcesso'
import { useEnvio } from '../ganchos'

export function RecuperarSenha() {
  const envio = useEnvio()
  const [email, setEmail] = useState('')
  const [enviado, setEnviado] = useState('')

  function enviar(evento: FormEvent) {
    evento.preventDefault()
    setEnviado('')
    void envio.enviar(async () => {
      const resposta = await chamarApi<{ mensagem: string }>('POST', '/auth/recuperar-senha', { email })
      setEnviado(resposta.mensagem)
    })
  }

  return (
    <TelaDeAcesso titulo="Recuperar senha">
      <Sucesso mensagem={enviado} />
      <form onSubmit={enviar} noValidate>
        <Erro mensagem={envio.erro} />
        <Campo
          rotulo="E-mail da sua conta"
          type="email"
          autoComplete="email"
          value={email}
          erro={envio.campos.email}
          aoMudar={setEmail}
        />
        <button type="submit" disabled={envio.enviando}>
          {envio.enviando ? 'Enviando...' : 'Enviar link'}
        </button>
      </form>
      <p className="ligacoes">
        <Link to="/entrar">Voltar para a entrada</Link>
      </p>
    </TelaDeAcesso>
  )
}
