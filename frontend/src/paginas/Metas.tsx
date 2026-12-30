import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { comoErroDeApi, inteiroOuTexto } from '../api'
import { dicaDoValor } from '../cadastros'
import { Carregando, Erro, FalhaAoCarregar, Sucesso } from '../componentes/Avisos'
import { Barra } from '../componentes/Barras'
import { Campo, Selecao } from '../componentes/Campo'
import { ComMes } from '../componentes/ComMes'
import { Gaveta } from '../componentes/Gaveta'
import { Valores } from '../componentes/Valores'
import { useSessao } from '../contextoDaSessao'
import { tomDoEstado, type Estado } from '../estados'
import { formatarMes, formatarReais, valorParaCampo, valorParaEnvio } from '../formatos'
import { useCarregar, useEnvio } from '../ganchos'
import { inicial } from '../inicial'

type Plano = {
  rendaInformada: string
  tipoAporte: 'VALOR_FIXO' | 'PERCENTUAL'
  modo: 'RESERVA_PRIMEIRO' | 'CONTAS_PRIMEIRO'
  aporte: string
  jaGuardado: string
  mesesDesejados: number
}

type MetaDaCategoria = {
  categoriaId: number
  categoria: string
  ativa: boolean
  peso: number
  sugerida: string
  meta: string
  editada: boolean
}

type MetasDoMes = {
  renda: string
  rendaDasReceitasFixas: boolean
  aporte: string
  disponivel: string
  total: string
  parcelas: string
  categorias: MetaDaCategoria[]
}

/** VIS-17: o gasto de cada meta e o tamanho da barra, os mesmos da conferência. */
type Gasto = { categoriaId: number; realizado: string; estado: Estado; barra: string }

type Totais = { mes: string | null; renda: string; aporte: string; metas: string; parcelas: string }

type MetasDoAno = { ano: number; meses: Totais[]; total: Totais }

export function Metas() {
  // cada mudança no plano ou em uma meta refaz as contas que estão na tela
  const [plano, setPlano] = useState(0)
  const [aberto, setAberto] = useState(false)
  const [sucesso, setSucesso] = useState('')

  return (
    <>
      <h1>Metas</h1>
      <Sucesso mensagem={sucesso} />
      <div className="gavetas uma">
        <Gaveta
          rotulo="Plano da reserva"
          aberta={aberto}
          aoAlternar={(abrir) => {
            setAberto(abrir)
            setSucesso('')
          }}
        >
          <PlanoDaReserva
            aoSalvar={() => {
              setPlano((n) => n + 1)
              setAberto(false)
              setSucesso('Plano salvo.')
            }}
          />
        </Gaveta>
      </div>
      <ComMes>{(mes, meses) => <DoMes key={plano} mes={mes} anos={anosDe(meses.meses)} />}</ComMes>
    </>
  )
}

const anosDe = (meses: { valor: string }[]) => [...new Set(meses.map((m) => m.valor.slice(0, 4)))]

function PlanoDaReserva({ aoSalvar }: { aoSalvar: () => void }) {
  const carga = useCarregar<Plano>('/plano-reserva')
  if (carga.dados) return <FormularioDoPlano inicial={carga.dados} aoSalvar={aoSalvar} />
  return carga.erro ? <FalhaAoCarregar mensagem={carga.erro} aoTentar={carga.recarregar} /> : <Carregando />
}

