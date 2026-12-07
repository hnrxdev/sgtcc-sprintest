import { useMemo, useState } from 'react'
import { AlertTriangle, ArrowRightLeft, Award, Ban, CalendarClock, CheckCircle2, ClipboardList, FileUp, GraduationCap, Pencil, RotateCcw, Send, Star, UserCheck, UserPlus, UserX } from 'lucide-react'
import { dataHora } from '../format.js'
import { Vazio } from './Feedback.jsx'

const VISUAL = {
  TCC_CADASTRADO: { icone: GraduationCap, tom: 'neutro' },
  ENTREGA_SOLICITADA: { icone: ClipboardList, tom: 'neutro' },
  ENTREGA_ENVIADA: { icone: FileUp, tom: 'envio' },
  REVISAO_APROVADA: { icone: CheckCircle2, tom: 'sucesso' },
  CORRECAO_SOLICITADA: { icone: AlertTriangle, tom: 'perigo' },
  VERSAO_FINAL_ENVIADA: { icone: Send, tom: 'envio' },
  VERSAO_FINAL_ENCAMINHADA: { icone: GraduationCap, tom: 'banca' },
  TEMA_ALTERADO: { icone: Pencil, tom: 'neutro' },
  TCC_CONCLUIDO: { icone: Award, tom: 'sucesso' },
  TCC_REPROVADO: { icone: Ban, tom: 'perigo-forte' },
  TCC_REABERTO: { icone: RotateCcw, tom: 'envio' },
  ORIENTACAO_TRANSFERIDA: { icone: ArrowRightLeft, tom: 'neutro' },
  BANCA_CONVITE_ENVIADO: { icone: UserPlus, tom: 'banca' },
  BANCA_CONVITE_ACEITO: { icone: UserCheck, tom: 'sucesso' },
  BANCA_CONVITE_RECUSADO: { icone: UserX, tom: 'perigo' },
  BANCA_CONVITE_CANCELADO: { icone: UserX, tom: 'neutro' },
  AVALIACAO_ENCERRADA: { icone: Star, tom: 'banca' },
  APRESENTACAO_AGENDADA: { icone: CalendarClock, tom: 'banca' },
  RESULTADO_DIVULGADO: { icone: Award, tom: 'sucesso' },
}

const TIPOS_BANCA = ['VERSAO_FINAL_ENVIADA', 'VERSAO_FINAL_ENCAMINHADA', 'BANCA_CONVITE_ENVIADO', 'BANCA_CONVITE_ACEITO',
  'BANCA_CONVITE_RECUSADO', 'BANCA_CONVITE_CANCELADO', 'AVALIACAO_ENCERRADA',
  'APRESENTACAO_AGENDADA', 'RESULTADO_DIVULGADO']

const FILTROS = [
  { id: 'todos', rotulo: 'Todos os registros', tipos: null },
  { id: 'envios', rotulo: 'Envios', tipos: ['ENTREGA_ENVIADA'] },
  { id: 'revisoes', rotulo: 'Revisões', tipos: ['REVISAO_APROVADA', 'CORRECAO_SOLICITADA'] },
  { id: 'final', rotulo: 'Versão final e banca', tipos: TIPOS_BANCA },
  { id: 'solicitacoes', rotulo: 'Solicitações', tipos: ['TCC_CADASTRADO', 'ENTREGA_SOLICITADA'] },
  { id: 'tcc', rotulo: 'Dados do TCC', tipos: ['TCC_CADASTRADO', 'TEMA_ALTERADO', 'TCC_CONCLUIDO', 'TCC_REPROVADO', 'TCC_REABERTO', 'ORIENTACAO_TRANSFERIDA'] },
]

/** Linha do tempo do histórico do TCC, com filtros (US10/US11 — base para as próximas sprints). */
export default function Timeline({ registros, comFiltros = true, limite }) {
  const [filtro, setFiltro] = useState('todos')

  const visiveis = useMemo(() => {
    const tipos = FILTROS.find((f) => f.id === filtro)?.tipos
    const filtrados = tipos ? registros.filter((r) => tipos.includes(r.tipo)) : registros
    return limite ? filtrados.slice(0, limite) : filtrados
  }, [registros, filtro, limite])

  return (
    <div>
      {comFiltros && (
        <div className="filtros" role="tablist">
          {FILTROS.map((f) => (
            <button
              key={f.id}
              role="tab"
              aria-selected={filtro === f.id}
              className={`chip ${filtro === f.id ? 'chip--ativo' : ''}`}
              onClick={() => setFiltro(f.id)}
            >
              {f.rotulo}
            </button>
          ))}
        </div>
      )}
      {visiveis.length === 0 ? (
        <Vazio titulo="Nenhum registro">Ainda não há eventos deste tipo no histórico.</Vazio>
      ) : (
        <ol className="timeline">
          {visiveis.map((r) => {
            const { icone: Icone, tom } = VISUAL[r.tipo] || VISUAL.ENTREGA_SOLICITADA
            return (
              <li key={r.id} className="timeline__item">
                <div className={`timeline__icone timeline__icone--${tom}`}>
                  <Icone size={19} />
                </div>
                <div>
                  <div className="timeline__data">{dataHora(r.dataHora)}</div>
                  <div className="timeline__texto texto-livre">{r.descricao}</div>
                  <div className="timeline__autor">por {r.autor}</div>
                </div>
              </li>
            )
          })}
        </ol>
      )}
    </div>
  )
}
