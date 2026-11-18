import { Ban, CheckCircle2 } from 'lucide-react'
import StatusBadge from './StatusBadge.jsx'

/** Sprint 5 — aviso mostrado ao aluno quando o orientador concluiu ou reprovou o TCC. */
export function AvisoTccEncerrado({ situacao }) {
  if (situacao === 'EM_ANDAMENTO') return null
  const concluido = situacao === 'CONCLUIDO'
  return (
    <div className={`aviso ${concluido ? 'aviso--sucesso' : 'aviso--perigo'} mt-16`}>
      {concluido ? <CheckCircle2 size={18} /> : <Ban size={18} />}
      <span>
        {concluido
          ? 'Seu TCC foi concluído. Parabéns! Não há mais entregas a enviar.'
          : 'Seu TCC foi reprovado pelo orientador, por isso os envios estão bloqueados. O motivo está em Revisões e histórico.'}
      </span>
    </div>
  )
}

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
      <AvisoTccEncerrado situacao={tcc.situacao} />
      {children}
    </section>
  )
}
