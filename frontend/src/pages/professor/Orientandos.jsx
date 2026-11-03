import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { Search, Users } from 'lucide-react'
import Layout from '../../components/Layout.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import { Carregando, ErroCarregamento, Vazio } from '../../components/Feedback.jsx'
import { useCarregar } from '../../useCarregar.js'
import { data, iniciais } from '../../format.js'

export default function Orientandos() {
  const lista = useCarregar('/orientandos')
  const [busca, setBusca] = useState('')

  const filtrados = useMemo(() => {
    const termo = busca.trim().toLowerCase()
    const itens = lista.dados ?? []
    if (!termo) return itens
    return itens.filter((t) => `${t.aluno.nome} ${t.aluno.matricula} ${t.tema}`.toLowerCase().includes(termo))
  }, [lista.dados, busca])

  if (lista.carregando && !lista.dados) return <Layout titulo="Meus orientandos"><Carregando /></Layout>
  if (lista.erro) return <Layout titulo="Meus orientandos"><ErroCarregamento erro={lista.erro} aoTentarDeNovo={lista.recarregar} /></Layout>

  const itens = lista.dados
  const aguardandoRevisao = itens.reduce((soma, t) => soma + t.entregasAguardandoRevisao, 0)
  const paraEncaminhar = itens.filter((t) => t.situacaoVersaoFinal === 'ENVIADA_AO_ORIENTADOR').length
  const naBanca = itens.filter((t) => t.situacaoVersaoFinal === 'ENCAMINHADA_BANCA').length

  return (
    <Layout titulo="Meus orientandos">
      <div className="metricas">
        <div className="metrica"><div className="metrica__valor">{itens.length}</div><div className="metrica__rotulo">Orientandos</div></div>
        <div className="metrica"><div className="metrica__valor">{aguardandoRevisao}</div><div className="metrica__rotulo">Entregas aguardando revisão</div></div>
        <div className="metrica"><div className="metrica__valor">{paraEncaminhar}</div><div className="metrica__rotulo">Versões finais para encaminhar</div></div>
        <div className="metrica"><div className="metrica__valor">{naBanca}</div><div className="metrica__rotulo">Encaminhados à banca</div></div>
      </div>

      <div className="linha linha--entre" style={{ marginBottom: 18 }}>
        <h2 className="card__titulo">Trabalhos sob sua orientação</h2>
        <label className="linha" style={{ position: 'relative', flex: '0 1 320px' }}>
          <Search size={17} style={{ position: 'absolute', left: 14, color: 'var(--subtle)' }} />
          <input
            className="entrada"
            style={{ paddingLeft: 40, height: 42 }}
            placeholder="Buscar por aluno, matrícula ou tema"
            value={busca}
            onChange={(e) => setBusca(e.target.value)}
            aria-label="Buscar orientando"
          />
        </label>
      </div>

      {filtrados.length === 0 ? (
        <div className="card"><Vazio icone={Users} titulo="Nenhum orientando encontrado" /></div>
      ) : (
        <div className="orientandos">
          {filtrados.map((t) => {
            const pct = t.totalEntregas ? Math.round((t.entregasConcluidas / t.totalEntregas) * 100) : 0
            return (
              <Link key={t.id} to={`/professor/tcc/${t.id}`} className="card orientando">
                <div className="orientando__topo">
                  <div className="avatar">{iniciais(t.aluno.nome)}</div>
                  <div>
                    <div className="orientando__nome">{t.aluno.nome}</div>
                    <div className="orientando__matricula" title={t.aluno.curso}>{t.aluno.matricula} · {t.aluno.curso}</div>
                  </div>
                </div>
                <div className="orientando__tema">{t.tema}</div>
                <div>
                  <div className="linha linha--entre texto-pequeno texto-suave" style={{ marginBottom: 6 }}>
                    <span>Entregas concluídas</span>
                    <span>{t.entregasConcluidas} de {t.totalEntregas}</span>
                  </div>
                  <div className="progresso"><div className="progresso__barra" style={{ width: `${pct}%` }} /></div>
                </div>
                <div className="orientando__rodape">
                  <StatusBadge status={t.situacao} />
                  {t.entregasAguardandoRevisao > 0 && (
                    <span className="etiqueta etiqueta--destaque">{t.entregasAguardandoRevisao} aguardando revisão</span>
                  )}
                  {t.proximaEntrega && <span className="etiqueta">Próxima: {t.proximaEntrega} · {data(t.proximoPrazo)}</span>}
                  <span className="etiqueta">Versão final: <StatusBadge status={t.situacaoVersaoFinal} /></span>
                </div>
              </Link>
            )
          })}
        </div>
      )}
    </Layout>
  )
}
