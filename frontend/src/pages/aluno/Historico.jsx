import { useLocation, useSearchParams } from 'react-router-dom'
import CabecalhoTcc from '../../components/CabecalhoTcc.jsx'
import Layout from '../../components/Layout.jsx'
import Timeline from '../../components/Timeline.jsx'
import { Carregando, ErroCarregamento } from '../../components/Feedback.jsx'
import { useCarregar } from '../../useCarregar.js'

export default function Historico() {
  const { key } = useLocation()
  const [busca] = useSearchParams()
  return <HistoricoTcc key={key} tccId={busca.get('tccId')} />
}

function HistoricoTcc({ tccId }) {
  const tcc = useCarregar(tccId ? `/tccs/${encodeURIComponent(tccId)}` : '/meu-tcc')
  const historico = useCarregar(tcc.dados ? `/tccs/${tcc.dados.id}/historico` : null)
  const erro = tcc.erro || historico.erro

  return (
    <Layout titulo="Revisões e histórico do TCC">
      {erro ? (
        <ErroCarregamento erro={erro} aoTentarDeNovo={tcc.erro ? tcc.recarregar : historico.recarregar} />
      ) : !tcc.dados || !historico.dados ? (
        <Carregando />
      ) : (
        <div className="coluna">
          <CabecalhoTcc tcc={tcc.dados} />
          <section className="card">
            <div className="card__cabecalho">
              <h2 className="card__titulo">Histórico do TCC</h2>
            </div>
            <Timeline registros={historico.dados} />
          </section>
        </div>
      )}
    </Layout>
  )
}
