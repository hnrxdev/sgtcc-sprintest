import { createContext, useCallback, useContext, useState } from 'react'
import { AlertCircle, CheckCircle2 } from 'lucide-react'

const ToastContext = createContext(() => {})

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])

  const mostrar = useCallback((mensagem, tipo = 'sucesso') => {
    const id = Math.random().toString(36).slice(2)
    setToasts((atuais) => [...atuais, { id, mensagem, tipo }])
    setTimeout(() => setToasts((atuais) => atuais.filter((t) => t.id !== id)), 4500)
  }, [])

  return (
    <ToastContext.Provider value={mostrar}>
      {children}
      <div className="toasts" role="status" aria-live="polite">
        {toasts.map((t) => (
          <div key={t.id} className={`toast ${t.tipo === 'erro' ? 'toast--erro' : ''}`}>
            {t.tipo === 'erro' ? <AlertCircle size={18} /> : <CheckCircle2 size={18} />}
            <span>{t.mensagem}</span>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}

export function useToast() {
  return useContext(ToastContext)
}
