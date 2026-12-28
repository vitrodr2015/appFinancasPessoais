import { inteiroOuTexto } from '../api'
import { Cadastro } from '../componentes/Cadastro'
import { Campo, Marcacao } from '../componentes/Campo'

type Forma = {
  id: number
  nome: string
  ativa: boolean
  cartao: boolean
  diaFechamento: number | null
  diaVencimento: number | null
}

type Formulario = { nome: string; cartao: boolean; diaFechamento: string; diaVencimento: string }

export function FormasDePagamento() {
  return (
    <Cadastro<Forma, Formulario>
      caminho="/formas-pagamento"
      titulo="Formas de pagamento"
      nome="forma de pagamento"
      vazio={{ nome: '', cartao: false, diaFechamento: '', diaVencimento: '' }}
      deRegistro={(f) => ({
        nome: f.nome,
        cartao: f.cartao,
        diaFechamento: String(f.diaFechamento ?? ''),
        diaVencimento: String(f.diaVencimento ?? ''),
      })}
      paraCorpo={(f) => ({
        nome: f.nome,
        cartao: f.cartao,
        diaFechamento: f.cartao ? inteiroOuTexto(f.diaFechamento) : null,
        diaVencimento: f.cartao ? inteiroOuTexto(f.diaVencimento) : null,
      })}
      detalhes={(f) => (f.cartao ? `Cartão · fecha dia ${f.diaFechamento} · vence dia ${f.diaVencimento}` : '')}
      campos={(f, mudar, erros) => (
        <>
          <Campo
            rotulo="Nome"
            value={f.nome}
            erro={erros.nome}
            dica="Por exemplo: como você paga no dia a dia."
            aoMudar={(nome) => mudar({ nome })}
          />
          <Marcacao
            rotulo="É um cartão de crédito"
            checked={f.cartao}
            erro={erros.cartao}
            dica="Até 5 cartões, contando os desativados."
            aoMudar={(cartao) => mudar({ cartao })}
          />
          {f.cartao && (
            <>
              <Campo
                rotulo="Dia do fechamento"
                inputMode="numeric"
                value={f.diaFechamento}
                erro={erros.diaFechamento}
                dica="De 1 a 31. Compras deste dia em diante vão para a fatura seguinte."
                aoMudar={(diaFechamento) => mudar({ diaFechamento })}
              />
              <Campo
                rotulo="Dia do vencimento"
                inputMode="numeric"
                value={f.diaVencimento}
                erro={erros.diaVencimento}
                dica="De 1 a 31. Se o mês não tiver o dia, vale o último."
                aoMudar={(diaVencimento) => mudar({ diaVencimento })}
              />
            </>
          )}
        </>
      )}
    />
  )
}
