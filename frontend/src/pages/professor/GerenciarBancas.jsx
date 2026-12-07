import { Link, useSearchParams } from 'react-router-dom'
import { ArrowRight, GraduationCap } from 'lucide-react'
import Layout from '../../components/Layout.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import BancaPainel from '../../components/BancaPainel.jsx'
import { Carregando, ErroCarregamento, Vazio } from '../../components/Feedback.jsx'
import { useCarregar } from '../../useCarregar.js'
import { EncaminharBanca } from './TccProfessor.jsx'

function BancaDoTcc({ tccId }) {
  const banca = useCarregar(`/tccs/${tccId}/banca`)
  if (banca.erro) return <ErroCarregamento erro={banca.erro} aoTentarDeNovo={banca.recarregar} />
  if (!banca.dados) return <Carregando />

  const b = banca.dados
  return (
    <section className="card formulario">
      <div className="linha linha--entre">
        <div style={{ flex: 1, minWidth: 220 }}>
          <div className="orientando__tema">{b.tema}</div>
          <div className="texto-pequeno texto-suave mt-8">Aluno: <strong>{b.aluno}</strong> · {b.curso}</div>
        </div>
        <StatusBadge status={b.situacaoVersaoFinal} />
        {b.situacaoTcc !== 'EM_ANDAMENTO' && <StatusBadge status={b.situacaoTcc} />}
        <Link to={`/professor/tcc/${b.tccId}`} className="btn btn--fantasma btn--pequeno">Abrir TCC <ArrowRight size={15} /></Link>
      </div>
      <hr className="divisor" style={{ margin: '4px 0' }} />
      <BancaPainel banca={b} aoAtualizar={banca.setDados} />
      {b.situacaoTcc === 'EM_ANDAMENTO' && b.situacaoVersaoFinal === 'ENVIADA_AO_ORIENTADOR' && (
        <EncaminharBanca tcc={{ id: b.tccId, aluno: { nome: b.aluno } }} banca={b} aoEncaminhar={banca.recarregar} />
      )}
    </section>
  )
}

/** US16 — opção do menu lateral: o orientador escolhe um TCC e gerencia a banca dele. */
export default function GerenciarBancas() {
  const orientandos = useCarregar('/orientandos')
  const [busca, setBusca] = useSearchParams()
  const tccId = busca.get('tccId') ?? ''

  if (orientandos.erro) return <Layout titulo="Gerenciar bancas"><ErroCarregamento erro={orientandos.erro} aoTentarDeNovo={orientandos.recarregar} /></Layout>
  if (!orientandos.dados) return <Layout titulo="Gerenciar bancas"><Carregando /></Layout>

  const selecionado = orientandos.dados.find((t) => String(t.id) === tccId)
  return (
    <Layout titulo="Gerenciar bancas">
      <div className="coluna">
        <section className="card">
          <label className="campo">
            <span className="campo__rotulo">TCC sob sua orientação</span>
            <select className="entrada" value={selecionado ? tccId : ''} onChange={(e) => setBusca(e.target.value ? { tccId: e.target.value } : {})}>
              <option value="">Selecione um TCC</option>
              {orientandos.dados.map((t) => <option key={t.id} value={t.id}>{t.aluno.nome} · {t.tema}</option>)}
            </select>
          </label>
        </section>
        {selecionado ? <BancaDoTcc key={tccId} tccId={tccId} /> : (
          <div className="card">
            <Vazio icone={GraduationCap} titulo="Escolha um TCC">
              Aqui você convida avaliadores, agenda a apresentação, acompanha as avaliações e divulga o resultado.
            </Vazio>
          </div>
        )}
      </div>
    </Layout>
  )
}
