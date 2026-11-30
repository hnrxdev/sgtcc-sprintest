import { useState } from 'react'
import { Ban, CheckCircle2, PlayCircle, Save } from 'lucide-react'
import Modal from '../../components/Modal.jsx'
import { api } from '../../api.js'

const SITUACOES = [
  { valor: 'EM_ANDAMENTO', titulo: 'Em andamento', icone: PlayCircle, tom: 'info' },
  { valor: 'CONCLUIDO', titulo: 'Concluído', icone: CheckCircle2, tom: 'sucesso' },
  { valor: 'REPROVADO', titulo: 'Reprovado', icone: Ban, tom: 'perigo' },
]

/** Sprint 5 — US01: o professor edita o tema e a situação do TCC. */
export default function EditarTccModal({ tcc, aoFechar, aoSalvar }) {
  const [tema, setTema] = useState(tcc.tema)
  const [situacao, setSituacao] = useState(tcc.situacao)
  const [motivo, setMotivo] = useState('')
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)

  const mudouSituacao = situacao !== tcc.situacao
  const reabrindo = mudouSituacao && situacao === 'EM_ANDAMENTO'
  const exigeMotivo = mudouSituacao && (situacao === 'REPROVADO' || reabrindo)
  const temaBloqueado = tcc.situacao !== 'EM_ANDAMENTO' && !reabrindo
  const concluirSemBanca = situacao === 'CONCLUIDO' && mudouSituacao && tcc.versaoFinal.situacao !== 'ENCAMINHADA_BANCA'
  // Sprint 7: concluir também exige que o orientador e toda a banca tenham encerrado a avaliação
  const concluirSemAvaliacao = situacao === 'CONCLUIDO' && mudouSituacao && !concluirSemBanca && !tcc.avaliacaoBancaConcluida
  const bloqueado = concluirSemBanca || concluirSemAvaliacao
  const mudouAlgo = mudouSituacao || tema.trim() !== tcc.tema
  const valido = tema.trim() && mudouAlgo && (!exigeMotivo || motivo.trim()) && !bloqueado

  async function salvar() {
    setEnviando(true)
    setErro('')
    try {
      const atualizado = await api.put(`/tccs/${tcc.id}`, {
        tema: tema.trim(),
        situacao,
        motivo: motivo.trim() || null,
      })
      aoSalvar(atualizado)
    } catch (falha) {
      setErro(falha.message)
      setEnviando(false)
    }
  }

  return (
    <Modal
      titulo="Editar TCC"
      largura={600}
      aoFechar={() => !enviando && aoFechar()}
      rodape={
        <>
          <button className="btn btn--fantasma" onClick={aoFechar} disabled={enviando}>Cancelar</button>
          <button className="btn btn--primario" onClick={salvar} disabled={!valido || enviando}>
            {enviando ? <span className="spinner spinner--pequeno" /> : <Save size={16} />} Salvar alterações
          </button>
        </>
      }
    >
      <label className="campo">
        <span className="campo__rotulo">Tema</span>
        <textarea className="entrada" style={{ minHeight: 80 }} value={tema} maxLength={300} disabled={temaBloqueado} onChange={(e) => setTema(e.target.value)} />
        {temaBloqueado && <span className="texto-pequeno texto-suave">O tema só pode ser alterado com o TCC em andamento.</span>}
      </label>

      <div>
        <span className="campo__rotulo">Situação</span>
        <div className="opcoes-resultado opcoes-resultado--3 mt-8" role="radiogroup">
          {SITUACOES.map(({ valor, titulo, icone: Icone, tom }) => (
            <button
              key={valor}
              type="button"
              role="radio"
              aria-checked={situacao === valor}
              className={`opcao opcao--${tom} ${situacao === valor ? 'opcao--marcada' : ''}`}
              onClick={() => setSituacao(valor)}
            >
              <Icone size={20} />
              <span className="opcao__titulo">{titulo}</span>
            </button>
          ))}
        </div>
      </div>

      {concluirSemBanca && (
        <div className="aviso aviso--alerta">Só é possível concluir o TCC depois que a versão final for encaminhada à banca.</div>
      )}

      {concluirSemAvaliacao && (
        <div className="aviso aviso--alerta">Só é possível concluir o TCC depois que você e todos os avaliadores da banca encerrarem a avaliação.</div>
      )}

      {mudouSituacao && !bloqueado && (
        <label className="campo">
          <span className="campo__rotulo">
            {situacao === 'REPROVADO' ? 'Motivo da reprovação' : reabrindo ? 'Motivo da reabertura' : 'Observação (opcional)'}
          </span>
          <textarea
            className="entrada"
            style={{ minHeight: 70 }}
            value={motivo}
            maxLength={1000}
            onChange={(e) => setMotivo(e.target.value)}
            placeholder={situacao === 'CONCLUIDO' ? 'Ex.: aprovado pela banca com nota 9,5' : 'Fica registrado no histórico do TCC'}
          />
        </label>
      )}

      {situacao === 'REPROVADO' && mudouSituacao && (
        <p className="texto-pequeno texto-suave">Com o TCC reprovado, o aluno não envia mais entregas e você não solicita novas. Dá para reabrir depois.</p>
      )}

      {erro && <div className="aviso aviso--perigo">{erro}</div>}
    </Modal>
  )
}
