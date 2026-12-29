import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { chamarApi } from '../api'
import { Erro } from '../componentes/Avisos'
import { Campo } from '../componentes/Campo'
import { TelaDeAcesso } from '../componentes/TelaDeAcesso'
import { useSessao, type Sessao } from '../contextoDaSessao'
import { useEnvio } from '../ganchos'

export function CriarConta() {
  const { entrar } = useSessao()
  const envio = useEnvio()
  const [nome, setNome] = useState('')
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')

  function enviar(evento: FormEvent) {
    evento.preventDefault()
    void envio.enviar(async () => {
      entrar(await chamarApi<Sessao>('POST', '/auth/cadastro', { nome, email, senha }))
    })
  }

  return (
    <TelaDeAcesso titulo="Criar conta">
      <form onSubmit={enviar} noValidate>
        <Erro mensagem={envio.erro} />
        <Campo rotulo="Nome" autoComplete="name" value={nome} erro={envio.campos.nome} aoMudar={setNome} />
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
          autoComplete="new-password"
          value={senha}
          erro={envio.campos.senha}
          dica="Pelo menos 8 caracteres."
          aoMudar={setSenha}
        />
        <p>
          Ao criar a conta, você aceita os <Link to="/termos">Termos de uso</Link>. Saiba o que é guardado na{' '}
          <Link to="/privacidade">Política de privacidade</Link>.
        </p>
        <button type="submit" disabled={envio.enviando}>
          {envio.enviando ? 'Criando...' : 'Criar conta'}
        </button>
      </form>
      <p className="ligacoes">
        <Link to="/entrar">Já tenho conta</Link>
      </p>
    </TelaDeAcesso>
  )
}
