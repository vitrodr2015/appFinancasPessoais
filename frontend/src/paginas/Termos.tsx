import { Link } from 'react-router'
import { Documento } from '../componentes/Documento'

/** AJU-02. */
export function Termos() {
  return (
    <Documento titulo="Termos de uso">
      <h2>O que é o app</h2>
      <p>
        Minhas finanças é uma ferramenta para você anotar e acompanhar o seu próprio dinheiro. Ele não se liga a
        bancos nem a cartões, não movimenta valores e não dá consultoria financeira, contábil ou de investimentos.
      </p>

      <h2>Sua conta</h2>
      <p>
        Você cria a conta com nome, e-mail e senha. Escolha uma senha que não use em outros lugares, não a
        compartilhe e use o botão "Sair" em aparelhos que não são seus.
      </p>

      <h2>O que você registra</h2>
      <p>
        Os dados são informados por você, e os resultados dependem deles. Antes de decidir ou pagar algo, confira os
        valores e as datas nos extratos, faturas e contratos oficiais. Faturas, parcelas e previsões são calculadas
        pelas regras descritas no manual, que podem ser diferentes das do seu banco (por exemplo, em fins de semana e
        feriados).
      </p>
      <p>
        Não anote nos campos de texto senhas, números completos de cartão ou outros dados que você não queira
        guardar aqui. Não use o app para atividade contrária à lei nem tente acessar a conta de outra pessoa.
      </p>

      <h2>Disponibilidade e cópias</h2>
      <p>
        O app pode ter falhas, ficar fora do ar ou mudar. Ele ainda não tem função para exportar os seus dados, então
        mantenha com você os documentos e anotações que forem importantes.
      </p>

      <h2>Encerrar o uso</h2>
      <p>
        Você pode excluir a conta quando quiser, em "Minha conta". Isso apaga os seus cadastros e registros e não pode
        ser desfeito.
      </p>

      <h2>Mudanças e privacidade</h2>
      <p>
        Estes termos podem ser atualizados, e a versão que vale é a que estiver nesta página. O tratamento dos seus
        dados está na <Link to="/privacidade">Política de privacidade</Link>.
      </p>
    </Documento>
  )
}
