import { Link } from 'react-router'
import { Documento } from '../componentes/Documento'

/** RT08. Ao mudar o que o app guarda ou envia, atualize este texto. */
export function Privacidade() {
  return (
    <Documento titulo="Política de privacidade">
      <p>
        Esta página diz quais dados o app guarda, para que servem e como apagá-los, levando em conta a Lei Geral de
        Proteção de Dados (LGPD).
      </p>

      <h2>O que é guardado no servidor</h2>
      <ul>
        <li>Da conta: nome, e-mail, data de criação e a senha, somente embaralhada (hash), nunca em texto.</li>
        <li>
          Do seu controle: categorias, formas de pagamento (nos cartões, só o nome e os dias de fechamento e de
          vencimento), lançamentos com descrição e observação, fixos, parcelamentos, metas alteradas, plano da reserva
          e configurações. A conta nova já recebe uma lista de categorias e de formas de pagamento comuns, que você
          pode alterar e apagar.
        </li>
        <li>
          Da recuperação de senha: o hash do código enviado e o prazo dele, até o código ser usado, ser substituído
          por um novo pedido ou a conta ser excluída.
        </li>
      </ul>
      <p>O app não pede CPF, endereço, número de cartão nem senha de banco.</p>

      <h2>Para que servem</h2>
      <p>
        Para você entrar na sua conta, ver os seus registros e receber as contas feitas sobre eles. O app não tem
        publicidade nem ferramentas de medição de audiência, e não vende os seus dados.
      </p>

      <h2>No seu navegador</h2>
      <p>
        O app não usa cookies. Ele guarda no navegador o seu nome, o e-mail e uma chave de acesso, que expira depois
        de algumas horas (8, na configuração padrão). "Sair" apaga essas informações do navegador.
      </p>

      <h2>E-mail</h2>
      <p>
        O único e-mail que o app envia é o de recuperação de senha, quando alguém o pede. Ele passa pelo serviço de
        e-mail configurado por quem mantém o app, que recebe o endereço de destino e o conteúdo da mensagem, com o seu
        nome e o link.
      </p>

      <h2>Quem consegue ver</h2>
      <p>
        Cada usuário vê somente os próprios dados. Quem administra o servidor e o banco de dados tem acesso técnico ao
        que está guardado: fora a senha, o app não criptografa os registros no banco. O servidor também anota erros
        técnicos em registros (logs), que podem conter, por exemplo, o seu e-mail quando um envio falha.
      </p>

      <h2>Corrigir e apagar</h2>
      <p>
        Você vê e altera os seus cadastros e registros nas próprias telas. Hoje o app não permite alterar o nome e o
        e-mail da conta. Para apagar tudo, use "Minha conta" e "Excluir minha conta": a conta, os cadastros, os
        registros, os dados de exemplo e o código de recuperação são removidos do banco na hora. Os logs e eventuais
        cópias de segurança feitas por quem hospeda o app não são alterados por essa exclusão.
      </p>

      <h2>Responsável e contato</h2>
      <p>
        O nome do responsável pelo app e o canal de contato para pedidos sobre os seus dados ainda não foram
        informados. Eles precisam constar aqui antes de o cadastro ser aberto ao público.
      </p>

      <p>
        Veja também os <Link to="/termos">Termos de uso</Link>.
      </p>
    </Documento>
  )
}
