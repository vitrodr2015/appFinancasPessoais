import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { comoErroDeApi, inteiroOuTexto } from '../api'
import { dicaDoValor, opcoesDeCadastro, usavel } from '../cadastros'
import { AcoesDoItem } from '../componentes/AcoesDoItem'
import { Carregando, Erro, FalhaAoCarregar, Sucesso } from '../componentes/Avisos'
import { Campo, Selecao } from '../componentes/Campo'
import { ComMes } from '../componentes/ComMes'
import { AvisoDeExemplos, SeloExemplo } from '../componentes/Exemplos'
import { Gaveta } from '../componentes/Gaveta'
import { useSessao } from '../contextoDaSessao'
import { formatarData, formatarMes, formatarReais, valorParaCampo, valorParaEnvio } from '../formatos'
import { useCarregar, useEnvio } from '../ganchos'
import { classeDoTipo, TIPOS, type Categoria, type Forma, type Tipo } from '../lancamento'
import { inicial } from '../inicial'

type Situacao = 'CONTA' | 'TROCADO' | 'FATURA_SEGUINTE' | 'FORA_DO_PERIODO'

type Fixo = {
  id: number
  nome: string
  categoriaId: number
  categoria: string
  formaPagamentoId: number
  formaPagamento: string
  tipo: Tipo
  valor: string
  dia: number
  inicio: string
  fim: string | null
  exemplo?: boolean
  noMes: { situacao: Situacao; data: string | null; faturaVenceEm: string | null; contaEm: string | null }
}

export function Fixos() {
  return (
    <>
      <h1>Fixos</h1>
      <p className="dica linha-fina">Receitas e contas que se repetem todo mês.</p>
      <ComMes>{(mes) => <DoMes mes={mes} />}</ComMes>
    </>
  )
}

