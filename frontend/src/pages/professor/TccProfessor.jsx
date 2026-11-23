import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { ArrowLeft, ArrowRightLeft, Ban, CheckCircle2, ClipboardCheck, ClipboardPlus, GraduationCap, Hourglass, Pencil, Send } from 'lucide-react'
import Layout from '../../components/Layout.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import Arquivo from '../../components/Arquivo.jsx'
import Timeline from '../../components/Timeline.jsx'
import Modal from '../../components/Modal.jsx'
import { ListaEnvios } from '../../components/DetalheEntrega.jsx'
import { Carregando, ErroCarregamento, Vazio } from '../../components/Feedback.jsx'
import { useToast } from '../../components/Toast.jsx'
import { useCarregar } from '../../useCarregar.js'
import { api } from '../../api.js'
import { data, dataHora, iniciais } from '../../format.js'
import { Etapas, MembrosBanca } from '../aluno/VersaoFinal.jsx'
import SolicitarEntregaModal from './SolicitarEntregaModal.jsx'
import RevisarEntregaModal from './RevisarEntregaModal.jsx'
import EditarTccModal from './EditarTccModal.jsx'
import TransferirOrientacaoModal from './TransferirOrientacaoModal.jsx'

/** US14 — Professor encaminha a versão final do aluno para a banca de avaliadores. */
function EncaminharBanca({ tcc, aoEncaminhar }) {
  const toast = useToast()
  const avaliadores = useCarregar('/avaliadores')
  const [marcados, setMarcados] = useState([])
  const [observacoes, setObservacoes] = useState('')
  const [confirmando, setConfirmando] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState('')

  const alternar = (id) => setMarcados((atual) => (atual.includes(id) ? atual.filter((x) => x !== id) : [...atual, id]))
  const escolhidos = (avaliadores.dados ?? []).filter((a) => marcados.includes(a.id))

  async function encaminhar() {
    setEnviando(true)
    setErro('')
    try {
      const versaoFinal = await api.post(`/tccs/${tcc.id}/versao-final/encaminhamento`, {
        avaliadoresIds: marcados,
        observacoes: observacoes.trim() || null,
      })
      setConfirmando(false)
      aoEncaminhar(versaoFinal)
      toast('Versão final encaminhada à banca. Os avaliadores e você (cópia) foram notificados.')
    } catch (falha) {
      setErro(falha.message)
      setConfirmando(false)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="formulario mt-16">
      <div>
        <span className="campo__rotulo">Professores avaliadores (banca)</span>
        {avaliadores.carregando ? (
          <Carregando />
        ) : (
          <div className="avaliadores mt-8">
            {(avaliadores.dados ?? []).map((a) => (
              <label key={a.id} className={`avaliador ${marcados.includes(a.id) ? 'avaliador--marcado' : ''}`}>
                <input type="checkbox" checked={marcados.includes(a.id)} onChange={() => alternar(a.id)} />
                <div>
                  <div className="avaliador__nome">{a.nome}</div>
                  <div className="avaliador__inst">{a.instituicao} · {a.email}</div>
                </div>
              </label>
            ))}
          </div>
        )}
      </div>
      <label className="campo">
        <span className="campo__rotulo">Observações para a banca e o aluno (opcional)</span>
        <textarea className="entrada" value={observacoes} maxLength={2000} onChange={(e) => setObservacoes(e.target.value)} placeholder="Ex.: data prevista da defesa" />
      </label>
      {erro && <div className="aviso aviso--perigo">{erro}</div>}
      <button className="btn btn--sucesso btn--bloco" disabled={!marcados.length || enviando} onClick={() => setConfirmando(true)}>
        <Send size={16} /> Encaminhar para a banca
      </button>

      {confirmando && (
        <Modal
          titulo="Encaminhar versão final à banca?"
          aoFechar={() => !enviando && setConfirmando(false)}
          rodape={
            <>
              <button className="btn btn--fantasma" onClick={() => setConfirmando(false)} disabled={enviando}>Voltar</button>
              <button className="btn btn--sucesso" onClick={encaminhar} disabled={enviando}>
                {enviando ? <span className="spinner spinner--pequeno" /> : <Send size={16} />} Confirmar encaminhamento
              </button>
            </>
          }
        >
          <p>
            A versão final de <strong>{tcc.aluno.nome}</strong> será enviada para:
          </p>
          <MembrosBanca avaliadores={escolhidos} />
          <p className="texto-suave texto-pequeno">
            Você receberá uma cópia do encaminhamento, o aluno será avisado e o registro ficará no histórico do TCC. Depois de encaminhada, a versão final não pode ser substituída.
          </p>
        </Modal>
      )}
    </div>
  )
}

export default function TccProfessor() {
  const { tccId } = useParams()
  const navegar = useNavigate()
  const toast = useToast()
  const tcc = useCarregar(`/tccs/${tccId}`)
  const historico = useCarregar(`/tccs/${tccId}/historico`)
  const [solicitando, setSolicitando] = useState(false)
  const [revisando, setRevisando] = useState(null)
  const [editando, setEditando] = useState(false)
  const [transferindo, setTransferindo] = useState(false)

  if (tcc.carregando && !tcc.dados) return <Layout titulo="Acompanhamento do TCC"><Carregando /></Layout>
  if (tcc.erro) return <Layout titulo="Acompanhamento do TCC"><ErroCarregamento erro={tcc.erro} aoTentarDeNovo={tcc.recarregar} /></Layout>

  const t = tcc.dados
  const vf = t.versaoFinal
  const aguardandoRevisao = t.entregas.filter((e) => e.situacao === 'EM_REVISAO').length
  const emAndamento = t.situacao === 'EM_ANDAMENTO'

  function aoSolicitar(entrega) {
    setSolicitando(false)
    tcc.recarregar() // recarrega para reordenar as entregas por prazo
    historico.recarregar()
    toast(`${entrega.titulo} solicitada. ${t.aluno.nome} foi notificado.`)
  }

  function aoEditar(atualizado) {
    setEditando(false)
    tcc.setDados(atualizado)
    historico.recarregar()
    toast('TCC atualizado. O aluno foi notificado.')
  }

  function aoTransferir(destino) {
    toast(`Orientação transferida para ${destino.nome}.`)
    navegar('/professor', { replace: true })
  }

  function aoRevisar(atualizada, resultado) {
    setRevisando(null)
    tcc.setDados({ ...t, entregas: t.entregas.map((e) => (e.id === atualizada.id ? { ...atualizada, numero: e.numero } : e)) })
    historico.recarregar()
    toast(resultado === 'APROVADO' ? 'Entrega concluída. O aluno foi notificado.' : 'Correções solicitadas. O aluno foi notificado.')
  }

  return (
    <Layout titulo="Acompanhamento do TCC">
      <Link to="/professor" className="btn btn--fantasma btn--pequeno" style={{ marginBottom: 14 }}>
        <ArrowLeft size={16} /> Meus orientandos
      </Link>

      <div className="coluna">
        <section className="card">
          <div className="orientando__topo">
            <div className="avatar">{iniciais(t.aluno.nome)}</div>
            <div style={{ flex: 1 }}>
              <div className="orientando__nome">{t.aluno.nome}</div>
              <div className="orientando__matricula">{t.aluno.matricula} · {t.aluno.curso} · {t.aluno.email}</div>
            </div>
            <StatusBadge status={t.situacao} grande />
            <button className="btn btn--contorno btn--pequeno" onClick={() => setEditando(true)}>
              <Pencil size={15} /> Editar TCC
            </button>
          </div>
          {!emAndamento && (
            <div className={`aviso ${t.situacao === 'CONCLUIDO' ? 'aviso--sucesso' : 'aviso--perigo'} mt-16`}>
              {t.situacao === 'CONCLUIDO' ? <CheckCircle2 size={18} /> : <Ban size={18} />}
              <span>
                Este TCC está <strong>{t.situacao === 'CONCLUIDO' ? 'concluído' : 'reprovado'}</strong>: não recebe novas entregas nem revisões.
                O motivo está no histórico. Use “Editar TCC” para reabrir, se precisar.
              </span>
            </div>
          )}
          <hr className="divisor" />
          <div className="ficha">
            <div className="ficha__linha"><span className="ficha__rotulo">Tema:</span><span className="ficha__tema">{t.tema}</span></div>
            <div className="ficha__linha"><span className="ficha__rotulo">Início:</span><span className="ficha__valor">{data(t.dataInicio)}</span></div>
          </div>
          <button className="btn btn--contorno btn--pequeno mt-16" onClick={() => setTransferindo(true)}>
            <ArrowRightLeft size={15} /> Transferir orientação
          </button>
        </section>

        <div className="grade grade--lateral">
          <div className="coluna">
            <section className="card card--sem-padding" id="entregas-tcc">
              <div className="card__cabecalho" style={{ marginBottom: 6 }}>
                <div>
                  <h2 className="card__titulo">Entregas</h2>
                  <p className="card__subtitulo">
                    {aguardandoRevisao > 0
                      ? `${aguardandoRevisao} entrega(s) aguardando a sua revisão.`
                      : 'Arquivos enviados pelo aluno, com as revisões de cada versão.'}
                  </p>
                </div>
                {emAndamento && (
                  <button className="btn btn--primario btn--pequeno" onClick={() => setSolicitando(true)}>
                    <ClipboardPlus size={16} /> Solicitar entrega
                  </button>
                )}
              </div>
              {t.entregas.length === 0 && (
                <Vazio titulo="Nenhuma entrega solicitada">{emAndamento && 'Use “Solicitar entrega” para criar a primeira.'}</Vazio>
              )}
              {t.entregas.map((e) => (
                <div key={e.id} className={`detalhe-entrega ${e.situacao === 'EM_REVISAO' ? 'detalhe-entrega--destaque' : ''}`}>
                  <div className="detalhe-entrega__topo">
                    <div className="linha">
                      <span className="numero">{e.numero}</span>
                      <div>
                        <div className="entrega__titulo">{e.titulo}</div>
                        <div className={`texto-pequeno ${e.atrasada ? 'prazo--atrasado' : 'texto-suave'}`}>Prazo {data(e.prazo)}{e.atrasada && ' · atrasada'}</div>
                      </div>
                    </div>
                    <div className="linha">
                      <StatusBadge status={e.situacao} />
                      {emAndamento && e.situacao === 'EM_REVISAO' && (
                        <button className="btn btn--sucesso btn--pequeno" onClick={() => setRevisando(e)}>
                          <ClipboardCheck size={15} /> Revisar entrega
                        </button>
                      )}
                    </div>
                  </div>
                  {e.descricao && <p className="texto-pequeno texto-suave mt-8">{e.descricao}</p>}
                  {e.envios.length > 0 && <ListaEnvios entrega={e} />}
                </div>
              ))}
            </section>

            <section className="card">
              <div className="card__cabecalho">
                <h2 className="card__titulo">Histórico do TCC</h2>
                {t.entregas.length > 0 && (
                  <a href="#entregas-tcc" className="btn btn--fantasma btn--pequeno">Ver entregas e revisões</a>
                )}
              </div>
              {historico.erro ? (
                <ErroCarregamento erro={historico.erro} aoTentarDeNovo={historico.recarregar} />
              ) : historico.dados ? <Timeline registros={historico.dados} /> : <Carregando />}
            </section>
          </div>

          <aside className="card">
            <div className="card__cabecalho" style={{ marginBottom: 14 }}>
              <h2 className="card__titulo">Versão final e banca</h2>
              <StatusBadge status={vf.situacao} />
            </div>
            <Etapas situacao={vf.situacao} />

            {vf.situacao === 'AGUARDANDO_ENVIO' && (
              <div className="aviso aviso--alerta">
                <Hourglass size={18} />
                <span>O aluno ainda não enviou a versão final. Você será notificado quando ela chegar.</span>
              </div>
            )}

            {vf.nomeArquivo && (
              <>
                <Arquivo
                  nome={vf.nomeArquivo}
                  bytes={vf.tamanhoBytes}
                  detalhe={`recebida em ${dataHora(vf.dataEnvioOrientador)}`}
                  urlDownload={`/tccs/${t.id}/versao-final/arquivo`}
                />
                {vf.observacoesAluno && <p className="texto-pequeno texto-suave mt-8">Mensagem do aluno: “{vf.observacoesAluno}”</p>}
              </>
            )}

            {emAndamento && vf.situacao === 'ENVIADA_AO_ORIENTADOR' && (
              <EncaminharBanca tcc={t} aoEncaminhar={(versaoFinal) => { tcc.setDados({ ...t, versaoFinal }); historico.recarregar() }} />
            )}

            {vf.situacao === 'ENCAMINHADA_BANCA' && (
              <div className="mt-16 formulario">
                <div className="aviso aviso--sucesso">
                  <CheckCircle2 size={18} />
                  <span>Encaminhada à banca em <strong>{dataHora(vf.dataEncaminhamento)}</strong>.</span>
                </div>
                <div>
                  <h3 className="negrito linha" style={{ marginBottom: 12 }}><GraduationCap size={18} /> Banca avaliadora</h3>
                  <MembrosBanca avaliadores={vf.avaliadores} />
                </div>
                {vf.observacoesOrientador && (
                  <div className="parecer">
                    <div className="parecer__rotulo">Observações do encaminhamento</div>
                    <p className="mt-8">{vf.observacoesOrientador}</p>
                  </div>
                )}
              </div>
            )}
          </aside>
        </div>
      </div>
      {solicitando && <SolicitarEntregaModal tcc={t} aoFechar={() => setSolicitando(false)} aoSolicitar={aoSolicitar} />}
      {editando && <EditarTccModal tcc={t} aoFechar={() => setEditando(false)} aoSalvar={aoEditar} />}
      {transferindo && <TransferirOrientacaoModal tcc={t} aoFechar={() => setTransferindo(false)} aoTransferir={aoTransferir} />}
      {revisando && <RevisarEntregaModal entrega={revisando} aoFechar={() => setRevisando(null)} aoRevisar={aoRevisar} />}
    </Layout>
  )
}
