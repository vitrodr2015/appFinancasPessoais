import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router'
import { comoErroDeApi } from '../api'
import { Carregando, Erro, FalhaAoCarregar, Sucesso } from '../componentes/Avisos'
import { dicaDoValor, opcoesDeCadastro, usavel } from '../cadastros'
import { AcoesDoItem } from '../componentes/AcoesDoItem'
import { AreaDeTexto, Campo, Selecao } from '../componentes/Campo'
import { ComMes } from '../componentes/ComMes'
import { Gaveta } from '../componentes/Gaveta'
import { AvisoDeExemplos } from '../componentes/Exemplos'
import { ItemDeLancamento } from '../componentes/ItemDeLancamento'
import { ItensAutomaticos } from '../componentes/ItensAutomaticos'
import { useSessao } from '../contextoDaSessao'
import type { Meses } from '../contextoDoMes'
import { formatarData, formatarMes, formatarReais, valorParaCampo, valorParaEnvio } from '../formatos'
import { useCarregar, useEnvio } from '../ganchos'
import { TIPOS, type Categoria, type Forma, type ItemAutomatico, type Lancamento, type Tipo } from '../lancamento'

type DoMes = {
  lancamentos: Lancamento[]
  automaticos: ItemAutomatico[]
  porCategoria: { id: number; nome: string; tipo: Tipo; total: string }[]
  porFormaPagamento: {
    id: number
    nome: string
    cartao: boolean
    receitas: string
    despesas: string
    guardado: string
    retirado: string
  }[]
}

export function Lancamentos() {
  return (
    <>
      <h1>Lançamentos</h1>
      <ComMes>{(mes, meses) => <DoMesEscolhido mes={mes} meses={meses} />}</ComMes>
    </>
  )
}

function DoMesEscolhido({ mes, meses }: { mes: string; meses: Meses }) {
  const { api } = useSessao()
  const categorias = useCarregar<Categoria[]>('/categorias')
  const formas = useCarregar<Forma[]>('/formas-pagamento')
  const doMes = useCarregar<DoMes>(`/lancamentos?mes=${mes}`)
  const [editando, setEditando] = useState<Lancamento | null>(null)
  const [excluindo, setExcluindo] = useState<number | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const [sucesso, setSucesso] = useState('')
  const [erroNaLista, setErroNaLista] = useState('')
  const [parametros, setParametros] = useSearchParams()
  const pediuNovo = parametros.has('novo')
  // o atalho da visão geral já chega com o formulário aberto
  const [novo, setNovo] = useState(pediuNovo)

  // o "+" da barra inferior também vale para quem já está nesta tela
  const [pedido, setPedido] = useState(pediuNovo)
  if (pedido !== pediuNovo) {
    setPedido(pediuNovo)
    if (pediuNovo) {
      setNovo(true)
      setEditando(null)
    }
  }

  useEffect(() => {
    if (pediuNovo) setParametros({}, { replace: true })
  }, [pediuNovo, setParametros])

  const falha = categorias.erro || formas.erro || doMes.erro
  if (falha) {
    return (
      <FalhaAoCarregar
        mensagem={falha}
        aoTentar={() => {
          categorias.recarregar()
          formas.recarregar()
          doMes.recarregar()
        }}
      />
    )
  }
  if (!categorias.dados || !formas.dados || !doMes.dados) return <Carregando />

  const falta = !categorias.dados.some(usavel) || !formas.dados.some(usavel)
  const { lancamentos, automaticos, porCategoria, porFormaPagamento } = doMes.dados

  function limparMensagens() {
    setSucesso('')
    setErroNaLista('')
  }

  async function excluir(lancamento: Lancamento) {
    limparMensagens()
    setOcupado(true)
    try {
      await api('DELETE', `/lancamentos/${lancamento.id}`)
      setSucesso(`"${lancamento.descricao}" foi excluído.`)
      if (editando?.id === lancamento.id) setEditando(null)
    } catch (erro) {
      setErroNaLista(comoErroDeApi(erro).message)
    } finally {
      setOcupado(false)
      setExcluindo(null)
      doMes.recarregar()
    }
  }

  return (
    <>
      <Sucesso mensagem={sucesso} />

      {falta && !editando ? (
        <p className="cartao vazio">
          Para lançar, é preciso ter ao menos uma <Link to="/categorias">categoria</Link> e uma{' '}
          <Link to="/formas-de-pagamento">forma de pagamento</Link> ativas. Cadastre ou reative e volte aqui.
        </p>
      ) : (
        <div className="gavetas uma">
          <Gaveta
            rotulo="Novo lançamento"
            destaque
            aberta={novo || editando !== null}
            aoAlternar={(abrir) => {
              setNovo(abrir)
              setEditando(null)
              limparMensagens()
            }}
          >
            <Formulario
              key={editando?.id ?? 'novo'}
              editando={editando}
              categorias={categorias.dados}
              formas={formas.dados}
              dataInicial={mes === meses.atual ? meses.hoje : ''}
              aoComecar={limparMensagens}
              aoCancelar={() => {
                setEditando(null)
                setNovo(false)
              }}
              aoSalvar={(salvo) => {
                setEditando(null)
                setNovo(false)
                setSucesso(avisoDeSalvo(salvo, mes))
                doMes.recarregar()
              }}
            />
          </Gaveta>
        </div>
      )}

      <div className="gavetas">
        <Gaveta rotulo="Fixos e parcelas do mês">
          <ItensAutomaticos itens={automaticos} />
        </Gaveta>
        <Gaveta rotulo="Totais do mês">
          {porCategoria.length === 0 ? (
            <p className="cartao vazio">Ainda não há o que somar neste mês.</p>
          ) : (
            <Totais porCategoria={porCategoria} porFormaPagamento={porFormaPagamento} />
          )}
        </Gaveta>
      </div>

      <section aria-labelledby="titulo-lista">
        <h2 id="titulo-lista">Lançamentos do mês</h2>
        <Erro mensagem={erroNaLista} />
        <AvisoDeExemplos itens={[...lancamentos, ...automaticos]} />
        {lancamentos.length === 0 ? (
          <p className="cartao vazio">Nenhum lançamento neste mês. O que você salvar aparece aqui.</p>
        ) : (
          <ul className="lista lado">
            {lancamentos.map((l) => {
              const qual = `${l.descricao}, ${formatarData(l.data)}`
              return (
                <ItemDeLancamento key={l.id} lancamento={l}>
                  {!l.exemplo && (
                    <AcoesDoItem
                      nome={qual}
                      confirmando={excluindo === l.id}
                      ocupado={ocupado}
                      aoEditar={() => {
                        limparMensagens()
                        setEditando(l)
                      }}
                      aoPedirExclusao={() => {
                        limparMensagens()
                        setExcluindo(l.id)
                      }}
                      aoExcluir={() => void excluir(l)}
                      aoCancelar={() => setExcluindo(null)}
                    />
                  )}
                </ItemDeLancamento>
              )
            })}
          </ul>
        )}
      </section>

    </>
  )
}

