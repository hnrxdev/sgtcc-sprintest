import { Eye, Send, RotateCcw, Clock } from 'lucide-react'
import { data, relativo } from '../format.js'
import StatusBadge from './StatusBadge.jsx'

/** Botão da coluna "Ação", conforme a situação da entrega (protótipo: Enviar / Reenviar / Aguardar / Feedback). */
function Acao({ entrega, aoEnviar, aoVerDetalhes, somenteLeitura }) {
  // TCC concluído ou reprovado (Sprint 5): só dá para consultar o feedback
  if (somenteLeitura && entrega.situacao !== 'CONCLUIDA') {
    return <span className="texto-suave texto-pequeno">—</span>
  }
  switch (entrega.situacao) {
    case 'PENDENTE':
      return (
        <button className="btn btn--primario btn--pequeno" onClick={() => aoEnviar(entrega)}>
          <Send size={15} /> Enviar trabalho
        </button>
      )
    case 'CORRECAO_SOLICITADA':
      return (
        <button className="btn btn--primario btn--pequeno" onClick={() => aoEnviar(entrega)}>
          <RotateCcw size={15} /> Reenviar trabalho
        </button>
      )
    case 'EM_REVISAO':
      return (
        <span className="btn btn--inativo btn--pequeno" title="O orientador ainda não revisou este envio">
          <Clock size={15} /> Aguardando
        </span>
      )
    default:
      return (
        <button className="btn btn--claro btn--pequeno" onClick={() => aoVerDetalhes(entrega)}>
          <Eye size={15} /> Ver feedback
        </button>
      )
  }
}

export default function TabelaEntregas({ entregas, selecionadaId, aoEnviar, aoVerDetalhes, compacta = false, somenteLeitura = false }) {
  // descrição e correções aparecem no painel "Nova entrega" e no detalhe da entrega
  return (
    <div className="tabela-rolagem">
      <table className="tabela">
        <thead>
          <tr>
            <th>Entrega</th>
            <th>Prazo</th>
            <th>Status</th>
            <th>Ação</th>
          </tr>
        </thead>
        <tbody>
          {entregas.map((entrega) => (
            <tr key={entrega.id} className={entrega.id === selecionadaId ? 'selecionada' : ''}>
              <td>
                <div className="entrega__celula">
                  <span className="numero">{entrega.numero}</span>
                  <div>
                    <button
                      className={`entrega__titulo link-titulo ${entrega.envios.length ? 'link-titulo--ativo' : ''}`}
                      onClick={() => entrega.envios.length && aoVerDetalhes(entrega)}
                      title={entrega.descricao}
                    >
                      {entrega.titulo}
                    </button>
                    {!compacta && entrega.rascunho && <div className="entrega__descricao">Há um rascunho salvo</div>}
                  </div>
                </div>
              </td>
              <td className={`prazo ${entrega.atrasada ? 'prazo--atrasado' : ''}`}>
                {data(entrega.prazo)}
                {entrega.situacao !== 'CONCLUIDA' && entrega.situacao !== 'EM_REVISAO' && (
                  <span className="prazo__relativo">
                    {entrega.atrasada ? `atrasada · ${relativo(entrega.prazo)}` : relativo(entrega.prazo)}
                  </span>
                )}
              </td>
              <td>
                <StatusBadge status={entrega.situacao} />
              </td>
              <td>
                <Acao entrega={entrega} aoEnviar={aoEnviar} aoVerDetalhes={aoVerDetalhes} somenteLeitura={somenteLeitura} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
