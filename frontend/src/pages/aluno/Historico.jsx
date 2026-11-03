import Layout from '../../components/Layout.jsx'
import Timeline from '../../components/Timeline.jsx'
import { Carregando, ErroCarregamento } from '../../components/Feedback.jsx'
import { useCarregar } from '../../useCarregar.js'

export default function Historico() {
  const tcc = useCarregar('/meu-tcc')
  const historico = useCarregar(tcc.dados ? `/tccs/${tcc.dados.id}/historico` : null)
  const erro = tcc.erro || historico.erro

  return (
    <Layout titulo="Revisões e histórico do TCC">
      {erro ? (
        <ErroCarregamento erro={erro} aoTentarDeNovo={tcc.recarregar} />
      ) : !historico.dados ? (
        <Carregando />
      ) : (
        <section className="card">
          <div className="card__cabecalho">
            <div>
              <h2 className="card__titulo">{tcc.dados.tema}</h2>
              <p className="card__subtitulo">Tudo o que aconteceu no seu TCC, do mais recente ao mais antigo.</p>
            </div>
          </div>
          <Timeline registros={historico.dados} />
        </section>
      )}
    </Layout>
  )
}
