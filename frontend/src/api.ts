export type Campos = Record<string, string>

export class ErroDeApi extends Error {
  readonly status: number
  readonly campos: Campos

  constructor(status: number, mensagem: string, campos: Campos = {}) {
    super(mensagem)
    this.status = status
    this.campos = campos
  }
}

const SEM_SERVIDOR = 'Não foi possível falar com o servidor. Confira sua conexão e tente de novo.'

export async function chamarApi<T>(
  metodo: string,
  caminho: string,
  corpo?: unknown,
  token?: string,
  sinal?: AbortSignal,
): Promise<T> {
  const cabecalhos: Record<string, string> = {}
  if (corpo !== undefined) cabecalhos['Content-Type'] = 'application/json'
  if (token) cabecalhos.Authorization = `Bearer ${token}`

  let resposta: Response
  try {
    resposta = await fetch(`/api/v1${caminho}`, {
      method: metodo,
      headers: cabecalhos,
      body: corpo === undefined ? undefined : JSON.stringify(corpo),
      signal: sinal,
    })
  } catch {
    throw new ErroDeApi(0, SEM_SERVIDOR)
  }

  const texto = await resposta.text()
  let dados: unknown
  try {
    dados = texto ? JSON.parse(texto) : undefined
  } catch {
    throw new ErroDeApi(resposta.status, SEM_SERVIDOR)
  }
  if (!resposta.ok) {
    const erro = dados as { mensagem?: string; campos?: Campos } | undefined
    throw new ErroDeApi(resposta.status, erro?.mensagem ?? SEM_SERVIDOR, erro?.campos)
  }
  return dados as T
}

export function comoErroDeApi(erro: unknown): ErroDeApi {
  return erro instanceof ErroDeApi ? erro : new ErroDeApi(0, SEM_SERVIDOR)
}

/**
 * Converte o texto de um campo de número inteiro sem julgar o valor: o que não for inteiro
 * segue como texto, para o servidor responder com a mensagem do campo.
 */
export function inteiroOuTexto(texto: string): number | string | null {
  const limpo = texto.trim()
  if (limpo === '') return null
  return /^-?\d{1,9}$/.test(limpo) ? Number(limpo) : limpo
}
