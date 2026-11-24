import { useState } from 'react'
import { ArrowRightLeft } from 'lucide-react'
import Modal from '../../components/Modal.jsx'
import { Carregando, ErroCarregamento } from '../../components/Feedback.jsx'
import { api } from '../../api.js'
import { useCarregar } from '../../useCarregar.js'

export default function TransferirOrientacaoModal({ tcc, aoFechar, aoTransferir }) {
  const destinos = useCarregar(`/tccs/${tcc.id}/orientadores-disponiveis`)
  const [destinoId, setDestinoId] = useState('')
  const [motivo, setMotivo] = useState('')
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)
  const destino = destinos.dados?.find((p) => String(p.id) === destinoId)

  async function transferir() {
    setEnviando(true)
    setErro('')
    try {
      await api.post(`/tccs/${tcc.id}/transferencia-orientacao`, {
        novoOrientadorId: destino.id,
        motivo: motivo.trim(),
      })
      aoTransferir(destino)
    } catch (falha) {
      setErro(falha.message)
      setEnviando(false)
    }
  }

  return (
    <Modal
      titulo="Transferir orientação"
      aoFechar={() => !enviando && aoFechar()}
      rodape={
        <>
          <button className="btn btn--fantasma" onClick={aoFechar} disabled={enviando}>Cancelar</button>
          <button className="btn btn--primario" onClick={transferir} disabled={!destino || !motivo.trim() || enviando}>
            {enviando ? <span className="spinner spinner--pequeno" /> : <ArrowRightLeft size={16} />} Confirmar transferência
          </button>
        </>
      }
    >
      <p>Ao confirmar a transferência do TCC de <strong>{tcc.aluno.nome}</strong>, o novo orientador assumirá o acompanhamento e terá acesso ao histórico.</p>
      {destinos.carregando ? <Carregando /> : destinos.erro ? (
        <ErroCarregamento erro={destinos.erro} aoTentarDeNovo={destinos.recarregar} />
      ) : destinos.dados?.length ? (
        <>
          <label className="campo">
            <span className="campo__rotulo">Novo orientador</span>
            <select className="entrada" value={destinoId} onChange={(e) => setDestinoId(e.target.value)} disabled={enviando} required>
              <option value="">Selecione o professor</option>
              {destinos.dados.map((p) => <option key={p.id} value={p.id}>{p.nome} · {p.matricula}</option>)}
            </select>
          </label>
          <label className="campo">
            <span className="campo__rotulo">Motivo da troca</span>
            <textarea className="entrada" value={motivo} maxLength={1000} onChange={(e) => setMotivo(e.target.value)}
              placeholder="O motivo ficará no histórico do TCC" disabled={enviando} required />
          </label>
        </>
      ) : <p className="texto-suave">Nenhum outro orientador disponível.</p>}
      {erro && <div className="aviso aviso--perigo" role="alert">{erro}</div>}
    </Modal>
  )
}
