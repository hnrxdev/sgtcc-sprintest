import { useEffect } from 'react'
import { X } from 'lucide-react'

export default function Modal({ titulo, aoFechar, children, rodape, largura }) {
  useEffect(() => {
    const aoTeclar = (e) => e.key === 'Escape' && aoFechar()
    document.addEventListener('keydown', aoTeclar)
    return () => document.removeEventListener('keydown', aoTeclar)
  }, [aoFechar])

  return (
    <div className="modal-fundo" onMouseDown={(e) => e.target === e.currentTarget && aoFechar()}>
      <div className="modal" role="dialog" aria-modal="true" aria-label={titulo} style={largura ? { maxWidth: largura } : undefined}>
        <div className="modal__topo">
          <h3 className="card__titulo">{titulo}</h3>
          <button className="btn btn--fantasma btn--pequeno" onClick={aoFechar} aria-label="Fechar">
            <X size={18} />
          </button>
        </div>
        <div className="modal__corpo">{children}</div>
        {rodape && <div className="modal__rodape">{rodape}</div>}
      </div>
    </div>
  )
}
