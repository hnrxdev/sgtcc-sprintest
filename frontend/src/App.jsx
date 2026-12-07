import { Navigate, Route, Routes } from 'react-router-dom'
import { ROTA_INICIAL, useAuth } from './auth.jsx'
import Login from './pages/Login.jsx'
import Cadastro from './pages/Cadastro.jsx'
import DashboardAluno from './pages/aluno/Dashboard.jsx'
import MinhasEntregas from './pages/aluno/MinhasEntregas.jsx'
import HistoricoAluno from './pages/aluno/Historico.jsx'
import VersaoFinalAluno from './pages/aluno/VersaoFinal.jsx'
import Orientandos from './pages/professor/Orientandos.jsx'
import TccProfessor from './pages/professor/TccProfessor.jsx'
import GerenciarBancas from './pages/professor/GerenciarBancas.jsx'
import Bancas from './pages/avaliador/Bancas.jsx'

/** Só deixa entrar quem está logado e tem o perfil da rota. */
function Protegida({ perfil, children }) {
  const { usuario } = useAuth()
  if (!usuario) return <Navigate to="/login" replace />
  if (usuario.perfil !== perfil) return <Navigate to={ROTA_INICIAL[usuario.perfil]} replace />
  return children
}

export default function App() {
  const { usuario } = useAuth()
  const inicio = usuario ? ROTA_INICIAL[usuario.perfil] : '/login'

  return (
    <Routes>
      <Route path="/login" element={usuario ? <Navigate to={inicio} replace /> : <Login />} />
      <Route path="/cadastro" element={<Cadastro />} />

      <Route path="/aluno" element={<Protegida perfil="ALUNO"><DashboardAluno /></Protegida>} />
      <Route path="/aluno/entregas" element={<Protegida perfil="ALUNO"><MinhasEntregas /></Protegida>} />
      <Route path="/aluno/historico" element={<Protegida perfil="ALUNO"><HistoricoAluno /></Protegida>} />
      <Route path="/aluno/versao-final" element={<Protegida perfil="ALUNO"><VersaoFinalAluno /></Protegida>} />

      <Route path="/professor" element={<Protegida perfil="ORIENTADOR"><Orientandos /></Protegida>} />
      <Route path="/bancas" element={<Protegida perfil="ORIENTADOR"><GerenciarBancas /></Protegida>} />
      <Route path="/professor/tcc/:tccId" element={<Protegida perfil="ORIENTADOR"><TccProfessor /></Protegida>} />

      <Route path="/avaliador" element={<Protegida perfil="AVALIADOR"><Bancas /></Protegida>} />

      <Route path="*" element={<Navigate to={inicio} replace />} />
    </Routes>
  )
}
