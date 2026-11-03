import { useRef, useState } from 'react'
import { UploadCloud } from 'lucide-react'
import Arquivo from './Arquivo.jsx'

/**
 * Área "arraste e solte" + botão "Escolha um arquivo local" do protótipo.
 * Valida a extensão e o tamanho antes de enviar ao servidor.
 */
export default function SeletorArquivo({ arquivo, aoSelecionar, extensoes = ['pdf', 'docx'], limiteMb = 20, aoErro }) {
  const entrada = useRef(null)
  const [arrastando, setArrastando] = useState(false)
  const aceitos = extensoes.map((e) => `.${e}`).join(',')
  const rotulo = extensoes.map((e) => e.toUpperCase()).join(' ou ')

  function escolher(lista) {
    const selecionado = lista?.[0]
    if (!selecionado) return
    const extensao = selecionado.name.split('.').pop().toLowerCase()
    if (!extensoes.includes(extensao)) {
      aoErro?.(`Formato não permitido. Envie um arquivo ${rotulo}.`)
      return
    }
    if (selecionado.size > limiteMb * 1024 * 1024) {
      aoErro?.(`O arquivo excede o tamanho máximo de ${limiteMb} MB.`)
      return
    }
    aoSelecionar(selecionado)
  }

  if (arquivo) {
    return <Arquivo nome={arquivo.name} bytes={arquivo.size} detalhe="pronto para enviar" aoRemover={() => aoSelecionar(null)} />
  }

  return (
    <div>
      <div
        className={`dropzone ${arrastando ? 'dropzone--ativa' : ''}`}
        role="button"
        tabIndex={0}
        onClick={() => entrada.current?.click()}
        onKeyDown={(e) => (e.key === 'Enter' || e.key === ' ') && entrada.current?.click()}
        onDragOver={(e) => {
          e.preventDefault()
          setArrastando(true)
        }}
        onDragLeave={() => setArrastando(false)}
        onDrop={(e) => {
          e.preventDefault()
          setArrastando(false)
          escolher(e.dataTransfer.files)
        }}
      >
        <UploadCloud size={44} className="dropzone__icone" />
        <p className="dropzone__texto">Arraste e solte o arquivo aqui</p>
        <p className="dropzone__dica">{rotulo} · até {limiteMb} MB</p>
      </div>
      <button type="button" className="btn btn--contorno btn--bloco mt-8" onClick={() => entrada.current?.click()}>
        Escolha um arquivo local
      </button>
      <input
        ref={entrada}
        type="file"
        accept={aceitos}
        className="sr-only"
        data-testid="entrada-arquivo"
        onChange={(e) => {
          escolher(e.target.files)
          e.target.value = ''
        }}
      />
    </div>
  )
}