/** LAN-05. */
function Totais({ porCategoria, porFormaPagamento }: Pick<DoMes, 'porCategoria' | 'porFormaPagamento'>) {
  return (
    <>
      <section className="cartao" aria-labelledby="titulo-por-categoria">
        <h2 id="titulo-por-categoria">Totais por categoria</h2>
        <dl className="resumo">
          {porCategoria.map((t) => (
            <div key={t.id} className="linha">
              <dt>
                {t.nome} ({TIPOS[t.tipo]})
              </dt>
              <dd>{formatarReais(t.total)}</dd>
            </div>
          ))}
        </dl>
      </section>
      <section className="cartao" aria-labelledby="titulo-por-forma">
        <h2 id="titulo-por-forma">Totais por forma de pagamento</h2>
        <dl className="resumo">
          {porFormaPagamento.map((t) => (
            <div key={t.id} className="linha">
              <dt>
                {t.nome}
                {t.cartao && ' (cartão)'}
              </dt>
              <dd>
                {(
                  [
                    ['Receitas', t.receitas],
                    ['Despesas', t.despesas],
                    ['Guardado', t.guardado],
                    ['Retirado', t.retirado],
                  ] as const
                )
                  .filter(([, valor]) => valor !== '0.00')
                  .map(([rotulo, valor]) => (
                    <span key={rotulo}>
                      {rotulo}: {formatarReais(valor)}
                    </span>
                  ))}
              </dd>
            </div>
          ))}
        </dl>
      </section>
    </>
  )
}

/** LAN-04: quando o lançamento entra em outro mês, diz qual. */
function avisoDeSalvo(salvo: Lancamento, mesNaTela: string) {
  const { descricao, data, contaEm, faturaVenceEm } = salvo
  const fora = contaEm !== mesNaTela
  const escolha = fora ? ' Escolha esse mês para vê-lo.' : ''
  if (faturaVenceEm && (fora || !data.startsWith(contaEm))) {
    const vence = formatarData(faturaVenceEm)
    return `"${descricao}" foi salvo na fatura que vence em ${vence} e conta em ${formatarMes(contaEm)}.${escolha}`
  }
  return fora ? `"${descricao}" foi salvo em ${formatarMes(contaEm)}.${escolha}` : `"${descricao}" foi salvo.`
}

type PropsDoFormulario = {
  editando: Lancamento | null
  categorias: Categoria[]
  formas: Forma[]
  dataInicial: string
  aoComecar: () => void
  aoCancelar: () => void
  aoSalvar: (salvo: Lancamento) => void
}