function DoMes({ mes }: { mes: string }) {
  const { api } = useSessao()
  const categorias = useCarregar<Categoria[]>('/categorias')
  const formas = useCarregar<Forma[]>('/formas-pagamento')
  const lista = useCarregar<{ fixos: Fixo[] }>(`/fixos?mes=${mes}`)
  const [editando, setEditando] = useState<Fixo | null>(null)
  const [excluindo, setExcluindo] = useState<number | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const [sucesso, setSucesso] = useState('')
  const [erroNaLista, setErroNaLista] = useState('')
  const [novo, setNovo] = useState(false)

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

  const aceitas = categorias.dados.filter((c) => c.tipo === 'RECEITA' || c.tipo === 'DESPESA')
  const falta = !aceitas.some(usavel) || !formas.dados.some(usavel)

  function limparMensagens() {
    setSucesso('')
    setErroNaLista('')
  }

  async function excluir(fixo: Fixo) {
    limparMensagens()
    setOcupado(true)
    try {
      await api('DELETE', `/fixos/${fixo.id}`)
      setSucesso(`"${fixo.nome}" foi excluído.`)
      if (editando?.id === fixo.id) setEditando(null)
    } catch (erro) {
      setErroNaLista(comoErroDeApi(erro).message)
    } finally {
      setOcupado(false)
      setExcluindo(null)
      lista.recarregar()
    }
  }

  return (
    <>
      <Sucesso mensagem={sucesso} />

      {falta && !editando ? (
        <p className="cartao vazio">
          Para cadastrar um fixo, é preciso ter ao menos uma <Link to="/categorias">categoria</Link> de Receita ou
          Despesa e uma <Link to="/formas-de-pagamento">forma de pagamento</Link> ativas.
        </p>
      ) : (
        <div className="gavetas uma">
          <Gaveta
            rotulo="Novo fixo"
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
              categorias={aceitas}
              formas={formas.dados}
              mes={mes}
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
        <h2 id="titulo-lista">Fixos cadastrados</h2>
        <Erro mensagem={erroNaLista} />
        <AvisoDeExemplos itens={lista.dados.fixos} />
        {lista.dados.fixos.length === 0 ? (
          <p className="cartao vazio">Nenhum fixo cadastrado. O que você salvar aparece aqui.</p>
        ) : (
          <ul className="lista lado">
            {lista.dados.fixos.map((f) => (
              <li key={f.id} className="cartao">
                <div className="titulo-item" {...inicial(f.nome, f.tipo === 'RECEITA' ? 'receita' : f.id)}>
                  <strong>{f.nome}</strong>
                  {f.exemplo && <SeloExemplo />}
                  <small>
                    Todo dia {f.dia} · {f.categoria} ({TIPOS[f.tipo]}) · {f.formaPagamento} · de{' '}
                    {formatarMes(f.inicio)} {f.fim ? `até ${formatarMes(f.fim)}` : 'sem data para acabar'}
                  </small>
                  <small className="situacao">{f.exemplo ? 'Não entra em nenhuma conta.' : situacao(f, mes)}</small>
                </div>
                <span className={`valor ${classeDoTipo(f.tipo)}`}>{formatarReais(f.valor)}</span>
                {!f.exemplo && (
                  <AcoesDoItem
                    nome={f.nome}
                    confirmando={excluindo === f.id}
                    ocupado={ocupado}
                    aoEditar={() => {
                      limparMensagens()
                      setEditando(f)
                    }}
                    aoPedirExclusao={() => {
                      limparMensagens()
                      setExcluindo(f.id)
                    }}
                    aoExcluir={() => void excluir(f)}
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

/** FIX-03. */
function situacao({ noMes }: Fixo, mes: string) {
  const { situacao, data, faturaVenceEm, contaEm } = noMes
  switch (situacao) {
    case 'FORA_DO_PERIODO':
      return `Em ${formatarMes(mes)}: fora do período.`
    case 'TROCADO':
      return `Em ${formatarMes(mes)}: trocado por lançamento (conta em ${formatarMes(contaEm!)}).`
    case 'FATURA_SEGUINTE':
      return (
        `Em ${formatarMes(mes)}: vai para a fatura seguinte, que vence em ${formatarData(faturaVenceEm!)} ` +
        `e conta em ${formatarMes(contaEm!)}.`
      )
    case 'CONTA':
      return `Em ${formatarMes(mes)}: conta (dia ${formatarData(data!)}).`
  }
}

type PropsDoFormulario = {
  editando: Fixo | null
  categorias: Categoria[]
  formas: Forma[]
  mes: string
  aoComecar: () => void
  aoCancelar: () => void
  aoSalvar: (nome: string) => void
}

function Formulario({ editando, categorias, formas, mes, aoComecar, aoCancelar, aoSalvar }: PropsDoFormulario) {
  const { api } = useSessao()
  const envio = useEnvio()
  const form = useRef<HTMLFormElement>(null)
  const vazio = { nome: '', categoriaId: '', formaPagamentoId: '', valor: '', dia: '', inicio: mes, fim: '' }
  const [campos, setCampos] = useState(() =>
    editando
      ? {
          nome: editando.nome,
          categoriaId: String(editando.categoriaId),
          formaPagamentoId: String(editando.formaPagamentoId),
          valor: valorParaCampo(editando.valor),
          dia: String(editando.dia),
          inicio: editando.inicio,
          fim: editando.fim ?? '',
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
        valor: valorParaEnvio(campos.valor),
        dia: inteiroOuTexto(campos.dia),
        inicio: campos.inicio,
        fim: campos.fim,
      }
      const salvo = editando
        ? await api<Fixo>('PUT', `/fixos/${editando.id}`, corpo)
        : await api<Fixo>('POST', '/fixos', corpo)
      setCampos(vazio)
      aoSalvar(salvo.nome)
    })
  }

  return (
    <form ref={form} className="cartao" onSubmit={salvar} noValidate>
      <h2>{editando ? `Editar "${editando.nome}"` : 'Novo fixo'}</h2>
      <Erro mensagem={envio.erro} />
      <div className="grade">
        <Campo
          rotulo="Nome"
          maxLength={100}
          value={campos.nome}
          erro={envio.campos.nome}
          dica="Um lançamento com este nome fica no lugar do fixo naquele mês."
          aoMudar={(nome) => mudar({ nome })}
        />
        <Selecao
          rotulo="Categoria"
          value={campos.categoriaId}
          opcoes={opcoesDeCadastro(categorias, editando?.categoriaId, (c) => `${c.nome} (${TIPOS[c.tipo]})`)}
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
          rotulo="Valor (R$)"
          inputMode="decimal"
          value={campos.valor}
          erro={envio.campos.valor}
          dica={dicaDoValor(campos.valor)}
          aoMudar={(valor) => mudar({ valor })}
        />
        <Campo
          rotulo="Dia do mês"
          inputMode="numeric"
          value={campos.dia}
          erro={envio.campos.dia}
          dica="De 1 a 31. Se o mês não tiver o dia, vale o último."
          aoMudar={(dia) => mudar({ dia })}
        />
        <Campo
          rotulo="Mês de início"
          type="month"
          value={campos.inicio}
          erro={envio.campos.inicio}
          dica="Ano e mês, como 2027-03."
          aoMudar={(inicio) => mudar({ inicio })}
        />
        <Campo
          rotulo="Mês de fim (opcional)"
          type="month"
          value={campos.fim}
          erro={envio.campos.fim}
          dica="Deixe em branco se não acaba."
          aoMudar={(fim) => mudar({ fim })}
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
