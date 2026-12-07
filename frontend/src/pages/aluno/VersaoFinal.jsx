import { useState } from 'react'
import { AlertTriangle, CheckCircle2, Download, Eye, Hourglass, Send } from 'lucide-react'
import Layout from '../../components/Layout.jsx'
import CabecalhoTcc from '../../components/CabecalhoTcc.jsx'
import SeletorArquivo from '../../components/SeletorArquivo.jsx'
import Arquivo from '../../components/Arquivo.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import Modal from '../../components/Modal.jsx'
import { Carregando, ErroCarregamento } from '../../components/Feedback.jsx'
import { useToast } from '../../components/Toast.jsx'
import { useCarregar } from '../../useCarregar.js'
import { api } from '../../api.js'
import { data, dataHora, iniciais, nota } from '../../format.js'

export function Etapas({ situacao, concluida = false }) {
  const indice = concluida ? 3 : { AGUARDANDO_ENVIO: 0, ENVIADA_AO_ORIENTADOR: 1, ENCAMINHADA_BANCA: 2 }[situacao]
  const etapas = [
    ['Envio ao orientador', 'aluno'],
    ['Encaminhamento à banca', 'orientador'],
    ['Avaliação da banca', 'avaliadores'],
  ]
  return (
    <div className="etapas" aria-label="Etapas da versão final">
      {etapas.map(([rotulo, quem], i) => (
        <div key={rotulo} className={`etapa ${i < indice ? 'etapa--feita' : i === indice ? 'etapa--atual' : ''}`}>
          <div className="etapa__barra" />
          <span className="etapa__rotulo">
            {i + 1}. {rotulo}
            <small>{quem}</small>
          </span>
        </div>
      ))}
    </div>
  )
}

export function MembrosBanca({ avaliadores }) {
  return (
    <div className="banca">
      {avaliadores.map((a) => (
        <div key={a.id} className="banca__membro">
          <div className="avatar avatar--pequeno avatar--claro">{iniciais(a.nome)}</div>
          <div>
            <div className="negrito texto-pequeno">{a.nome}</div>
            <div className="texto-pequeno texto-suave">{a.instituicao}</div>
          </div>
        </div>
      ))}
    </div>
  )
}

