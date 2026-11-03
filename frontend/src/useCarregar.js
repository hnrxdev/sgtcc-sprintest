import { useCallback, useEffect, useState } from 'react'
import { api } from './api.js'

/** Busca dados da API ao montar a tela; devolve { dados, erro, carregando, recarregar, setDados }. */
export function useCarregar(caminho) {
  const [estado, setEstado] = useState({ dados: null, erro: null, carregando: true })

  const recarregar = useCallback(async () => {
    if (!caminho) return
    setEstado((atual) => ({ ...atual, carregando: true }))
    try {
      const dados = await api.get(caminho)
      setEstado({ dados, erro: null, carregando: false })
    } catch (erro) {
      setEstado({ dados: null, erro, carregando: false })
    }
  }, [caminho])

  useEffect(() => {
    recarregar()
  }, [recarregar])

  const setDados = useCallback((dados) => setEstado((atual) => ({ ...atual, dados })), [])

  return { ...estado, recarregar, setDados }
}
