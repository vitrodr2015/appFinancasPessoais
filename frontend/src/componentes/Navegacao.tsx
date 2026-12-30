import { useEffect, useRef, useState } from 'react'
import { Link, NavLink, useLocation } from 'react-router'

type Props = { nome: string; aoSair: () => void }

type Destino = [caminho: string, rotulo: string]

const PRINCIPAIS: Destino[] = [
  ['/visao-geral', 'Início'],
  ['/lancamentos', 'Lançamentos'],
  ['/relatorios', 'Relatórios'],
]

const METAS: Destino = ['/metas', 'Metas']

const PLANEJAMENTO: Destino[] = [
  ['/fixos', 'Fixos'],
  ['/parcelamentos', 'Parcelamentos'],
  METAS,
  ['/conferencia', 'Conferência'],
]

const CADASTROS: Destino[] = [
  ['/categorias', 'Categorias'],
  ['/formas-de-pagamento', 'Formas de pagamento'],
  ['/configuracoes', 'Configurações'],
]

const CONTA: Destino[] = [
  ['/conta', 'Minha conta'],
  ['/ajuda', 'Ajuda'],
]

const links = (destinos: Destino[]) =>
  destinos.map(([caminho, rotulo]) => (
    <NavLink key={caminho} to={caminho}>
      {rotulo}
    </NavLink>
  ))

function Grupo({ titulo, destinos }: { titulo: string; destinos: Destino[] }) {
  return (
    <div role="group" aria-label={titulo} className="grupo-do-menu">
      <p aria-hidden="true">{titulo}</p>
      {links(destinos)}
    </div>
  )
}

/** VIS-16, no computador: menu lateral agrupado. */
export function MenuLateral({ nome, aoSair }: Props) {
  return (
    <header className="lateral">
      <p className="marca">Minhas finanças</p>
      <nav aria-label="Principal">
        {links(PRINCIPAIS)}
        <Grupo titulo="Planejamento" destinos={PLANEJAMENTO} />
        <Grupo titulo="Cadastros" destinos={CADASTROS} />
        <Grupo titulo="Conta" destinos={CONTA} />
      </nav>
      <div className="sessao">
        <span className="quem" title={nome}>
          {nome}
        </span>
        <button type="button" onClick={aoSair}>
          Sair
        </button>
      </div>
    </header>
  )
}

/** VIS-16, no celular: barra inferior com o botão de novo lançamento; "Mais" abre o restante das telas. */
export function BarraInferior({ nome, aoSair }: Props) {
  const [aberto, setAberto] = useState(false)
  const botao = useRef<HTMLButtonElement>(null)
  const { pathname } = useLocation()
  const [onde, setOnde] = useState(pathname)
  // mudou de tela por qualquer caminho: o "Mais" fecha
  if (onde !== pathname) {
    setOnde(pathname)
    setAberto(false)
  }
  const noMais = [...PLANEJAMENTO, ...CADASTROS, ...CONTA].some(
    ([caminho]) => caminho === pathname && caminho !== METAS[0],
  )

  useEffect(() => {
    if (!aberto) return
    const aoTeclar = (evento: KeyboardEvent) => {
      if (evento.key !== 'Escape') return
      setAberto(false)
      botao.current?.focus()
    }
    document.addEventListener('keydown', aoTeclar)
    return () => document.removeEventListener('keydown', aoTeclar)
  }, [aberto])

  return (
    <>
      {aberto && <div className="fundo-do-mais" onClick={() => setAberto(false)} />}
      <nav aria-label="Principal" className="barra-inferior">
        {links(PRINCIPAIS.slice(0, 2))}
        <Link to="/lancamentos?novo=1" className="novo" aria-label="Novo lançamento" onClick={() => setAberto(false)}>
          <span aria-hidden="true">+</span>
        </Link>
        {links([PRINCIPAIS[2], METAS])}
        <button
          ref={botao}
          type="button"
          className={noMais ? 'mais atual' : 'mais'}
          aria-current={noMais ? 'true' : undefined}
          aria-expanded={aberto}
          aria-controls="menu-mais"
          onClick={() => setAberto(!aberto)}
        >
          Mais
        </button>
        <div
          id="menu-mais"
          className="folha"
          hidden={!aberto}
          // tocar no link da tela em que já se está também fecha
          onClick={(evento) => {
            if ((evento.target as Element).closest('a')) setAberto(false)
          }}
        >
          <Grupo titulo="Planejamento" destinos={PLANEJAMENTO.filter((d) => d !== METAS)} />
          <Grupo titulo="Cadastros" destinos={CADASTROS} />
          <Grupo titulo="Conta" destinos={CONTA} />
          <div className="sessao">
            <span className="quem">{nome}</span>
            <button type="button" className="secundario" onClick={aoSair}>
              Sair
            </button>
          </div>
        </div>
      </nav>
    </>
  )
}
