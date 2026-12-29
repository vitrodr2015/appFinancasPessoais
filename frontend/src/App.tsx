import { NavLink, Navigate, Outlet, Route, Routes } from 'react-router'
import { useSessao } from './contextoDaSessao'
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
import { RedefinirSenha } from './paginas/RedefinirSenha'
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
        <Route element={<AreaLogada />}>
          <Route path="/visao-geral" element={<VisaoGeral />} />
          <Route path="/lancamentos" element={<Lancamentos />} />
          <Route path="/fixos" element={<Fixos />} />
          <Route path="/parcelamentos" element={<Parcelamentos />} />
          <Route path="/metas" element={<Metas />} />
          <Route path="/conferencia" element={<Conferencia />} />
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
  return sessao ? <Navigate to="/categorias" replace /> : <Outlet />
}

function AreaLogada() {
  const { sessao, sair } = useSessao()
  if (!sessao) return <Navigate to="/entrar" replace />
  return (
    // a chave recria todas as telas quando o usuário muda: nada do anterior fica na memória
    <div key={sessao.token}>
      <header className="topo">
        <span className="marca">Minhas finanças</span>
        <span className="quem">{sessao.usuario.nome}</span>
        <button type="button" className="secundario" onClick={() => sair()}>
          Sair
        </button>
        <nav aria-label="Principal">
          <NavLink to="/visao-geral">Visão geral</NavLink>
          <NavLink to="/lancamentos">Lançamentos</NavLink>
          <NavLink to="/fixos">Fixos</NavLink>
          <NavLink to="/parcelamentos">Parcelamentos</NavLink>
          <NavLink to="/metas">Metas</NavLink>
          <NavLink to="/conferencia">Conferência</NavLink>
          <NavLink to="/categorias">Categorias</NavLink>
          <NavLink to="/formas-de-pagamento">Formas de pagamento</NavLink>
          <NavLink to="/configuracoes">Configurações</NavLink>
          <NavLink to="/conta">Minha conta</NavLink>
        </nav>
      </header>
      <main>
        <ProvedorDoMes>
          <Outlet />
        </ProvedorDoMes>
      </main>
    </div>
  )
}
