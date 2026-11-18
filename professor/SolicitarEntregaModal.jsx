import { useState } from 'react'
import { ClipboardPlus } from 'lucide-react'
import Modal from '../../components/Modal.jsx'
import { api } from '../../api.js'

function hojeIso() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

/** Sprint 4 — US03: o professor solicita uma entrega ao aluno. */
export default function SolicitarEntregaModal({ tcc, aoFechar, aoSolicitar }) {
  const proximo = String(tcc.entregas.length + 1).padStart(2, '0')
  const [form, setForm] = useState({ titulo: `Entrega ${proximo} - `, descricao: '', prazo: '' })
  const [erros, setErros] = useState({})
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)

  const alterar = (campo) => (e) => setForm({ ...form, [campo]: e.target.value })

  async function solicitar(e) {
    e.preventDefault()
    setEnviando(true)
    setErros({})
    setErro('')
    try {
      const entrega = await api.post(`/tccs/${tcc.id}/entregas`, {
        titulo: form.titulo.trim(),
        descricao: form.descricao.trim() || null,
        prazo: form.prazo || null,
      })
      aoSolicitar(entrega)
    } catch (falha) {
      setErros(falha.campos || {})
      setErro(falha.message)
      setEnviando(false)
    }
  }

  return (
    <Modal
      titulo="Solicitar entrega"
      aoFechar={() => !enviando && aoFechar()}
      rodape={
        <>
          <button className="btn btn--fantasma" onClick={aoFechar} disabled={enviando}>Cancelar</button>
          <button className="btn btn--primario" type="submit" form="form-solicitar" disabled={enviando || !form.titulo.trim() || !form.prazo}>
            {enviando ? <span className="spinner spinner--pequeno" /> : <ClipboardPlus size={16} />} Solicitar entrega
          </button>
        </>
      }
    >
      <p className="texto-suave texto-pequeno">
        A entrega aparece para <strong>{tcc.aluno.nome}</strong> como pendente, e ele é avisado pelo sininho.
      </p>
      <form id="form-solicitar" className="formulario" onSubmit={solicitar} noValidate>
        <label className="campo">
          <span className="campo__rotulo">Título</span>
          <input className={`entrada ${erros.titulo ? 'entrada--erro' : ''}`} value={form.titulo} onChange={alterar('titulo')} maxLength={255} autoFocus />
          {erros.titulo && <span className="campo__erro">{erros.titulo}</span>}
        </label>
        <label className="campo">
          <span className="campo__rotulo">Descrição (o que o aluno deve entregar)</span>
          <textarea className="entrada" value={form.descricao} onChange={alterar('descricao')} maxLength={1000} placeholder="Ex.: Capítulo 3 — metodologia, com o diagrama de classes revisado" />
        </label>
        <label className="campo">
          <span className="campo__rotulo">Prazo</span>
          <input className={`entrada ${erros.prazo ? 'entrada--erro' : ''}`} type="date" min={hojeIso()} value={form.prazo} onChange={alterar('prazo')} />
          {erros.prazo && <span className="campo__erro">{erros.prazo}</span>}
        </label>
        {erro && Object.keys(erros).length === 0 && <div className="aviso aviso--perigo">{erro}</div>}
      </form>
    </Modal>
  )
}
