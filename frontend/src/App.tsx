import { Navigate, Outlet, Route, Routes } from 'react-router'
import { BarraInferior, MenuLateral } from './componentes/Navegacao'
import { useSessao } from './contextoDaSessao'
import { useCelular } from './ganchos'
import { Ajuda } from './paginas/Ajuda'
import { Categorias } from './paginas/Categorias'
import { Conferencia } from './paginas/Conferencia'
import { Configuracoes } from './paginas/Configuracoes'
import { Conta } from './paginas/Conta'
import { CriarConta } from './paginas/CriarConta'
import { Entrar } from './paginas/Entrar'
import { Fixos } from './paginas/Fixos'
import { FormasDePagamento } from './paginas/FormasDePagamento'
import { Lancamentos } from './paginas/Lancamentos'
import { Metas } from './paginas/Metas'
import { Parcelamentos } from './paginas/Parcelamentos'
import { RecuperarSenha } from './paginas/RecuperarSenha'
import { Privacidade } from './paginas/Privacidade'
import { RedefinirSenha } from './paginas/RedefinirSenha'
import { Relatorios } from './paginas/Relatorios'
import { Termos } from './paginas/Termos'
import { VisaoGeral } from './paginas/VisaoGeral'
import { ProvedorDoMes } from './mes'
import { ProvedorDeSessao } from './sessao'

export function App() {
  return (
    <ProvedorDeSessao>
      <Routes>
        <Route element={<SoSemSessao />}>
          <Route path="/entrar" element={<Entrar />} />
          <Route path="/criar-conta" element={<CriarConta />} />
          <Route path="/recuperar-senha" element={<RecuperarSenha />} />
        </Route>
        <Route path="/redefinir-senha" element={<RedefinirSenha />} />
        <Route path="/termos" element={<Termos />} />
        <Route path="/privacidade" element={<Privacidade />} />
        <Route element={<AreaLogada />}>
          <Route path="/visao-geral" element={<VisaoGeral />} />
          <Route path="/lancamentos" element={<Lancamentos />} />
          <Route path="/fixos" element={<Fixos />} />
          <Route path="/parcelamentos" element={<Parcelamentos />} />
          <Route path="/metas" element={<Metas />} />
          <Route path="/conferencia" element={<Conferencia />} />
          <Route path="/relatorios" element={<Relatorios />} />
          <Route path="/ajuda" element={<Ajuda />} />
          <Route path="/categorias" element={<Categorias />} />
          <Route path="/formas-de-pagamento" element={<FormasDePagamento />} />
          <Route path="/configuracoes" element={<Configuracoes />} />
          <Route path="/conta" element={<Conta />} />
        </Route>
        <Route path="*" element={<Navigate to="/visao-geral" replace />} />
      </Routes>
    </ProvedorDeSessao>
  )
}

function SoSemSessao() {
  const { sessao } = useSessao()
  // VIS-12: quem entra ou cria a conta cai na visão do mês
  return sessao ? <Navigate to="/visao-geral" replace /> : <Outlet />
}

function AreaLogada() {
  const { sessao, sair } = useSessao()
  const celular = useCelular()
  if (!sessao) return <Navigate to="/entrar" replace />
  const menu = { nome: sessao.usuario.nome, aoSair: () => sair() }
  return (
    // a chave recria todas as telas quando o usuário muda: nada do anterior fica na memória
    <div key={sessao.token} className="moldura">
      {!celular && <MenuLateral {...menu} />}
      <main className="conteudo">
        <ProvedorDoMes>
          <Outlet />
        </ProvedorDoMes>
      </main>
      {celular && <BarraInferior {...menu} />}
    </div>
  )
}
