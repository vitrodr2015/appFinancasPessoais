export function Erro({ mensagem }: { mensagem: string }) {
  return mensagem ? (
    <p role="alert" className="aviso aviso-erro">
      {mensagem}
    </p>
  ) : null
}

export function Sucesso({ mensagem }: { mensagem: string }) {
  return mensagem ? (
    <p role="status" className="aviso aviso-sucesso">
      {mensagem}
    </p>
  ) : null
}

export function Carregando() {
  return (
    <p role="status" className="carregando">
      Carregando...
    </p>
  )
}

export function FalhaAoCarregar({ mensagem, aoTentar }: { mensagem: string; aoTentar: () => void }) {
  return (
    <div className="cartao">
      <Erro mensagem={mensagem} />
      <button type="button" onClick={aoTentar}>
        Tentar de novo
      </button>
    </div>
  )
}
