import { Cadastro } from '../componentes/Cadastro'
import { Campo } from '../componentes/Campo'

type Forma = { id: number; nome: string; ativa: boolean }

export function FormasDePagamento() {
  return (
    <Cadastro<Forma, { nome: string }>
      caminho="/formas-pagamento"
      titulo="Formas de pagamento"
      nome="forma de pagamento"
      vazio={{ nome: '' }}
      deRegistro={(f) => ({ nome: f.nome })}
      paraCorpo={(f) => f}
      campos={(f, mudar, erros) => (
        <Campo
          rotulo="Nome"
          value={f.nome}
          erro={erros.nome}
          dica="Por exemplo: como você paga no dia a dia."
          aoMudar={(nome) => mudar({ nome })}
        />
      )}
    />
  )
}
