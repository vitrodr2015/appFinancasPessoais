import { Link } from 'react-router'

/** AJU-01: manual de uso. */
export function Ajuda() {
  return (
    <>
      <h1>Ajuda</h1>
      <p className="dica">Toque em um assunto para abrir.</p>

      <article className="cartao manual">
        <details>
          <summary>
            <h2>Primeiros passos</h2>
          </summary>
          <ol>
            <li>
              A conta nova já vem com as categorias mais comuns e com "Dinheiro" e "Pix", então dá para lançar na hora.
              Em <Link to="/categorias">Categorias</Link>, edite, desative, exclua ou crie outras. O tipo (Despesa,
              Receita, Guardar ou Retirar) é escolhido ali e vale para tudo o que usar a categoria.
            </li>
            <li>
              Em <Link to="/formas-de-pagamento">Formas de pagamento</Link>, acrescente como mais paga e recebe. Para
              cartão de crédito, marque a opção e informe os dias de fechamento e de vencimento. São no máximo 5 cartões.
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
        </details>
        <details>
          <summary>
            <h2>Lançamentos e cartões</h2>
          </summary>
          <p>
            Cada lançamento tem data, descrição, categoria, forma de pagamento, valor e uma observação opcional. Fora do
            cartão, ele entra no mês da data. No cartão, entra no mês em que a fatura vence: compra no dia do fechamento
            ou depois vai para a fatura seguinte; se o vencimento é em dia menor ou igual ao do fechamento, a fatura vence
            no mês seguinte ao do fechamento. Dia que não existe no mês vale como o último.
          </p>
        </details>
        <details>
          <summary>
            <h2>Fixos e parcelamentos</h2>
          </summary>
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
        </details>
        <details>
          <summary>
            <h2>Início</h2>
          </summary>
          <p>
            É a tela de entrada. Troque de mês pelas setas ou escolha qualquer um na lista entre elas. Aparecem o saldo
            após a reserva (receitas − despesas − o que foi guardado, descontado o que foi retirado), as receitas, as
            despesas, a reserva do mês e a diferença para o mês anterior. Em "Pede atenção" ficam as faturas do mês, as
            categorias estouradas ou em atenção e as parcelas atrasadas até hoje. Guardar e retirar mudam só a reserva:
            não são despesa nem receita.
          </p>
          <p>
            Os cartões "Faturas", "Metas", "Gastos por categoria" e "Últimos lançamentos" abrem o detalhe em "Ver mais".
            Antes disso mostram uma amostra; no celular, "Metas" e "Últimos lançamentos" começam só com o título.{' '}
            Os botões "12 meses", "Fixos e variáveis", "Fixos e parcelas" e "Dívida parcelada" (esta
            sempre a partir de hoje) abrem o restante. Nas outras telas acontece o mesmo: formulários, gráficos e detalhes
            abrem pelo botão com o nome deles.
          </p>
        </details>
        <details>
          <summary>
            <h2>Menu e novo lançamento</h2>
          </summary>
          <p>
            No computador, o menu fica na lateral, e "Novo lançamento" no alto da tela Início; "Sair" está no rodapé do
            menu. No celular, a barra de baixo tem "Início", "Lançamentos", "Relatórios", "Metas" e "Mais", e o botão "+"
            abre um novo lançamento. Em "Mais" ficam as outras telas e o "Sair".
          </p>
        </details>
        <details>
          <summary>
            <h2>Metas</h2>
          </summary>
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
        </details>
        <details>
          <summary>
            <h2>Conferência</h2>
          </summary>
          <p>
            Mostra se renda, valor a guardar e metas fecham e, por categoria, a meta, a média dos 3 meses anteriores, o
            realizado e o estado: "Estourou" acima de 100% da meta, "Atenção" acima do limite das Configurações e "Dentro"
            nos demais casos. Com meta zero, é "Estourou" se houver gasto e "Sem meta" se não houver. A meta da reserva é
            a média de despesa dos meses anteriores (até 3) vezes os meses desejados.
          </p>
        </details>
        <details>
          <summary>
            <h2>Relatórios</h2>
          </summary>
          <p>
            Escolha o ano para ver o total e o gráfico de linhas de receitas e despesas mês a mês. Os botões abrem os
            valores de cada mês, as despesas por categoria e a comparação entre gastos fixos e
            variáveis. Percentual poupado é o guardado menos o retirado, dividido pelas receitas; sem receita, aparece
            "—". O saldo da reserva soma o já guardado e tudo o que foi guardado e retirado até cada mês.
          </p>
        </details>
        <details>
          <summary>
            <h2>Dados de exemplo</h2>
          </summary>
          <p>
            Enquanto não houver lançamento, fixo ou parcelamento, a tela Início oferece adicionar registros de demonstração. Eles aparecem com a marca
            "Exemplo", não entram em nenhuma conta, não podem ser editados nem usados nos seus registros e saem todos de
            uma vez em "Remover exemplos".
          </p>
        </details>
        <details>
          <summary>
            <h2>Configurações e conta</h2>
          </summary>
          <p>
            Em <Link to="/configuracoes">Configurações</Link>, mude o limite de atenção e o ano inicial da lista de
            meses (36 meses). Esqueceu a senha? Na tela de entrada, peça o link por e-mail. Em{' '}
            <Link to="/conta">Minha conta</Link> você pode excluir a conta e todos os dados.
          </p>
        </details>
      </article>

      <p className="ligacoes">
        <Link to="/termos">Termos de uso</Link>
        <Link to="/privacidade">Política de privacidade</Link>
      </p>
    </>
  )
}
