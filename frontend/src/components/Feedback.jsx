import { Inbox } from 'lucide-react'

export function Carregando({ texto = 'Carregando...' }) {
  return (
    <div className="carregando">
      <div className="spinner" />
      <span>{texto}</span>
    </div>
  )
}

export function Vazio({ icone: Icone = Inbox, titulo, children }) {
  return (
    <div className="vazio">
      <Icone size={36} className="vazio__icone" />
      <p className="vazio__titulo">{titulo}</p>
      {children && <p className="mt-8">{children}</p>}
    </div>
  )
}

export function ErroCarregamento({ erro, aoTentarDeNovo }) {
  return (
    <div className="card">
      <div className="aviso aviso--perigo">
        <div>
          <strong>Não foi possível carregar.</strong> {erro?.message}
          {aoTentarDeNovo && (
            <div className="mt-8">
              <button className="btn btn--contorno btn--pequeno" onClick={aoTentarDeNovo}>
                Tentar novamente
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
