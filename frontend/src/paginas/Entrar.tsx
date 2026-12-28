import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { chamarApi } from '../api'
import { Erro, Sucesso } from '../componentes/Avisos'
import { Campo } from '../componentes/Campo'
import { TelaDeAcesso } from '../componentes/TelaDeAcesso'
import { useSessao, type Sessao } from '../contextoDaSessao'
import { useEnvio } from '../ganchos'

export function Entrar() {
  const { entrar, aviso } = useSessao()
  const envio = useEnvio()
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')

  function enviar(evento: FormEvent) {
    evento.preventDefault()
    void envio.enviar(async () => {
      entrar(await chamarApi<Sessao>('POST', '/auth/entrar', { email, senha }))
    })
  }

  return (
    <TelaDeAcesso titulo="Entrar">
      <Sucesso mensagem={aviso} />
      <form onSubmit={enviar} noValidate>
        <Erro mensagem={envio.erro} />
        <Campo
          rotulo="E-mail"
          type="email"
          autoComplete="email"
          value={email}
          erro={envio.campos.email}
          aoMudar={setEmail}
        />
        <Campo
          rotulo="Senha"
          type="password"
          autoComplete="current-password"
          value={senha}
          erro={envio.campos.senha}
          aoMudar={setSenha}
        />
        <button type="submit" disabled={envio.enviando}>
          {envio.enviando ? 'Entrando...' : 'Entrar'}
        </button>
      </form>
      <p className="ligacoes">
        <Link to="/criar-conta">Criar conta</Link>
        <Link to="/recuperar-senha">Esqueci minha senha</Link>
      </p>
    </TelaDeAcesso>
  )
}