/** Sprint 3 — Aluno encaminha a versão final do TCC para o professor orientador (e acompanha — US15). */
export default function VersaoFinal() {
  const toast = useToast()
  const tcc = useCarregar('/meu-tcc')
  const [arquivo, setArquivo] = useState(null)
  const [observacoes, setObservacoes] = useState('')
  const [substituindo, setSubstituindo] = useState(false)
  const [confirmando, setConfirmando] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState('')

  if (tcc.carregando && !tcc.dados) return <Layout titulo="Versão final e banca"><Carregando /></Layout>
  if (tcc.erro) return <Layout titulo="Versão final e banca"><ErroCarregamento erro={tcc.erro} aoTentarDeNovo={tcc.recarregar} /></Layout>

  const t = tcc.dados
  const vf = t.versaoFinal
  const pendentes = t.entregas.filter((e) => e.situacao !== 'CONCLUIDA').length
  const emAndamento = t.situacao === 'EM_ANDAMENTO' // Sprint 5: TCC concluído/reprovado não recebe envios
  const mostrarFormulario = emAndamento && (vf.situacao === 'AGUARDANDO_ENVIO' || (vf.situacao === 'ENVIADA_AO_ORIENTADOR' && substituindo))

  async function enviar() {
    setConfirmando(false)
    setEnviando(true)
    setErro('')
    try {
      const versaoFinal = await api.enviarArquivo(`/tccs/${t.id}/versao-final`, { arquivo, observacoes: observacoes.trim() })
      tcc.setDados({ ...t, versaoFinal })
      setArquivo(null)
      setObservacoes('')
      setSubstituindo(false)
      toast('Versão final encaminhada ao seu orientador.')
    } catch (falha) {
      setErro(falha.message)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <Layout titulo="Versão final e banca">
      <div className="coluna">
        <CabecalhoTcc tcc={t} />

        <div className="grade grade--lateral">
          <section className="card">
            <h2 className="card__titulo" style={{ marginBottom: 18 }}>
              Encaminhamento para banca avaliadora
            </h2>
            <Etapas situacao={vf.situacao} concluida={!!t.resultado} />

            {vf.situacao === 'AGUARDANDO_ENVIO' && (
              <div className="aviso aviso--alerta">
                <Hourglass size={18} />
                <span>
                  <strong>Aguardando envio para avaliação.</strong> Encaminhe a versão final (PDF) para o seu orientador, que fará o envio à banca avaliadora.
                </span>
              </div>
            )}

            {vf.situacao === 'ENVIADA_AO_ORIENTADOR' && (
              <div className="aviso aviso--sucesso">
                <CheckCircle2 size={18} />
                <span>
                  <strong>Versão final enviada com sucesso</strong> em {dataHora(vf.dataEnvioOrientador)}. Aguarde o encaminhamento do professor para a banca avaliadora.
                </span>
              </div>
            )}

            {vf.situacao === 'ENCAMINHADA_BANCA' && (
              <div className="aviso aviso--sucesso">
                <CheckCircle2 size={18} />
                <span>
                  <strong>Versão final encaminhada à banca</strong> em {dataHora(vf.dataEncaminhamento)}.
                  {t.dataApresentacao && <> Apresentação: <strong>{dataHora(t.dataApresentacao)}</strong>.</>}
                </span>
              </div>
            )}

            {vf.nomeArquivo && !mostrarFormulario && (
              <div className="mt-16">
                <Arquivo
                  nome={vf.nomeArquivo}
                  bytes={vf.tamanhoBytes}
                  detalhe={`enviado em ${data(vf.dataEnvioOrientador)}`}
                  urlDownload={`/tccs/${t.id}/versao-final/arquivo`}
                />
                {vf.observacoesAluno && <p className="texto-pequeno texto-suave mt-8">Sua observação: “{vf.observacoesAluno}”</p>}
              </div>
            )}

            {vf.situacao === 'ENCAMINHADA_BANCA' && (
              <div className="mt-24">
                <h3 className="negrito" style={{ marginBottom: 12 }}>Membros da banca</h3>
                <MembrosBanca avaliadores={vf.avaliadores} />
                {vf.observacoesOrientador && (
                  <div className="parecer mt-16">
                    <div className="parecer__rotulo">Recado do orientador</div>
                    <p className="mt-8">{vf.observacoesOrientador}</p>
                  </div>
                )}
              </div>
            )}

            {mostrarFormulario && (
              <div className="formulario mt-16">
                {pendentes > 0 && (
                  <div className="aviso aviso--info">
                    <AlertTriangle size={18} />
                    <span>
                      Você ainda tem {pendentes} entrega(s) não concluída(s). Confirme com seu orientador se a monografia já pode ser enviada.
                    </span>
                  </div>
                )}
                <SeletorArquivo arquivo={arquivo} aoSelecionar={setArquivo} extensoes={['pdf']} aoErro={setErro} />
                <label className="campo">
                  <span className="campo__rotulo">Mensagem ao orientador (opcional)</span>
                  <textarea className="entrada" value={observacoes} maxLength={2000} onChange={(e) => setObservacoes(e.target.value)} />
                </label>
              </div>
            )}

            {erro && <div className="aviso aviso--perigo mt-16">{erro}</div>}

            <div className="acoes acoes--fim mt-24">
              {emAndamento && vf.situacao === 'ENVIADA_AO_ORIENTADOR' && !substituindo && (
                <button className="btn btn--contorno" onClick={() => setSubstituindo(true)}>
                  Substituir arquivo
                </button>
              )}
              {substituindo && (
                <button className="btn btn--fantasma" onClick={() => { setSubstituindo(false); setArquivo(null); setErro('') }}>
                  Cancelar
                </button>
              )}
              {mostrarFormulario && (
                <button className="btn btn--primario" disabled={!arquivo || enviando} onClick={() => setConfirmando(true)}>
                  {enviando ? <span className="spinner spinner--pequeno" /> : <Send size={16} />}
                  Encaminhar para o professor
                </button>
              )}
            </div>
          </section>

          <aside className="card">
            <h2 className="card__titulo">Resultado da banca</h2>
            {/* US21: o aluno recebe só a nota final e a mensagem do orientador */}
            {t.resultado ? (
              <div className="resultado mt-16">
                <div className="resultado__nota">Nota final: {nota(t.resultado.notaFinal)} / 10,0</div>
                <div className="parecer" style={{ width: '100%' }}>
                  <div className="parecer__rotulo">Mensagem do orientador</div>
                  <p className="mt-8 texto-livre">{t.resultado.mensagem}</p>
                </div>
                <p className="texto-pequeno texto-suave">Divulgado em {dataHora(t.resultado.dataDivulgacao)}. Também fica em Revisões e histórico.</p>
              </div>
            ) : (
            <div className="resultado mt-16">
              <StatusBadge status="EM_ANDAMENTO" grande />
              <div className="resultado__nota">Nota final: — / 10,0</div>
              <div className="acoes acoes--coluna" style={{ width: '100%' }}>
                <button className="btn btn--contorno btn--bloco" disabled title="Disponível após a defesa">
                  <Download size={16} /> Baixar ata de defesa
                </button>
                <button className="btn btn--contorno btn--bloco" disabled title="Disponível após a defesa">
                  <Eye size={16} /> Ver parecer final da banca
                </button>
              </div>
              <p className="texto-pequeno texto-suave">O resultado, a nota e a ata ficam disponíveis após a defesa.</p>
            </div>
            )}
          </aside>
        </div>
      </div>

      {confirmando && (
        <Modal
          titulo="Encaminhar versão final?"
          aoFechar={() => setConfirmando(false)}
          rodape={
            <>
              <button className="btn btn--fantasma" onClick={() => setConfirmando(false)}>Voltar</button>
              <button className="btn btn--primario" onClick={enviar}>
                <Send size={16} /> Confirmar envio
              </button>
            </>
          }
        >
          <p>
            O arquivo <strong>{arquivo?.name}</strong> será enviado ao orientador <strong>{t.orientador.nome}</strong>, que fará o encaminhamento à banca avaliadora.
          </p>
          <p className="texto-suave texto-pequeno">Você poderá substituir o arquivo até que ele seja encaminhado à banca.</p>
        </Modal>
      )}
    </Layout>
  )
}
