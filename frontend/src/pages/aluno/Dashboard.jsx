import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowRight, FileCheck2, GraduationCap } from 'lucide-react'
import Layout from '../../components/Layout.jsx'
import CabecalhoTcc from '../../components/CabecalhoTcc.jsx'
import TabelaEntregas from '../../components/TabelaEntregas.jsx'
import DetalheEntregaModal from '../../components/DetalheEntrega.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import Timeline from '../../components/Timeline.jsx'
import { Carregando, ErroCarregamento, Vazio } from '../../components/Feedback.jsx'
import { useCarregar } from '../../useCarregar.js'
import { data, dataHora, nota } from '../../format.js'

/** Entrega com o envio mais recente (ou a primeira ainda em aberto). */
function ultimaEntrega(entregas) {
  const comEnvio = entregas.filter((e) => e.envios.length)
  if (comEnvio.length) {
    return comEnvio.reduce((a, b) =>
      a.envios[a.envios.length - 1].dataEnvio > b.envios[b.envios.length - 1].dataEnvio ? a : b,
    )
  }
  return entregas[0]
}

/** Parecer mais recente dado pelo orientador, para o card "Revisões e histórico". */
function ultimoParecer(entregas) {
  const revisoes = entregas.flatMap((e) => e.envios.filter((v) => v.revisao).map((v) => ({ entrega: e, revisao: v.revisao })))
  return revisoes.sort((a, b) => (a.revisao.dataRevisao < b.revisao.dataRevisao ? 1 : -1))[0]
}

export default function Dashboard() {
  const navigate = useNavigate()
  const tcc = useCarregar('/meu-tcc')
  const historico = useCarregar(tcc.dados ? `/tccs/${tcc.dados.id}/historico` : null)
  const [detalhe, setDetalhe] = useState(null)

  if (tcc.carregando && !tcc.dados) return <Layout titulo="Dashboard"><Carregando /></Layout>
  if (tcc.erro?.status === 404) {
    return (
      <Layout titulo="Dashboard">
        <div className="card">
          <Vazio icone={GraduationCap} titulo="Nenhum TCC cadastrado">{tcc.erro.message}</Vazio>
        </div>
      </Layout>
    )
  }
  if (tcc.erro) return <Layout titulo="Dashboard"><ErroCarregamento erro={tcc.erro} aoTentarDeNovo={tcc.recarregar} /></Layout>

  const t = tcc.dados
  const ultima = ultimaEntrega(t.entregas)
  const parecer = ultimoParecer(t.entregas)
  const irParaEnvio = (entrega) => navigate(`/aluno/entregas?entrega=${entrega.id}`)
  const vf = t.versaoFinal

  return (
    <Layout titulo="Dashboard">
      <div className="grade grade--dashboard">
        <div className="coluna">
          <CabecalhoTcc tcc={t}>
            {ultima && (
              <>
                <hr className="divisor" />
                <div className="ficha__linha" style={{ marginBottom: 12 }}>
                  <span className="ficha__rotulo">Última entrega:</span>
                </div>
                <TabelaEntregas entregas={[ultima]} aoEnviar={irParaEnvio} aoVerDetalhes={setDetalhe} compacta somenteLeitura={t.situacao !== 'EM_ANDAMENTO'} />
              </>
            )}
          </CabecalhoTcc>

          <section className="card card--sem-padding">
            <div className="card__cabecalho">
              <div>
                <h2 className="card__titulo">Minhas entregas e situação</h2>
                <p className="card__subtitulo">Entregas solicitadas pelo seu orientador</p>
              </div>
              <Link to="/aluno/entregas" className="btn btn--fantasma btn--pequeno">
                Abrir <ArrowRight size={15} />
              </Link>
            </div>
            {t.entregas.length ? (
              <TabelaEntregas entregas={t.entregas} aoEnviar={irParaEnvio} aoVerDetalhes={setDetalhe} compacta somenteLeitura={t.situacao !== 'EM_ANDAMENTO'} />
            ) : (
              <Vazio titulo="Nenhuma entrega solicitada ainda" />
            )}
          </section>
        </div>

        <div className="coluna">
          <section className="card">
            <div className="card__cabecalho">
              <h2 className="card__titulo">Revisões e histórico</h2>
              <Link to="/aluno/historico" className="btn btn--fantasma btn--pequeno">
                Ver tudo <ArrowRight size={15} />
              </Link>
            </div>
            {historico.dados ? <Timeline registros={historico.dados} comFiltros={false} limite={3} /> : <Carregando />}
            {parecer && (
              <div className="parecer mt-16">
                <div className="parecer__rotulo">Último parecer · {parecer.entrega.titulo}</div>
                <p className="mt-8">{parecer.revisao.parecer || parecer.revisao.correcao}</p>
                <div className="mt-8">
                  <button className="btn btn--claro btn--pequeno" onClick={() => setDetalhe(parecer.entrega)}>
                    Ver documento revisado
                  </button>
                </div>
              </div>
            )}
          </section>

          <section className="card">
            <h2 className="card__titulo">Versão final e banca</h2>
            <div className="status-linha mt-16">
              <span className="negrito">Status:</span>
              <StatusBadge status={vf.situacao} />
            </div>
            <hr className="divisor" />
            <p className="texto-suave texto-pequeno">
              {vf.situacao === 'AGUARDANDO_ENVIO' && 'Quando a monografia estiver pronta, encaminhe a versão final ao seu orientador.'}
              {vf.situacao === 'ENVIADA_AO_ORIENTADOR' && `Enviada ao orientador em ${dataHora(vf.dataEnvioOrientador)}. Aguardando encaminhamento à banca.`}
              {vf.situacao === 'ENCAMINHADA_BANCA' && `Encaminhada à banca em ${data(vf.dataEncaminhamento)}.`}
              {t.dataApresentacao && !t.resultado && ` Apresentação em ${dataHora(t.dataApresentacao)}.`}
            </p>
            {t.resultado && <p className="resultado__nota mt-16">Nota final: {nota(t.resultado.notaFinal)}</p>}
            <Link to="/aluno/versao-final" className={`btn btn--bloco mt-16 ${vf.situacao === 'AGUARDANDO_ENVIO' ? 'btn--sucesso' : 'btn--contorno'}`}>
              <FileCheck2 size={17} />
              {vf.situacao === 'AGUARDANDO_ENVIO' ? 'Encaminhar versão final' : 'Acompanhar versão final'}
            </Link>
            <p className="texto-pequeno texto-suave mt-16" style={{ textAlign: 'center' }}>
              Encaminhado para banca: <strong>{vf.situacao === 'ENCAMINHADA_BANCA' ? 'Sim' : 'Não'}</strong>
            </p>
          </section>
        </div>
      </div>

      {detalhe && <DetalheEntregaModal entrega={detalhe} aoFechar={() => setDetalhe(null)} />}
    </Layout>
  )
}
