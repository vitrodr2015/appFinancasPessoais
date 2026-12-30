import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { comoErroDeApi, inteiroOuTexto } from '../api'
import { dicaDoValor, opcoesDeCadastro, usavel } from '../cadastros'
import { AcoesDoItem } from '../componentes/AcoesDoItem'
import { Carregando, Erro, FalhaAoCarregar, Sucesso } from '../componentes/Avisos'
import { Campo, Selecao } from '../componentes/Campo'
import { AvisoDeExemplos, SeloExemplo } from '../componentes/Exemplos'
import { Gaveta } from '../componentes/Gaveta'
import { useSessao } from '../contextoDaSessao'
import { formatarData, formatarReais, valorParaCampo, valorParaEnvio } from '../formatos'
import { inicial } from '../inicial'
import { useCarregar, useEnvio } from '../ganchos'
import type { Categoria, Forma } from '../lancamento'

type Parcela = { numero: number; descricao: string; vencimento: string; paga: boolean; atrasada: boolean }

type Parcelamento = {
  id: number
  nome: string
  categoriaId: number
  categoria: string
  formaPagamentoId: number
  formaPagamento: string
  valorParcela: string
  quantidade: number
  data: string
  jaPagas: number
  vencidas: number
  atrasadas: number
  restantes: number
  saldo: string
  quitacao: string
  proxima: Parcela | null
  parcelas: Parcela[]
  exemplo?: boolean
}

export function Parcelamentos() {
  const { api } = useSessao()
  const categorias = useCarregar<Categoria[]>('/categorias')
  const formas = useCarregar<Forma[]>('/formas-pagamento')
  const lista = useCarregar<Parcelamento[]>('/parcelamentos')
  const [editando, setEditando] = useState<Parcelamento | null>(null)
  const [excluindo, setExcluindo] = useState<number | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const [sucesso, setSucesso] = useState('')
  const [erroNaLista, setErroNaLista] = useState('')
  const [novo, setNovo] = useState(false)

  function limparMensagens() {
    setSucesso('')
    setErroNaLista('')
  }

  async function excluir(contrato: Parcelamento) {
    limparMensagens()
    setOcupado(true)
    try {
      await api('DELETE', `/parcelamentos/${contrato.id}`)
      setSucesso(`"${contrato.nome}" foi excluído.`)
      if (editando?.id === contrato.id) setEditando(null)
    } catch (erro) {
      setErroNaLista(comoErroDeApi(erro).message)
    } finally {
      setOcupado(false)
      setExcluindo(null)
      lista.recarregar()
    }
  }

  function conteudo() {
    const falha = categorias.erro || formas.erro || lista.erro
    if (falha) {
      return (
        <FalhaAoCarregar
          mensagem={falha}
          aoTentar={() => {
            categorias.recarregar()
            formas.recarregar()
            lista.recarregar()
          }}
        />
      )
    }
    if (!categorias.dados || !formas.dados || !lista.dados) return <Carregando />

    const despesas = categorias.dados.filter((c) => c.tipo === 'DESPESA')
    const falta = !despesas.some(usavel) || !formas.dados.some(usavel)

    return (
      <>
        <Sucesso mensagem={sucesso} />

        {falta && !editando ? (
          <p className="cartao vazio">
            Para cadastrar um parcelamento, é preciso ter ao menos uma <Link to="/categorias">categoria</Link> de
            Despesa e uma <Link to="/formas-de-pagamento">forma de pagamento</Link> ativas.
          </p>
        ) : (
          <div className="gavetas uma">
            <Gaveta
              rotulo="Novo parcelamento"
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
                categorias={despesas}
                formas={formas.dados}
                aoComecar={limparMensagens}
                aoCancelar={() => {
                  setEditando(null)
                  setNovo(false)
                }}
                aoSalvar={(nome) => {
                  setEditando(null)
                  setNovo(false)
                  setSucesso(`"${nome}" foi salvo.`)
                  lista.recarregar()
                }}
              />
            </Gaveta>
          </div>
        )}

        <section aria-labelledby="titulo-lista">
          <h2 id="titulo-lista">Parcelamentos cadastrados</h2>
          <Erro mensagem={erroNaLista} />
          <AvisoDeExemplos itens={lista.dados} />
          {lista.dados.length === 0 ? (
            <p className="cartao vazio">Nenhum parcelamento cadastrado. O que você salvar aparece aqui.</p>
          ) : (
            <ul className="lista">
              {lista.dados.map((p) => (
                <li key={p.id} className="cartao">
                  <Contrato contrato={p} />
                  {!p.exemplo && (
                    <AcoesDoItem
                      nome={p.nome}
                      confirmando={excluindo === p.id}
                      ocupado={ocupado}
                      aoEditar={() => {
                        limparMensagens()
                        setEditando(p)
                      }}
                      aoPedirExclusao={() => {
                        limparMensagens()
                        setExcluindo(p.id)
                      }}
                      aoExcluir={() => void excluir(p)}
                      aoCancelar={() => setExcluindo(null)}
                    />
                  )}
                </li>
              ))}
            </ul>
          )}
        </section>
      </>
    )
  }

  return (
    <>
      <h1>Parcelamentos</h1>
      <p className="dica linha-fina">Compras parceladas e financiamentos.</p>
      {conteudo()}
    </>
  )
}

