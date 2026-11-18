import { useState } from 'react'
import { GraduationCap } from 'lucide-react'
import Modal from '../../components/Modal.jsx'
import { Carregando } from '../../components/Feedback.jsx'
import { useCarregar } from '../../useCarregar.js'
import { api } from '../../api.js'

function hojeIso() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

/** Sprint 5 — US01: o professor cadastra o TCC de um aluno e passa a ser o orientador dele. */
export default function CadastrarTccModal({ aoFechar, aoCadastrar }) {
  const alunos = useCarregar('/alunos-sem-tcc')
  const [form, setForm] = useState({ alunoId: '', tema: '', dataInicio: hojeIso() })
  const [erros, setErros] = useState({})
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)

  const alterar = (campo) => (e) => setForm({ ...form, [campo]: e.target.value })
  const valido = form.alunoId && form.tema.trim() && form.dataInicio

  async function cadastrar(e) {
    e.preventDefault()
    setEnviando(true)
    setErros({})
    setErro('')
    try {
      const tcc = await api.post('/tccs', {
        alunoId: Number(form.alunoId),
        tema: form.tema.trim(),
        dataInicio: form.dataInicio,
      })
      aoCadastrar(tcc)
    } catch (falha) {
      setErros(falha.campos || {})
      setErro(falha.message)
      setEnviando(false)
    }
  }

  return (
    <Modal
      titulo="Cadastrar TCC"
      aoFechar={() => !enviando && aoFechar()}
      rodape={
        <>
          <button className="btn btn--fantasma" onClick={aoFechar} disabled={enviando}>Cancelar</button>
          <button className="btn btn--primario" type="submit" form="form-cadastrar-tcc" disabled={!valido || enviando}>
            {enviando ? <span className="spinner spinner--pequeno" /> : <GraduationCap size={16} />} Cadastrar TCC
          </button>
        </>
      }
    >
      <p className="texto-suave texto-pequeno">Você será o orientador do TCC. O aluno é avisado pelo sininho.</p>
      {alunos.carregando ? (
        <Carregando texto="Carregando alunos..." />
      ) : (
        <form id="form-cadastrar-tcc" className="formulario" onSubmit={cadastrar} noValidate>
          <label className="campo">
            <span className="campo__rotulo">Aluno</span>
            <select className={`entrada ${erros.alunoId ? 'entrada--erro' : ''}`} value={form.alunoId} onChange={alterar('alunoId')} autoFocus>
              <option value="">Selecione o aluno</option>
              {(alunos.dados ?? []).map((a) => (
                <option key={a.id} value={a.id}>
                  {a.nome} — {a.matricula}
                </option>
              ))}
            </select>
            {alunos.dados?.length === 0 && (
              <span className="texto-pequeno texto-suave">Todos os alunos cadastrados já têm um TCC em andamento.</span>
            )}
            {erros.alunoId && <span className="campo__erro">{erros.alunoId}</span>}
          </label>
          <label className="campo">
            <span className="campo__rotulo">Tema</span>
            <textarea
              className={`entrada ${erros.tema ? 'entrada--erro' : ''}`}
              style={{ minHeight: 80 }}
              value={form.tema}
              maxLength={300}
              onChange={alterar('tema')}
              placeholder="Ex.: Sistema web para gerenciamento de TCC"
            />
            {erros.tema && <span className="campo__erro">{erros.tema}</span>}
          </label>
          <label className="campo">
            <span className="campo__rotulo">Data de início</span>
            <input className="entrada" type="date" max={hojeIso()} value={form.dataInicio} onChange={alterar('dataInicio')} />
          </label>
          {erro && Object.keys(erros).length === 0 && <div className="aviso aviso--perigo">{erro}</div>}
        </form>
      )}
    </Modal>
  )
}
