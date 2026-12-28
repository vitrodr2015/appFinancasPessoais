import { inteiroOuTexto } from '../api'
import { Cadastro } from '../componentes/Cadastro'
import { Campo, Selecao } from '../componentes/Campo'

const TIPOS = { DESPESA: 'Despesa', RECEITA: 'Receita', GUARDAR: 'Guardar', RETIRAR: 'Retirar' }
const NATUREZAS = { FIXA: 'Fixa', VARIAVEL: 'Variável' }

type Categoria = {
  id: number
  nome: string
  ativa: boolean
  tipo: keyof typeof TIPOS
  natureza: keyof typeof NATUREZAS
  peso: number
}

type Formulario = { nome: string; tipo: string; natureza: string; peso: string }

export function Categorias() {
  return (
    <Cadastro<Categoria, Formulario>
      caminho="/categorias"
      titulo="Categorias"
      nome="categoria"
      vazio={{ nome: '', tipo: 'DESPESA', natureza: 'VARIAVEL', peso: '1' }}
      deRegistro={(c) => ({ nome: c.nome, tipo: c.tipo, natureza: c.natureza, peso: String(c.peso) })}
      paraCorpo={(f) => ({
        nome: f.nome,
        tipo: f.tipo,
        natureza: f.natureza,
        peso: f.tipo === 'DESPESA' ? (inteiroOuTexto(f.peso) ?? 1) : null,
      })}
      detalhes={(c) =>
        `${TIPOS[c.tipo]} · ${NATUREZAS[c.natureza]}${c.tipo === 'DESPESA' ? ` · Peso ${c.peso}` : ''}`
      }
      campos={(f, mudar, erros) => (
        <>
          <Campo rotulo="Nome" value={f.nome} erro={erros.nome} aoMudar={(nome) => mudar({ nome })} />
          <Selecao rotulo="Tipo" value={f.tipo} opcoes={TIPOS} erro={erros.tipo} aoMudar={(tipo) => mudar({ tipo })} />
          <Selecao
            rotulo="Natureza"
            value={f.natureza}
            opcoes={NATUREZAS}
            erro={erros.natureza}
            aoMudar={(natureza) => mudar({ natureza })}
          />
          {f.tipo === 'DESPESA' && (
            <Campo
              rotulo="Peso"
              inputMode="numeric"
              value={f.peso}
              erro={erros.peso}
              dica="De 0 a 1000; em branco vale 1. Quanto maior, maior a fatia na meta sugerida."
              aoMudar={(peso) => mudar({ peso })}
            />
          )}
        </>
      )}
    />
  )
}
