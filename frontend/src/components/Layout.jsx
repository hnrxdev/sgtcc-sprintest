import { NavLink } from 'react-router-dom'
import { ClipboardList, FileCheck2, GraduationCap, History, Inbox, LayoutDashboard, LogOut, Users } from 'lucide-react'
import { ROTA_INICIAL, useAuth } from '../auth.jsx'
import { iniciais } from '../format.js'
import Notificacoes from './Notificacoes.jsx'

const MENUS = {
  ALUNO: [
    { para: '/aluno', rotulo: 'Dashboard', icone: LayoutDashboard, fim: true },
    { para: '/aluno/entregas', rotulo: 'Minhas entregas', icone: ClipboardList },
    { para: '/aluno/historico', rotulo: 'Revisões e histórico', icone: History },
    { para: '/aluno/versao-final', rotulo: 'Versão final e banca', icone: FileCheck2 },
  ],
  ORIENTADOR: [
    { para: '/professor', rotulo: 'Meus orientandos', icone: Users },
    { para: '/bancas', rotulo: 'Gerenciar bancas', icone: GraduationCap },
  ],
  AVALIADOR: [{ para: '/avaliador', rotulo: 'Bancas', icone: Inbox }],
}

const PERFIL = { ALUNO: 'Aluno', ORIENTADOR: 'Professor orientador', AVALIADOR: 'Professor avaliador' }

export default function Layout({ titulo, acoes, children }) {
  const { usuario, sair } = useAuth()
  const complemento = usuario.curso || usuario.instituicao || usuario.email

  return (
    <div className="app">
      <aside className="sidebar">
        <NavLink to={ROTA_INICIAL[usuario.perfil]} className="sidebar__marca">
          <div className="sidebar__icone">
            <img src="/logo-icone.png" alt="" />
          </div>
          <div>
            <div className="sidebar__nome">
              SG<span>TCC</span>
            </div>
            <div className="sidebar__sub">Sistema de Gestão de TCC</div>
          </div>
        </NavLink>

        <nav className="sidebar__nav" aria-label="Menu principal">
          {MENUS[usuario.perfil].map(({ para, rotulo, icone: Icone, fim }) => (
            <NavLink key={para} to={para} end={fim} className="sidebar__link">
              <Icone size={19} />
              {rotulo}
            </NavLink>
          ))}
        </nav>

        <div className="sidebar__rodape">
          <button className="sidebar__sair" onClick={sair}>
            <LogOut size={17} />
            <span>Sair</span>
          </button>
        </div>
      </aside>

      <div className="principal">
        <header className="topo">
          <h1 className="topo__titulo">
            <span>SGTCC · </span>
            {titulo}
          </h1>
          <div className="topo__direita">
            {acoes}
            <Notificacoes />
            <div className="perfil">
              <div className="avatar" aria-hidden="true">
                {iniciais(usuario.nome)}
              </div>
              <div className="perfil__texto">
                <div className="perfil__nome">{usuario.nome}</div>
                <div className="perfil__info">{PERFIL[usuario.perfil]}</div>
                {complemento && <div className="perfil__info">{complemento}</div>}
              </div>
            </div>
          </div>
        </header>
        <main className="conteudo">{children}</main>
      </div>
    </div>
  )
}