function FormularioDoPlano({ inicial, aoSalvar }: { inicial: Plano; aoSalvar: () => void }) {
  const { api } = useSessao()
  const envio = useEnvio()
  const [campos, setCampos] = useState(() => ({
    rendaInformada: valorParaCampo(inicial.rendaInformada),
    tipoAporte: inicial.tipoAporte as string,
    modo: inicial.modo as string,
    aporte: valorParaCampo(inicial.aporte),
    jaGuardado: valorParaCampo(inicial.jaGuardado),
    mesesDesejados: String(inicial.mesesDesejados),
  }))
  const mudar = (parte: Partial<typeof campos>) => setCampos((atual) => ({ ...atual, ...parte }))
  const percentual = campos.tipoAporte === 'PERCENTUAL'

  function salvar(evento: FormEvent) {
    evento.preventDefault()
    void envio.enviar(async () => {
      await api<Plano>('PUT', '/plano-reserva', {
        rendaInformada: valorParaEnvio(campos.rendaInformada),
        tipoAporte: campos.tipoAporte,
        modo: campos.modo,
        aporte: valorParaEnvio(campos.aporte),
        jaGuardado: valorParaEnvio(campos.jaGuardado),
        mesesDesejados: inteiroOuTexto(campos.mesesDesejados),
      })
      aoSalvar()
    })
  }

  return (
    <form className="cartao" onSubmit={salvar} noValidate aria-labelledby="titulo-plano">
      <h2 id="titulo-plano">Plano da reserva</h2>
      <Erro mensagem={envio.erro} />
      <div className="grade">
        <Campo
          rotulo="Renda mensal (R$)"
          inputMode="decimal"
          value={campos.rendaInformada}
          erro={envio.campos.rendaInformada}
          dica="Usada nos meses sem receita fixa."
          aoMudar={(rendaInformada) => mudar({ rendaInformada })}
        />
        <Selecao
          rotulo="Guardar por mês"
          value={campos.tipoAporte}
          opcoes={{ VALOR_FIXO: 'Um valor fixo', PERCENTUAL: 'Um percentual' }}
          erro={envio.campos.tipoAporte}
          aoMudar={(tipoAporte) => mudar({ tipoAporte })}
        />
        <Campo
          rotulo={percentual ? 'Percentual a guardar (%)' : 'Valor a guardar (R$)'}
          inputMode="decimal"
          value={campos.aporte}
          erro={envio.campos.aporte}
          dica={percentual ? 'De 0 a 100.' : dicaDoValor(campos.aporte)}
          aoMudar={(aporte) => mudar({ aporte })}
        />
        <Selecao
          rotulo="Modo"
          value={campos.modo}
          opcoes={{ RESERVA_PRIMEIRO: 'Reserva primeiro', CONTAS_PRIMEIRO: 'Contas primeiro' }}
          erro={envio.campos.modo}
          dica="Só muda o percentual: sobre a renda toda, ou sobre o que sobra dos fixos e parcelas."
          aoMudar={(modo) => mudar({ modo })}
        />
        <Campo
          rotulo="Já guardado (R$)"
          inputMode="decimal"
          value={campos.jaGuardado}
          erro={envio.campos.jaGuardado}
          dica="O que você tinha antes de registrar aqui."
          aoMudar={(jaGuardado) => mudar({ jaGuardado })}
        />
        <Campo
          rotulo="Meses de despesa na reserva"
          inputMode="numeric"
          value={campos.mesesDesejados}
          erro={envio.campos.mesesDesejados}
          dica="De 1 a 60."
          aoMudar={(mesesDesejados) => mudar({ mesesDesejados })}
        />
      </div>
      <div className="botoes">
        <button type="submit" disabled={envio.enviando}>
          {envio.enviando ? 'Salvando...' : 'Salvar plano'}
        </button>
      </div>
    </form>
  )
}

function DoMes({ mes, anos }: { mes: string; anos: string[] }) {
  const carga = useCarregar<MetasDoMes>(`/metas?mes=${mes}`)
  const gastos = useCarregar<{ categorias: Gasto[] }>(`/conferencia?mes=${mes}`)
  const [sucesso, setSucesso] = useState('')
  const [alteracoes, setAlteracoes] = useState(0)

  function conteudo() {
    const falha = carga.erro || gastos.erro
    if (falha) {
      return (
        <FalhaAoCarregar
          mensagem={falha}
          aoTentar={() => {
            carga.recarregar()
            gastos.recarregar()
          }}
        />
      )
    }
    if (!carga.dados || !gastos.dados) return <Carregando />
    const porCategoria = new Map(gastos.dados.categorias.map((g) => [g.categoriaId, g]))
    const metas = carga.dados
    return (
      <>
        <section className="cartao" aria-labelledby="titulo-planejamento">
          <h2 id="titulo-planejamento">Planejamento do mês</h2>
          <Valores
            itens={[
              [metas.rendaDasReceitasFixas ? 'Renda (receitas fixas)' : 'Renda (informada no plano)', formatarReais(metas.renda)],
              ['A guardar', formatarReais(metas.aporte)],
              ['Para dividir nas metas', formatarReais(metas.disponivel)],
              ['Total das metas', formatarReais(metas.total)],
              ['Parcelas já comprometidas', formatarReais(metas.parcelas)],
            ]}
          />
        </section>

        <div className="gavetas uma">
          <Gaveta rotulo="Totais por mês e do ano">
            <DoAno anoInicial={mes.slice(0, 4)} anos={anos} versao={alteracoes} />
          </Gaveta>
        </div>

        <section aria-labelledby="titulo-categorias">
          <h2 id="titulo-categorias">Metas por categoria</h2>
          <Sucesso mensagem={sucesso} />
          {metas.categorias.length === 0 ? (
            <p className="cartao vazio">
              Nenhuma categoria de despesa. <Link to="/categorias">Cadastre uma categoria</Link> para receber metas.
            </p>
          ) : (
            <ul className="lista colunas">
              {metas.categorias.map((c) => (
                <Categoria
                  key={`${c.categoriaId} ${c.meta} ${c.editada}`}
                  categoria={c}
                  gasto={porCategoria.get(c.categoriaId)}
                  mes={mes}
                  aoComecar={() => setSucesso('')}
                  aoMudar={(mensagem, novas) => {
                    setSucesso(mensagem)
                    setAlteracoes((n) => n + 1)
                    if (novas) carga.definir(novas)
                    else carga.recarregar()
                    gastos.recarregar()
                  }}
                />
              ))}
            </ul>
          )}
        </section>
      </>
    )
  }

  return (
    <>
      {conteudo()}
    </>
  )
}

