import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router'
import { comoErroDeApi } from '../api'
import { Carregando, Erro, FalhaAoCarregar, Sucesso } from '../componentes/Avisos'
import { AreaDeTexto, Campo, Selecao } from '../componentes/Campo'
import { ComMes } from '../componentes/ComMes'
import { ItemDeLancamento } from '../componentes/ItemDeLancamento'
import { useSessao } from '../contextoDaSessao'
import type { Meses } from '../contextoDoMes'
import { formatarData, formatarMes, formatarReais, valorParaCampo, valorParaEnvio } from '../formatos'
import { useCarregar, useEnvio } from '../ganchos'
import { TIPOS, type Lancamento, type Tipo } from '../lancamento'

type Categoria = { id: number; nome: string; tipo: Tipo; ativa: boolean }
type Forma = {
  id: number
  nome: string
  ativa: boolean
  cartao: boolean
  diaFechamento: number | null
  diaVencimento: number | null
}

type DoMes = {
  lancamentos: Lancamento[]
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

  const falta = !categorias.dados.some((c) => c.ativa) || !formas.dados.some((f) => f.ativa)
  const { lancamentos, porCategoria, porFormaPagamento } = doMes.dados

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
        <Formulario
          key={editando?.id ?? 'novo'}
          editando={editando}
          categorias={categorias.dados}
          formas={formas.dados}
          dataInicial={mes === meses.atual ? meses.hoje : ''}
          aoComecar={limparMensagens}
          aoCancelar={() => setEditando(null)}
          aoSalvar={(salvo) => {
            setEditando(null)
            setSucesso(avisoDeSalvo(salvo, mes))
            doMes.recarregar()
          }}
        />
      )}

      <section aria-labelledby="titulo-lista">
        <h2 id="titulo-lista">Lançamentos do mês</h2>
        <Erro mensagem={erroNaLista} />
        {lancamentos.length === 0 ? (
          <p className="cartao vazio">Nenhum lançamento neste mês. O que você salvar aparece aqui.</p>
        ) : (
          <ul className="lista">
            {lancamentos.map((l) => {
              const qual = `${l.descricao}, ${formatarData(l.data)}`
              return (
                <ItemDeLancamento key={l.id} lancamento={l}>
                  {excluindo === l.id ? (
                    <div className="botoes" role="group" aria-label={`Confirmar exclusão de ${qual}`}>
                      <span>Excluir de vez?</span>
                      <button type="button" className="perigo" disabled={ocupado} onClick={() => void excluir(l)}>
                        Sim, excluir
                      </button>
                      <button type="button" className="secundario" onClick={() => setExcluindo(null)}>
                        Cancelar
                      </button>
                    </div>
                  ) : (
                    <div className="botoes">
                      <button
                        type="button"
                        className="secundario"
                        aria-label={`Editar ${qual}`}
                        onClick={() => {
                          limparMensagens()
                          setEditando(l)
                        }}
                      >
                        Editar
                      </button>
                      <button
                        type="button"
                        className="secundario"
                        aria-label={`Excluir ${qual}`}
                        onClick={() => {
                          limparMensagens()
                          setExcluindo(l.id)
                        }}
                      >
                        Excluir
                      </button>
                    </div>
                  )}
                </ItemDeLancamento>
              )
            })}
          </ul>
        )}
      </section>

      {lancamentos.length > 0 && (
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
      )}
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
  const [parametros, setParametros] = useSearchParams()
  const pediuNovo = parametros.has('novo')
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

  // o atalho da visão geral e o botão "Editar" levam direto ao formulário
  useEffect(() => {
    if (editando || pediuNovo) {
      form.current?.scrollIntoView({ block: 'nearest' })
      form.current?.querySelector('input')?.focus()
    }
    if (pediuNovo) setParametros({}, { replace: true })
  }, [editando, pediuNovo, setParametros])

  // as desativadas só aparecem no lançamento que já as usa
  const oferecidas = <T extends { id: number; nome: string; ativa: boolean }>(
    lista: T[],
    atual: number | undefined,
    texto: (item: T) => string,
  ): [string, string][] => [
    ['', 'Escolha...'],
    ...lista
      .filter((item) => item.ativa || item.id === atual)
      .map((item): [string, string] => [String(item.id), texto(item) + (item.ativa ? '' : ' (desativada)')]),
  ]

  const categoria = categorias.find((c) => String(c.id) === campos.categoriaId)
  const forma = formas.find((f) => String(f.id) === campos.formaPagamentoId)
  const valor = valorParaEnvio(campos.valor)
  // mostra o que será gravado antes de salvar, porque "1.234" e "12.34" se leem de jeitos diferentes
  const previa = valor && /^\d{1,13}(\.\d{1,2})?$/.test(valor) ? `Será gravado ${formatarReais(valor)}.` : null

  function salvar(evento: FormEvent) {
    evento.preventDefault()
    aoComecar()
    void envio.enviar(async () => {
      const corpo = {
        data: campos.data,
        descricao: campos.descricao,
        categoriaId: campos.categoriaId ? Number(campos.categoriaId) : null,
        formaPagamentoId: campos.formaPagamentoId ? Number(campos.formaPagamentoId) : null,
        valor,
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
          opcoes={oferecidas(categorias, editando?.categoriaId, (c) => `${c.nome} (${TIPOS[c.tipo]})`)}
          erro={envio.campos.categoriaId}
          dica={categoria ? `Tipo: ${TIPOS[categoria.tipo]}, definido pela categoria.` : undefined}
          aoMudar={(categoriaId) => mudar({ categoriaId })}
        />
        <Selecao
          rotulo="Forma de pagamento"
          value={campos.formaPagamentoId}
          opcoes={oferecidas(formas, editando?.formaPagamentoId, (f) => f.nome)}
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
          dica={previa ?? 'Por exemplo: 1.234,56.'}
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
        {editando && (
          <button type="button" className="secundario" onClick={aoCancelar}>
            Cancelar edição
          </button>
        )}
      </div>
    </form>
  )
}
