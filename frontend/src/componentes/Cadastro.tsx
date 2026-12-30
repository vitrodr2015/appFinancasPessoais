import { useEffect, useRef, useState, type FormEvent, type ReactNode } from 'react'
import { comoErroDeApi, type Campos } from '../api'
import { useSessao } from '../contextoDaSessao'
import { useCarregar, useEnvio } from '../ganchos'
import { inicial } from '../inicial'
import { Carregando, Erro, FalhaAoCarregar, Sucesso } from './Avisos'
import { AvisoDeExemplos, SeloExemplo } from './Exemplos'
import { Gaveta } from './Gaveta'

type Registro = { id: number; nome: string; ativa: boolean; exemplo?: boolean }

type Props<T extends Registro, F> = {
  caminho: string
  titulo: string
  /** Singular, em minúsculas: "categoria". */
  nome: string
  vazio: F
  deRegistro: (registro: T) => F
  paraCorpo: (formulario: F) => unknown
  campos: (formulario: F, mudar: (parte: Partial<F>) => void, erros: Campos) => ReactNode
  detalhes?: (registro: T) => string
}

/** Tela de cadastro: formulário de novo/edição e lista com editar, desativar e excluir (CAD-08). */
export function Cadastro<T extends Registro, F>(props: Props<T, F>) {
  const { caminho, titulo, nome, vazio, deRegistro, paraCorpo, campos, detalhes } = props
  const { api } = useSessao()
  const lista = useCarregar<T[]>(caminho)
  const envio = useEnvio()
  const [formulario, setFormulario] = useState<F>(vazio)
  const [editando, setEditando] = useState<T | null>(null)
  const [excluindo, setExcluindo] = useState<number | null>(null)
  const [sucesso, setSucesso] = useState('')
  const [erroNaLista, setErroNaLista] = useState<{ id: number; mensagem: string } | null>(null)
  const [ocupado, setOcupado] = useState<number | null>(null)
  const [novo, setNovo] = useState(false)
  const aberto = novo || editando !== null
  const form = useRef<HTMLFormElement>(null)

  useEffect(() => {
    if (aberto) {
      form.current?.scrollIntoView?.({ block: 'nearest' })
      form.current?.querySelector('input')?.focus()
    }
  }, [aberto, editando])

  function reiniciar() {
    setFormulario(vazio)
    setEditando(null)
    setNovo(false)
    envio.limpar()
  }

  function limparMensagens() {
    setSucesso('')
    setErroNaLista(null)
  }

  function salvar(evento: FormEvent) {
    evento.preventDefault()
    limparMensagens()
    void envio.enviar(async () => {
      const salvo = editando
        ? await api<T>('PUT', `${caminho}/${editando.id}`, paraCorpo(formulario))
        : await api<T>('POST', caminho, paraCorpo(formulario))
      reiniciar()
      setSucesso(`"${salvo.nome}" foi salva.`)
      lista.recarregar()
    })
  }

  async function agir(registro: T, acao: () => Promise<unknown>, mensagem: string) {
    limparMensagens()
    setOcupado(registro.id)
    try {
      await acao()
      setSucesso(mensagem)
      if (editando?.id === registro.id) reiniciar()
    } catch (falha) {
      setErroNaLista({ id: registro.id, mensagem: comoErroDeApi(falha).message })
    } finally {
      setOcupado(null)
      setExcluindo(null)
      lista.recarregar()
    }
  }

  return (
    <>
      <h1>{titulo}</h1>
      <Sucesso mensagem={sucesso} />

      <div className="gavetas uma">
        <Gaveta
          rotulo={`Nova ${nome}`}
          destaque
          aberta={aberto}
          aoAlternar={(abrir) => {
            reiniciar()
            limparMensagens()
            setNovo(abrir)
          }}
        >
          <form ref={form} className="cartao" onSubmit={salvar} noValidate>
            <h2>{editando ? `Editar "${editando.nome}"` : `Nova ${nome}`}</h2>
            <Erro mensagem={envio.erro} />
            <div className="grade">
              {campos(formulario, (parte) => setFormulario((atual) => ({ ...atual, ...parte })), envio.campos)}
            </div>
            <div className="botoes">
              <button type="submit" disabled={envio.enviando}>
                {envio.enviando ? 'Salvando...' : editando ? 'Salvar alterações' : 'Adicionar'}
              </button>
              {editando && (
                <button type="button" className="secundario" onClick={reiniciar}>
                  Cancelar edição
                </button>
              )}
            </div>
          </form>
        </Gaveta>
      </div>

      {lista.erro ? (
        <FalhaAoCarregar mensagem={lista.erro} aoTentar={lista.recarregar} />
      ) : !lista.dados ? (
        <Carregando />
      ) : lista.dados.length === 0 ? (
        <p className="cartao vazio">Nada cadastrado ainda. Use o botão "Nova {nome}" para adicionar a primeira.</p>
      ) : (
        <>
          <AvisoDeExemplos itens={lista.dados} />
          <ul className="lista colunas cadastro">
            {lista.dados.map((registro) => (
              <li
                key={registro.id}
                // nome comprido ocupa a linha inteira, com as ações embaixo
                className={['cartao', !registro.ativa && 'inativa', registro.nome.length > 22 && 'nome-longo']
                  .filter(Boolean)
                  .join(' ')}
              >
                <div className="titulo-item" {...inicial(registro.nome, registro.id)}>
                  <strong>{registro.nome}</strong>
                  {!registro.ativa && <span className="selo">Inativa</span>}
                  {registro.exemplo && <SeloExemplo />}
                  {detalhes?.(registro) && <small>{detalhes(registro)}</small>}
                </div>
                {erroNaLista?.id === registro.id && <Erro mensagem={erroNaLista.mensagem} />}
                {registro.exemplo ? null : excluindo === registro.id ? (
                  <div className="botoes" role="group" aria-label={`Confirmar exclusão de ${registro.nome}`}>
                    <span>Excluir de vez?</span>
                    <button
                      type="button"
                      className="perigo"
                      disabled={ocupado === registro.id}
                      onClick={() =>
                        void agir(
                          registro,
                          () => api('DELETE', `${caminho}/${registro.id}`),
                          `"${registro.nome}" foi excluída.`,
                        )
                      }
                    >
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
                      aria-label={`Editar ${registro.nome}`}
                      onClick={() => {
                        limparMensagens()
                        envio.limpar()
                        setEditando(registro)
                        setFormulario(deRegistro(registro))
                      }}
                    >
                      Editar
                    </button>
                    <button
                      type="button"
                      className="secundario"
                      aria-label={`${registro.ativa ? 'Desativar' : 'Reativar'} ${registro.nome}`}
                      disabled={ocupado === registro.id}
                      onClick={() =>
                        void agir(
                          registro,
                          () => api('PATCH', `${caminho}/${registro.id}/situacao`, { ativa: !registro.ativa }),
                          `"${registro.nome}" foi ${registro.ativa ? 'desativada' : 'reativada'}.`,
                        )
                      }
                    >
                      {registro.ativa ? 'Desativar' : 'Reativar'}
                    </button>
                    <button
                      type="button"
                      className="secundario"
                      aria-label={`Excluir ${registro.nome}`}
                      onClick={() => {
                        limparMensagens()
                        setExcluindo(registro.id)
                      }}
                    >
                      Excluir
                    </button>
                  </div>
                )}
              </li>
            ))}
          </ul>
        </>
      )}
    </>
  )
}
