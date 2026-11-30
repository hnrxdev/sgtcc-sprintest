import { useState } from 'react'
import { UserPlus } from 'lucide-react'
import Modal from './Modal.jsx'
import { Carregando, ErroCarregamento } from './Feedback.jsx'
import { api } from '../api.js'
import { useCarregar } from '../useCarregar.js'

/** US16 (orientador) e US18 (avaliador que aceitou): convida professores avaliadores para a banca. */
export default function ConvidarBancaModal({ banca, aoFechar, aoConvidar }) {
  const disponiveis = useCarregar(`/tccs/${banca.tccId}/banca/avaliadores-disponiveis`)
  const [marcados, setMarcados] = useState([])
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)

  const alternar = (id) => setMarcados((atual) => (atual.includes(id) ? atual.filter((x) => x !== id) : [...atual, id]))

  async function convidar() {
    setEnviando(true)
    setErro('')
    try {
      const atualizada = await api.post(`/tccs/${banca.tccId}/banca/convites`, { avaliadoresIds: marcados })
      aoConvidar(atualizada, marcados.length)
    } catch (falha) {
      setErro(falha.message)
      setEnviando(false)
    }
  }

  return (
    <Modal
      titulo="Convidar para a banca"
      aoFechar={() => !enviando && aoFechar()}
      rodape={
        <>
          <button className="btn btn--fantasma" onClick={aoFechar} disabled={enviando}>Cancelar</button>
          <button className="btn btn--primario" onClick={convidar} disabled={!marcados.length || enviando}>
            {enviando ? <span className="spinner spinner--pequeno" /> : <UserPlus size={16} />} Enviar convite{marcados.length > 1 ? 's' : ''}
          </button>
        </>
      }
    >
      <p>
        Escolha os professores que vão avaliar o TCC de <strong>{banca.aluno}</strong>. Cada um recebe uma notificação e
        aceita ou recusa o convite.
      </p>
      {disponiveis.carregando ? <Carregando /> : disponiveis.erro ? (
        <ErroCarregamento erro={disponiveis.erro} aoTentarDeNovo={disponiveis.recarregar} />
      ) : disponiveis.dados.length ? (
        <div className="avaliadores">
          {disponiveis.dados.map((a) => (
            <label key={a.id} className={`avaliador ${marcados.includes(a.id) ? 'avaliador--marcado' : ''}`}>
              <input type="checkbox" checked={marcados.includes(a.id)} onChange={() => alternar(a.id)} disabled={enviando} />
              <div>
                <div className="avaliador__nome">{a.nome}</div>
                <div className="avaliador__inst">{a.instituicao} · {a.email}</div>
              </div>
            </label>
          ))}
        </div>
      ) : (
        <p className="texto-suave">Todos os professores avaliadores já foram convidados para esta banca.</p>
      )}
      {erro && <div className="aviso aviso--perigo" role="alert">{erro}</div>}
    </Modal>
  )
}
