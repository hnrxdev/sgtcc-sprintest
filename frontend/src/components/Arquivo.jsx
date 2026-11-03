import { useState } from 'react'
import { Download, X } from 'lucide-react'
import { api } from '../api.js'
import { tamanho } from '../format.js'
import { useToast } from './Toast.jsx'

/** Linha com ícone do tipo de arquivo, nome, detalhes e ação (baixar ou remover). */
export default function Arquivo({ nome, detalhe, bytes, urlDownload, aoRemover }) {
  const toast = useToast()
  const [baixando, setBaixando] = useState(false)
  const extensao = (nome?.split('.').pop() || '').toLowerCase()

  async function baixar() {
    setBaixando(true)
    try {
      await api.baixar(urlDownload, nome)
    } catch (e) {
      toast(e.message, 'erro')
    } finally {
      setBaixando(false)
    }
  }

  return (
    <div className="arquivo">
      <div className={`arquivo__icone ${extensao === 'docx' ? 'arquivo__icone--docx' : ''}`}>
        {extensao.toUpperCase() || 'ARQ'}
      </div>
      <div className="arquivo__info">
        <div className="arquivo__nome" title={nome}>{nome}</div>
        <div className="arquivo__meta">{[tamanho(bytes), detalhe].filter(Boolean).join(' · ')}</div>
      </div>
      {urlDownload && (
        <button className="btn btn--contorno btn--pequeno" onClick={baixar} disabled={baixando}>
          <Download size={15} /> Baixar
        </button>
      )}
      {aoRemover && (
        <button className="btn btn--fantasma btn--pequeno" onClick={aoRemover} aria-label="Remover arquivo">
          <X size={16} />
        </button>
      )}
    </div>
  )
}
