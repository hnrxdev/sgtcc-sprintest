import StatusBadge from './StatusBadge.jsx'

/** Card "Tema / Orientador / Situação" que abre as telas do aluno (igual ao protótipo). */
export default function CabecalhoTcc({ tcc, children }) {
  return (
    <section className="card">
      <div className="ficha">
        <div className="ficha__linha">
          <span className="ficha__rotulo">Tema:</span>
          <span className="ficha__tema">{tcc.tema}</span>
        </div>
        <div className="ficha__linha">
          <span className="ficha__rotulo">Orientador:</span>
          <span className="ficha__valor">{tcc.orientador.nome}</span>
        </div>
        <div className="ficha__linha">
          <span className="ficha__rotulo">Situação:</span>
          <StatusBadge status={tcc.situacao} grande />
        </div>
      </div>
      {children}
    </section>
  )
}
