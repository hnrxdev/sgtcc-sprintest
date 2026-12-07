import { useState } from 'react'
import { Check, GraduationCap, Inbox, Mail, X } from 'lucide-react'
import Layout from '../../components/Layout.jsx'
import Arquivo from '../../components/Arquivo.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import BancaPainel from '../../components/BancaPainel.jsx'
import Modal from '../../components/Modal.jsx'
import { Carregando, ErroCarregamento, Vazio } from '../../components/Feedback.jsx'
import { useToast } from '../../components/Toast.jsx'
import { useCarregar } from '../../useCarregar.js'
import { api } from '../../api.js'
import { dataHora } from '../../format.js'

function DadosDoTcc({ banca }) {
  return (
    <div>
      <div className="orientando__tema">{banca.tema}</div>
      <div className="texto-pequeno texto-suave mt-8">
        Aluno: <strong>{banca.aluno}</strong> · {banca.curso}
        <br />
        Orientador: {banca.orientador}
      </div>
    </div>
  )
}

/** US17 — o avaliador aceita ou recusa o convite para a banca. */
function Convite({ banca, aoResponder }) {
  const toast = useToast()
  const [enviando, setEnviando] = useState(false)
  const [recusando, setRecusando] = useState(false)
  const [motivo, setMotivo] = useState('')
  const convite = banca.meuConvite

  async function responder(aceitar) {
    setEnviando(true)
    try {
      const atualizada = await api.post(`/convites-banca/${convite.id}/resposta`, { aceitar, motivo: aceitar ? null : motivo.trim() })
      setRecusando(false)
      aoResponder(atualizada)
      toast(aceitar ? 'Convite aceito. Você agora faz parte da banca.' : 'Convite recusado. O orientador foi avisado.')
    } catch (falha) {
      toast(falha.message, 'erro')
      setEnviando(false)
    }
  }

  return (
    <section className="card formulario">
      <div className="linha linha--entre">
        <StatusBadge status="PENDENTE" />
        <span className="texto-pequeno texto-suave">Convite de {convite.convidadoPor} em {dataHora(convite.dataConvite)}</span>
      </div>
      <DadosDoTcc banca={banca} />
      <p className="texto-pequeno">
        Você foi convidado(a) para compor a banca deste TCC. Ao aceitar, você poderá avaliar a versão final e convidar outros professores.
      </p>
      <div className="convite-card__acoes">
        <button className="btn btn--sucesso btn--pequeno" onClick={() => responder(true)} disabled={enviando}>
          <Check size={15} /> Aceitar convite
        </button>
        <button className="btn btn--perigo btn--pequeno" onClick={() => setRecusando(true)} disabled={enviando}>
          <X size={15} /> Recusar
        </button>
      </div>

      {recusando && (
        <Modal
          titulo="Recusar o convite?"
          aoFechar={() => !enviando && setRecusando(false)}
          rodape={
            <>
              <button className="btn btn--fantasma" onClick={() => setRecusando(false)} disabled={enviando}>Voltar</button>
              <button className="btn btn--perigo" onClick={() => responder(false)} disabled={!motivo.trim() || enviando}>Recusar convite</button>
            </>
          }
        >
          <p>O orientador <strong>{banca.orientador}</strong> será avisado de que você não pode participar da banca de <strong>{banca.aluno}</strong>.</p>
          <label className="campo">
            <span className="campo__rotulo">Motivo da recusa (obrigatório)</span>
            <textarea className="entrada" value={motivo} maxLength={1000} onChange={(e) => setMotivo(e.target.value)}
              placeholder="O orientador e quem convidou você vão ler o motivo" disabled={enviando} required />
          </label>
        </Modal>
      )}
    </section>
  )
}

/** Banca de que o avaliador participa: versão final, membros, convites (US18) e avaliação (US19 e US20). */
function MinhaBanca({ banca, aoAtualizar }) {
  const encaminhada = banca.situacaoVersaoFinal === 'ENCAMINHADA_BANCA'
  return (
    <section className="card formulario">
      <div className="linha linha--entre">
        <StatusBadge status={banca.situacaoVersaoFinal} />
        {banca.situacaoTcc !== 'EM_ANDAMENTO' && <StatusBadge status={banca.situacaoTcc} />}
      </div>
      <DadosDoTcc banca={banca} />
      {encaminhada && banca.nomeArquivo ? (
        <>
          <Arquivo nome={banca.nomeArquivo} detalhe={`versão final · recebida em ${dataHora(banca.dataEncaminhamento)}`}
            urlDownload={`/tccs/${banca.tccId}/versao-final/arquivo`} />
          {banca.observacoesOrientador && (
            <div className="parecer">
              <div className="parecer__rotulo">Observações do orientador</div>
              <p className="mt-8">{banca.observacoesOrientador}</p>
            </div>
          )}
        </>
      ) : (
        <div className="aviso aviso--info">
          <Mail size={18} />
          <span>O orientador ainda não encaminhou a versão final. Você será notificado quando ela chegar.</span>
        </div>
      )}
      <hr className="divisor" style={{ margin: '4px 0' }} />
      <BancaPainel banca={banca} aoAtualizar={aoAtualizar} />
    </section>
  )
}

/** Sprint 7 — tela do professor avaliador: convites (US17) e bancas de que participa (US18 a US20). */
export default function Bancas() {
  const lista = useCarregar('/minhas-bancas')

  function substituir(atualizada) {
    lista.setDados(lista.dados.map((b) => (b.tccId === atualizada.tccId ? atualizada : b)))
  }

  // depois de recusar, o convite sai da lista
  function aoResponder(atualizada) {
    if (atualizada.meuConvite?.situacao === 'RECUSADO') lista.setDados(lista.dados.filter((b) => b.tccId !== atualizada.tccId))
    else substituir(atualizada)
  }

  if (lista.carregando && !lista.dados) return <Layout titulo="Bancas"><Carregando /></Layout>
  if (lista.erro) return <Layout titulo="Bancas"><ErroCarregamento erro={lista.erro} aoTentarDeNovo={lista.recarregar} /></Layout>

  const convites = lista.dados.filter((b) => b.meuPapel === 'CONVIDADO' && b.situacaoTcc === 'EM_ANDAMENTO')
  const bancas = lista.dados.filter((b) => b.meuPapel === 'MEMBRO')

  return (
    <Layout titulo="Bancas">
      <div className="coluna">
        <div>
          <h2 className="card__titulo" style={{ marginBottom: 14 }}>Convites pendentes {convites.length > 0 && `(${convites.length})`}</h2>
          {convites.length ? (
            <div className="orientandos">
              {convites.map((b) => <Convite key={b.tccId} banca={b} aoResponder={aoResponder} />)}
            </div>
          ) : (
            <div className="card"><Vazio icone={Mail} titulo="Nenhum convite pendente">Quando alguém convidar você para uma banca, o convite aparece aqui.</Vazio></div>
          )}
        </div>

        <div>
          <h2 className="card__titulo linha" style={{ marginBottom: 14 }}><GraduationCap size={19} /> Minhas bancas</h2>
          {bancas.length ? (
            <div className="orientandos">
              {bancas.map((b) => <MinhaBanca key={b.tccId} banca={b} aoAtualizar={substituir} />)}
            </div>
          ) : (
            <div className="card"><Vazio icone={Inbox} titulo="Você ainda não participa de nenhuma banca">Aceite um convite para avaliar o TCC.</Vazio></div>
          )}
        </div>
      </div>
    </Layout>
  )
}
