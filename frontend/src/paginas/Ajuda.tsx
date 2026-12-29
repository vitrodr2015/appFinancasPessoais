import { Link } from 'react-router'

/** AJU-01: manual de uso. */
export function Ajuda() {
  return (
    <>
      <h1>Ajuda</h1>
      <p>Como usar o app. Comece pelos cadastros, registre o dia a dia e acompanhe o mês.</p>

      <article className="cartao manual">
        <h2>Primeiros passos</h2>
        <ol>
          <li>
            Em <Link to="/categorias">Categorias</Link>, crie os assuntos do seu dinheiro. O tipo (Despesa, Receita,
            Guardar ou Retirar) é escolhido aqui e vale para tudo o que usar a categoria.
          </li>
          <li>
            Em <Link to="/formas-de-pagamento">Formas de pagamento</Link>, cadastre como paga e recebe. Para cartão de
            crédito, marque a opção e informe os dias de fechamento e de vencimento. São no máximo 5 cartões.
          </li>
          <li>
            Cadastre o que se repete em <Link to="/fixos">Fixos</Link>, o que é parcelado em{' '}
            <Link to="/parcelamentos">Parcelamentos</Link> e o resto em <Link to="/lancamentos">Lançamentos</Link>.
          </li>
        </ol>
        <p>
          Categoria ou forma de pagamento já usada não pode ser excluída, nem a categoria usada muda de tipo. Desative o
          que não quiser mais.
        </p>

        <h2>Lançamentos e cartões</h2>
        <p>
          Cada lançamento tem data, descrição, categoria, forma de pagamento, valor e uma observação opcional. Fora do
          cartão, ele entra no mês da data. No cartão, entra no mês em que a fatura vence: compra no dia do fechamento
          ou depois vai para a fatura seguinte; se o vencimento é em dia menor ou igual ao do fechamento, a fatura vence
          no mês seguinte ao do fechamento. Dia que não existe no mês vale como o último.
        </p>

        <h2>Fixos e parcelamentos</h2>
        <p>
          O fixo aparece sozinho em cada mês, do início até o fim (se houver). O parcelamento pede o valor de cada
          parcela, a quantidade (até 60) e a data: a da compra, no cartão, ou a do primeiro vencimento. Atualize "Já
          pagas" conforme pagar. Parcela vencida e não paga fica como atrasada no mês em que venceu.
        </p>
        <p>
          Se o valor de um mês foi diferente, faça um lançamento com o mesmo nome do fixo, ou com o da parcela (por
          exemplo, "Celular 7/12"), que conte no mesmo mês. Ele fica no lugar, sem somar duas vezes. Maiúsculas,
          acentos e espaços a mais não fazem diferença. Isso não marca a parcela como paga.
        </p>

        <h2>Visão geral</h2>
        <p>
          Escolha o mês para ver receitas, despesas, saldo após a reserva (receitas − despesas − o que foi guardado,
          descontado o que foi retirado) e a reserva do mês, com a diferença para o mês anterior. Abaixo ficam os
          gráficos, as metas, as faturas, os fixos e parcelas do mês, a dívida parcelada (sempre a partir de hoje) e os
          lançamentos recentes. Guardar e retirar mudam só a reserva: não são despesa nem receita.
        </p>

        <h2>Metas</h2>
        <p>
          No plano da reserva, informe a renda, quanto guardar por mês (valor fixo ou percentual), o que já tinha
          guardado e quantos meses de despesa quer ter. Nos meses com receitas fixas, a renda é a soma delas; nos
          outros, vale a informada.
        </p>
        <p>
          No modo "reserva primeiro", o percentual é sobre a renda; em "contas primeiro", sobre o que sobra depois das
          despesas fixas e parcelas do mês. O que não for guardado é dividido entre as categorias de despesa conforme o
          peso de cada uma. Você pode mudar a meta de um mês e voltar à sugerida.
        </p>

        <h2>Conferência</h2>
        <p>
          Mostra se renda, valor a guardar e metas fecham e, por categoria, a meta, a média dos 3 meses anteriores, o
          realizado e o estado: "Estourou" acima de 100% da meta, "Atenção" acima do limite das Configurações e "Dentro"
          nos demais casos. Com meta zero, é "Estourou" se houver gasto e "Sem meta" se não houver. A meta da reserva é
          a média de despesa dos meses anteriores (até 3) vezes os meses desejados.
        </p>

        <h2>Relatórios</h2>
        <p>
          Escolha o ano para ver cada mês e o total, as despesas por categoria e a comparação entre gastos fixos e
          variáveis. Percentual poupado é o guardado menos o retirado, dividido pelas receitas; sem receita, aparece
          "—". O saldo da reserva soma o já guardado e tudo o que foi guardado e retirado até cada mês.
        </p>

        <h2>Dados de exemplo</h2>
        <p>
          No primeiro uso, a Visão geral oferece adicionar registros de demonstração. Eles aparecem com a marca
          "Exemplo", não entram em nenhuma conta, não podem ser editados nem usados nos seus registros e saem todos de
          uma vez em "Remover exemplos".
        </p>

        <h2>Configurações e conta</h2>
        <p>
          Em <Link to="/configuracoes">Configurações</Link>, mude o limite de atenção e o ano inicial da lista de
          meses (36 meses). Esqueceu a senha? Na tela de entrada, peça o link por e-mail. Em{' '}
          <Link to="/conta">Minha conta</Link> você pode excluir a conta e todos os dados.
        </p>
      </article>

      <p className="ligacoes">
        <Link to="/termos">Termos de uso</Link>
        <Link to="/privacidade">Política de privacidade</Link>
      </p>
    </>
  )
}