function Formulario(props: PropsDoFormulario) {
  const { editando, categorias, formas, dataInicial, aoComecar, aoCancelar, aoSalvar } = props
  const { api } = useSessao()
  const envio = useEnvio()
  const form = useRef<HTMLFormElement>(null)
  const vazio = {
    data: dataInicial,
    descricao: '',
    categoriaId: '',
    formaPagamentoId: '',
    valor: '',
    observacao: '',
  }
  const [campos, setCampos] = useState(() =>
    editando
      ? {
          data: editando.data,
          descricao: editando.descricao,
          categoriaId: String(editando.categoriaId),
          formaPagamentoId: String(editando.formaPagamentoId),
          valor: valorParaCampo(editando.valor),
          observacao: editando.observacao ?? '',
        }
      : vazio,
  )
  const mudar = (parte: Partial<typeof campos>) => setCampos((atual) => ({ ...atual, ...parte }))

  // abrir o formulário, para novo ou para editar, leva direto a ele
  useEffect(() => {
    form.current?.scrollIntoView?.({ block: 'nearest' })
    form.current?.querySelector('input')?.focus()
  }, [])

  const categoria = categorias.find((c) => String(c.id) === campos.categoriaId)
  const forma = formas.find((f) => String(f.id) === campos.formaPagamentoId)
  function salvar(evento: FormEvent) {
    evento.preventDefault()
    aoComecar()
    void envio.enviar(async () => {
      const corpo = {
        data: campos.data,
        descricao: campos.descricao,
        categoriaId: campos.categoriaId ? Number(campos.categoriaId) : null,
        formaPagamentoId: campos.formaPagamentoId ? Number(campos.formaPagamentoId) : null,
        valor: valorParaEnvio(campos.valor),
        observacao: campos.observacao,
      }
      const salvo = editando
        ? await api<Lancamento>('PUT', `/lancamentos/${editando.id}`, corpo)
        : await api<Lancamento>('POST', '/lancamentos', corpo)
      setCampos(vazio)
      aoSalvar(salvo)
    })
  }

  return (
    <form ref={form} className="cartao" onSubmit={salvar} noValidate>
      <h2>{editando ? `Editar "${editando.descricao}"` : 'Novo lançamento'}</h2>
      <Erro mensagem={envio.erro} />
      <div className="grade">
        <Campo
          rotulo="Data"
          type="date"
          min="2000-01-01"
          max="2102-12-31"
          value={campos.data}
          erro={envio.campos.data}
          aoMudar={(data) => mudar({ data })}
        />
        <Campo
          rotulo="Descrição"
          maxLength={100}
          value={campos.descricao}
          erro={envio.campos.descricao}
          aoMudar={(descricao) => mudar({ descricao })}
        />
        <Selecao
          rotulo="Categoria"
          value={campos.categoriaId}
          opcoes={opcoesDeCadastro(categorias, editando?.categoriaId, (c) => `${c.nome} (${TIPOS[c.tipo]})`)}
          erro={envio.campos.categoriaId}
          dica={categoria ? `Tipo: ${TIPOS[categoria.tipo]}, definido pela categoria.` : undefined}
          aoMudar={(categoriaId) => mudar({ categoriaId })}
        />
        <Selecao
          rotulo="Forma de pagamento"
          value={campos.formaPagamentoId}
          opcoes={opcoesDeCadastro(formas, editando?.formaPagamentoId, (f) => f.nome)}
          erro={envio.campos.formaPagamentoId}
          dica={
            forma?.cartao
              ? `Cartão que fecha dia ${forma.diaFechamento} e vence dia ${forma.diaVencimento}.`
              : undefined
          }
          aoMudar={(formaPagamentoId) => mudar({ formaPagamentoId })}
        />
        <Campo
          rotulo="Valor (R$)"
          inputMode="decimal"
          value={campos.valor}
          erro={envio.campos.valor}
          dica={dicaDoValor(campos.valor)}
          aoMudar={(valor) => mudar({ valor })}
        />
        <AreaDeTexto
          rotulo="Observação (opcional)"
          maxLength={500}
          rows={2}
          value={campos.observacao}
          erro={envio.campos.observacao}
          aoMudar={(observacao) => mudar({ observacao })}
        />
      </div>
      <div className="botoes">
        <button type="submit" disabled={envio.enviando}>
          {envio.enviando ? 'Salvando...' : editando ? 'Salvar alterações' : 'Adicionar'}
        </button>
        <button type="button" className="secundario" onClick={aoCancelar}>
          {editando ? 'Cancelar edição' : 'Cancelar'}
        </button>
      </div>
    </form>
  )
}