function Contrato({ contrato: p }: { contrato: Parcelamento }) {
  return (
    <>
      <div className="titulo-item" {...inicial(p.nome, p.id)}>
        <strong>{p.nome}</strong>
        {p.exemplo && <SeloExemplo />}
        {p.exemplo && <small>Não entra em nenhuma conta.</small>}
        {p.atrasadas > 0 && (
          <span className="selo atraso">{p.atrasadas === 1 ? '1 atrasada' : `${p.atrasadas} atrasadas`}</span>
        )}
        <small>
          Pagas {p.jaPagas} de {p.quantidade} · vencidas {p.vencidas} · restantes {p.restantes}
        </small>
        <small>
          {p.proxima
            ? `Próxima: ${p.proxima.descricao}, vence em ${formatarData(p.proxima.vencimento)}`
            : 'Tudo pago'}
        </small>
      </div>
      <span className="valor">
        <small className="dica">Saldo a pagar </small>
        {formatarReais(p.saldo)}
      </span>
      <details className="parcelas">
        <summary>Ver as parcelas de {p.nome}</summary>
        <p>
          {p.quantidade} × {formatarReais(p.valorParcela)} · {p.categoria} · {p.formaPagamento} · quitação em{' '}
          {formatarData(p.quitacao)}
        </p>
        <ul>
          {p.parcelas.map((parcela) => (
            <li key={parcela.numero} className={parcela.atrasada ? 'negativo' : undefined}>
              {parcela.descricao} · {formatarData(parcela.vencimento)} ·{' '}
              {parcela.paga ? 'paga' : parcela.atrasada ? 'atrasada' : 'a pagar'}
            </li>
          ))}
        </ul>
      </details>
    </>
  )
}

type PropsDoFormulario = {
  editando: Parcelamento | null
  categorias: Categoria[]
  formas: Forma[]
  aoComecar: () => void
  aoCancelar: () => void
  aoSalvar: (nome: string) => void
}

function Formulario({ editando, categorias, formas, aoComecar, aoCancelar, aoSalvar }: PropsDoFormulario) {
  const { api } = useSessao()
  const envio = useEnvio()
  const form = useRef<HTMLFormElement>(null)
  const vazio = {
    nome: '',
    categoriaId: '',
    formaPagamentoId: '',
    valorParcela: '',
    quantidade: '',
    data: '',
    jaPagas: '0',
  }
  const [campos, setCampos] = useState(() =>
    editando
      ? {
          nome: editando.nome,
          categoriaId: String(editando.categoriaId),
          formaPagamentoId: String(editando.formaPagamentoId),
          valorParcela: valorParaCampo(editando.valorParcela),
          quantidade: String(editando.quantidade),
          data: editando.data,
          jaPagas: String(editando.jaPagas),
        }
      : vazio,
  )
  const mudar = (parte: Partial<typeof campos>) => setCampos((atual) => ({ ...atual, ...parte }))

  useEffect(() => {
    form.current?.scrollIntoView?.({ block: 'nearest' })
    form.current?.querySelector('input')?.focus()
  }, [])

  const forma = formas.find((f) => String(f.id) === campos.formaPagamentoId)

  function salvar(evento: FormEvent) {
    evento.preventDefault()
    aoComecar()
    void envio.enviar(async () => {
      const corpo = {
        nome: campos.nome,
        categoriaId: campos.categoriaId ? Number(campos.categoriaId) : null,
        formaPagamentoId: campos.formaPagamentoId ? Number(campos.formaPagamentoId) : null,
        valorParcela: valorParaEnvio(campos.valorParcela),
        quantidade: inteiroOuTexto(campos.quantidade),
        data: campos.data,
        jaPagas: inteiroOuTexto(campos.jaPagas),
      }
      const salvo = editando
        ? await api<Parcelamento>('PUT', `/parcelamentos/${editando.id}`, corpo)
        : await api<Parcelamento>('POST', '/parcelamentos', corpo)
      setCampos(vazio)
      aoSalvar(salvo.nome)
    })
  }

  return (
    <form ref={form} className="cartao" onSubmit={salvar} noValidate>
      <h2>{editando ? `Editar "${editando.nome}"` : 'Novo parcelamento'}</h2>
      <Erro mensagem={envio.erro} />
      <div className="grade">
        <Campo
          rotulo="Nome"
          maxLength={90}
          value={campos.nome}
          erro={envio.campos.nome}
          dica='Cada parcela se chama assim, mais o número: "Celular 7/12".'
          aoMudar={(nome) => mudar({ nome })}
        />
        <Selecao
          rotulo="Categoria"
          value={campos.categoriaId}
          opcoes={opcoesDeCadastro(categorias, editando?.categoriaId, (c) => c.nome)}
          erro={envio.campos.categoriaId}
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
          rotulo="Valor da parcela (R$)"
          inputMode="decimal"
          value={campos.valorParcela}
          erro={envio.campos.valorParcela}
          dica={dicaDoValor(campos.valorParcela)}
          aoMudar={(valorParcela) => mudar({ valorParcela })}
        />
        <Campo
          rotulo="Número de parcelas"
          inputMode="numeric"
          value={campos.quantidade}
          erro={envio.campos.quantidade}
          dica="De 1 a 60."
          aoMudar={(quantidade) => mudar({ quantidade })}
        />
        <Campo
          rotulo={!forma ? 'Data' : forma.cartao ? 'Data da compra' : 'Data do primeiro vencimento'}
          type="date"
          min="2000-01-01"
          max="2102-12-31"
          value={campos.data}
          erro={envio.campos.data}
          dica="No cartão, a data da compra. Nas outras formas, a do primeiro vencimento."
          aoMudar={(data) => mudar({ data })}
        />
        <Campo
          rotulo="Parcelas já pagas"
          inputMode="numeric"
          value={campos.jaPagas}
          erro={envio.campos.jaPagas}
          dica="Quantidade, contando a partir da primeira. Atualize quando pagar."
          aoMudar={(jaPagas) => mudar({ jaPagas })}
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
