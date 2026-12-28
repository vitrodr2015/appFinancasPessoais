import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { chamarApi } from '../api'
import { Erro } from '../componentes/Avisos'
import { Campo } from '../componentes/Campo'
import { TelaDeAcesso } from '../componentes/TelaDeAcesso'
import { useSessao } from '../contextoDaSessao'
import { useEnvio } from '../ganchos'

export function RedefinirSenha() {
  const { hash } = useLocation()
  const codigo = new URLSearchParams(hash.slice(1)).get('codigo') ?? ''
  // um link novo aberto na mesma aba começa a tela do zero
  return <Formulario key={codigo} codigo={codigo} />
}

function Formulario({ codigo }: { codigo: string }) {
  const { sair } = useSessao()
  const navegar = useNavigate()
  const envio = useEnvio()
  const [novaSenha, setNovaSenha] = useState('')

  function enviar(evento: FormEvent) {
    evento.preventDefault()
    void envio.enviar(async () => {
      await chamarApi('POST', '/auth/redefinir-senha', { codigo, novaSenha })
      // os tokens antigos deixaram de valer
      sair('Senha trocada. Entre com a nova senha.')
      navegar('/entrar', { replace: true })
    })
  }

  return (
    <TelaDeAcesso titulo="Nova senha">
      {codigo ? (
        <form onSubmit={enviar} noValidate>
          <Erro mensagem={envio.campos.codigo ?? envio.erro} />
          <Campo
            rotulo="Nova senha"
            type="password"
            autoComplete="new-password"
            value={novaSenha}
            erro={envio.campos.novaSenha}
            dica="Pelo menos 8 caracteres."
            aoMudar={setNovaSenha}
          />
          <button type="submit" disabled={envio.enviando}>
            {envio.enviando ? 'Salvando...' : 'Salvar nova senha'}
          </button>
        </form>
      ) : (
        <Erro mensagem="O link está incompleto. Abra o link do e-mail outra vez ou peça um novo." />
      )}
      <p className="ligacoes">
        <Link to="/recuperar-senha">Pedir um novo link</Link>
        <Link to="/entrar">Voltar para a entrada</Link>
      </p>
    </TelaDeAcesso>
  )
}
