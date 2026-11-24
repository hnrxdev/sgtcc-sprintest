import { useCallback, useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Bell } from 'lucide-react'
import { api } from '../api.js'
import { useAuth } from '../auth.jsx'
import { dataHora } from '../format.js'

/** Sininho do topo: avisos do fluxo (substitui o grupo de WhatsApp). Atualiza a cada 30 s. */
export default function Notificacoes() {
  const { usuario } = useAuth()
  const navigate = useNavigate()
  const [aberto, setAberto] = useState(false)
  const [dados, setDados] = useState({ naoLidas: 0, itens: [] })
  const caixa = useRef(null)

  const carregar = useCallback(async () => {
    try {
      setDados(await api.get('/notificacoes'))
    } catch {
      // silencioso: o sininho não deve atrapalhar a tela
    }
  }, [])

  useEffect(() => {
    carregar()
    const intervalo = setInterval(carregar, 30000)
    return () => clearInterval(intervalo)
  }, [carregar])

  useEffect(() => {
    if (!aberto) return
    const fora = (e) => caixa.current && !caixa.current.contains(e.target) && setAberto(false)
    const esc = (e) => e.key === 'Escape' && setAberto(false)
    document.addEventListener('mousedown', fora)
    document.addEventListener('keydown', esc)
    return () => {
      document.removeEventListener('mousedown', fora)
      document.removeEventListener('keydown', esc)
    }
  }, [aberto])

  async function abrir(notificacao) {
    if (!notificacao.lida) {
      await api.patch(`/notificacoes/${notificacao.id}/lida`).catch(() => {})
    }
    setAberto(false)
    carregar()
    if (usuario.perfil === 'ORIENTADOR' && notificacao.tccId) navigate(`/professor/tcc/${notificacao.tccId}`)
    else if (usuario.perfil === 'AVALIADOR') navigate('/avaliador')
    else if (usuario.perfil === 'ALUNO') {
      const transferencia = notificacao.tipoEvento === 'ORIENTACAO_TRANSFERIDA'
        || notificacao.mensagem.includes('é o novo orientador do seu TCC.')
      if (transferencia && notificacao.tccId) navigate(`/aluno/historico?tccId=${notificacao.tccId}`)
      else navigate(/banca|versão final/i.test(notificacao.mensagem) ? '/aluno/versao-final' : '/aluno/entregas')
    }
  }

  async function marcarTodas() {
    await api.patch('/notificacoes/lidas').catch(() => {})
    carregar()
  }

  return (
    <div className="notificacoes" ref={caixa}>
      <button
        className="icone-btn"
        onClick={() => {
          setAberto(!aberto)
          if (!aberto) carregar()
        }}
        aria-label={`Notificações${dados.naoLidas ? ` (${dados.naoLidas} não lidas)` : ''}`}
        aria-expanded={aberto}
      >
        <Bell size={20} />
        {dados.naoLidas > 0 && <span className="contador">{dados.naoLidas}</span>}
      </button>

      {aberto && (
        <div className="painel-notificacoes">
          <div className="painel-notificacoes__topo">
            <strong>Notificações</strong>
            {dados.naoLidas > 0 && (
              <button className="btn btn--fantasma btn--pequeno" onClick={marcarTodas}>
                Marcar todas como lidas
              </button>
            )}
          </div>
          <div className="painel-notificacoes__lista">
            {dados.itens.length === 0 ? (
              <p className="vazio texto-pequeno">Nenhuma notificação por enquanto.</p>
            ) : (
              dados.itens.map((n) => (
                <button
                  key={n.id}
                  className={`notificacao ${n.lida ? 'notificacao--lida' : 'notificacao--nova'}`}
                  onClick={() => abrir(n)}
                >
                  <span className="notificacao__ponto" />
                  <span>
                    {n.mensagem}
                    <span className="notificacao__data" style={{ display: 'block' }}>
                      {dataHora(n.dataHora)}
                    </span>
                  </span>
                </button>
              ))
            )}
          </div>
        </div>
      )}
    </div>
  )
}
