// Ajudas dos formulários que escolhem categoria, forma e valor.
import { formatarReais, valorParaEnvio } from './formatos'

/** As desativadas só aparecem no registro que já as usa. */
export function opcoesDeCadastro<T extends { id: number; nome: string; ativa: boolean }>(
  lista: T[],
  atual: number | undefined,
  texto: (item: T) => string,
): [string, string][] {
  return [
    ['', 'Escolha...'],
    ...lista
      .filter((item) => item.ativa || item.id === atual)
      .map((item): [string, string] => [String(item.id), texto(item) + (item.ativa ? '' : ' (desativada)')]),
  ]
}

/** Mostra o que será gravado antes de salvar, porque "1.234" e "12.34" se leem de jeitos diferentes. */
export function dicaDoValor(digitado: string) {
  const valor = valorParaEnvio(digitado)
  return valor && /^\d{1,13}(\.\d{1,2})?$/.test(valor)
    ? `Será gravado ${formatarReais(valor)}.`
    : 'Por exemplo: 1.234,56.'
}
