import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api, definirAoExpirarSessao, gravarSessao, lerSessao } from './api.js'

const AuthContext = createContext(null)

export const ROTA_INICIAL = {
  ALUNO: '/aluno',
  ORIENTADOR: '/professor',
  AVALIADOR: '/avaliador',
}

export function AuthProvider({ children }) {
  const [usuario, setUsuario] = useState(() => lerSessao())
  const navigate = useNavigate()

  const sair = useCallback(() => {
    gravarSessao(null)
    setUsuario(null)
    navigate('/login', { replace: true })
  }, [navigate])

  useEffect(() => {
    definirAoExpirarSessao(sair)
  }, [sair])

  const entrar = useCallback(async (matricula, senha) => {
    const logado = await api.post('/auth/login', { matricula, senha })
    gravarSessao(logado)
    setUsuario(logado)
    return logado
  }, [])

  const valor = useMemo(() => ({ usuario, entrar, sair }), [usuario, entrar, sair])
  return <AuthContext.Provider value={valor}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}