type PropsDaCategoria = {
  categoria: MetaDaCategoria
  gasto?: Gasto
  mes: string
  aoComecar: () => void
  /** Sem as metas novas, a tela busca de novo. */
  aoMudar: (mensagem: string, novas?: MetasDoMes) => void
}

function Categoria({ categoria: c, gasto, mes, aoComecar, aoMudar }: PropsDaCategoria) {
  const { api } = useSessao()
  const envio = useEnvio()
  const [valor, setValor] = useState(() => valorParaCampo(c.meta))
  const [voltando, setVoltando] = useState(false)
  const [erroAoVoltar, setErroAoVoltar] = useState('')
  // categoria desativada só muda a meta que já tinha sido alterada
  const editavel = c.ativa || c.editada

  function salvar(evento: FormEvent) {
    evento.preventDefault()
    aoComecar()
    void envio.enviar(async () => {
      const novas = await api<MetasDoMes>('PUT', '/metas', {
        categoriaId: c.categoriaId,
        mes,
        valor: valorParaEnvio(valor),
      })
      aoMudar(`Meta de ${c.categoria} salva.`, novas)
    })
  }

  async function voltar() {
    aoComecar()
    setErroAoVoltar('')
    setVoltando(true)
    try {
      await api('DELETE', `/metas?categoriaId=${c.categoriaId}&mes=${mes}`)
      aoMudar(`Meta de ${c.categoria} voltou à sugerida.`)
    } catch (erro) {
      setErroAoVoltar(comoErroDeApi(erro).message)
      setVoltando(false)
    }
  }

  return (
    <li className={c.ativa ? 'cartao' : 'cartao inativa'}>
      <div className="titulo-item" {...inicial(c.categoria, c.categoriaId)}>
        <strong>{c.categoria}</strong>
        {!c.ativa && <span className="selo">Inativa</span>}
        {c.editada && <span className="selo">Editada</span>}
        <small>
          Peso {c.peso} · sugerida {formatarReais(c.sugerida)}
        </small>
      </div>
      <span className="valor">{formatarReais(c.meta)}</span>
      {gasto && (
        <div className="gasto-da-meta">
          <small className="dica">Gasto no mês: {formatarReais(gasto.realizado)}</small>
          <Barra tamanho={gasto.barra} tom={tomDoEstado(gasto.estado)} />
        </div>
      )}
      {editavel && (
        <Gaveta rotulo="Editar meta" nome={`Editar meta de ${c.categoria}`}>
          <form className="linha-de-meta" onSubmit={salvar} noValidate>
            <Erro mensagem={envio.erro || erroAoVoltar} />
            <Campo
              rotulo={`Meta de ${c.categoria} (R$)`}
              inputMode="decimal"
              value={valor}
              erro={envio.campos.valor ?? envio.campos.categoriaId}
              dica={dicaDoValor(valor)}
              aoMudar={setValor}
            />
            <div className="botoes">
              <button type="submit" disabled={envio.enviando} aria-label={`Salvar meta de ${c.categoria}`}>
                {envio.enviando ? 'Salvando...' : 'Salvar meta'}
              </button>
              {c.editada && (
                <button
                  type="button"
                  className="secundario"
                  disabled={voltando}
                  aria-label={`Voltar à sugerida em ${c.categoria}`}
                  onClick={() => void voltar()}
                >
                  Voltar à sugerida
                </button>
              )}
            </div>
          </form>
        </Gaveta>
      )}
    </li>
  )
}

function DoAno({ anoInicial, anos, versao }: { anoInicial: string; anos: string[]; versao: number }) {
  const [ano, setAno] = useState(anoInicial)

  return (
    <section className="cartao" aria-labelledby="titulo-ano">
      <h2 id="titulo-ano">Totais por mês e do ano</h2>
      <div className="seletor-de-mes">
        <Selecao rotulo="Ano" value={ano} opcoes={anos.map((a): [string, string] => [a, a])} aoMudar={setAno} />
      </div>
      <TabelaDoAno key={`${ano} ${versao}`} ano={ano} />
    </section>
  )
}

function TabelaDoAno({ ano }: { ano: string }) {
  const carga = useCarregar<MetasDoAno>(`/metas/ano?ano=${ano}`)
  if (carga.erro) return <FalhaAoCarregar mensagem={carga.erro} aoTentar={carga.recarregar} />
  if (!carga.dados) return <Carregando />

  const linha = (titulo: string, t: Totais) => (
    <li key={titulo}>
      <h3>{titulo}</h3>
      <Valores
        itens={[
          ['Metas', formatarReais(t.metas)],
          ['Parcelas', formatarReais(t.parcelas)],
          ['A guardar', formatarReais(t.aporte)],
          ['Renda', formatarReais(t.renda)],
        ]}
      />
    </li>
  )

  return (
    <ul className="ano">
      {linha(`Ano de ${carga.dados.ano}`, carga.dados.total)}
      {carga.dados.meses.map((t) => linha(formatarMes(t.mes!), t))}
    </ul>
  )
}
