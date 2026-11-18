import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { AlertCircle, GraduationCap, Plus, Search, Users } from 'lucide-react'
import Layout from '../../components/Layout.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import { Carregando, ErroCarregamento, Vazio } from '../../components/Feedback.jsx'
import { useToast } from '../../components/Toast.jsx'
import { useCarregar } from '../../useCarregar.js'
import { data, iniciais } from '../../format.js'
import CadastrarTccModal from './CadastrarTccModal.jsx'

/** Filtros da US02. "Com pendências" = algo esperando uma ação do orientador. */
const FILTROS = [
  { id: 'todos', rotulo: 'Todos', aceita: () => true },
  { id: 'pendencias', rotulo: 'Com pendências', aceita: (t) => t.comPendencias },
  { id: 'EM_ANDAMENTO', rotulo: 'Em andamento', aceita: (t) => t.situacao === 'EM_ANDAMENTO' },
  { id: 'CONCLUIDO', rotulo: 'Concluídos', aceita: (t) => t.situacao === 'CONCLUIDO' },
  { id: 'REPROVADO', rotulo: 'Reprovados', aceita: (t) => t.situacao === 'REPROVADO' },
]

/** Pendências primeiro, depois os em andamento, depois o resto; em cada grupo, por nome. */
function ordenar(a, b) {
  const peso = (t) => (t.comPendencias ? 0 : t.situacao === 'EM_ANDAMENTO' ? 1 : 2)
  return peso(a) - peso(b) || a.aluno.nome.localeCompare(b.aluno.nome)
}

/** Sprint 5 — US02: o professor visualiza seus orientandos, com filtros e destaque de pendências. */
export default function Orientandos() {
  const toast = useToast()
  const lista = useCarregar('/orientandos')
  const [busca, setBusca] = useState('')
  const [filtro, setFiltro] = useState('todos')
  const [cadastrando, setCadastrando] = useState(false)

  const itens = lista.dados ?? []

  const filtrados = useMemo(() => {
    const termo = busca.trim().toLowerCase()
    const regra = FILTROS.find((f) => f.id === filtro).aceita
    return itens
      .filter(regra)
      .filter((t) => !termo || `${t.aluno.nome} ${t.aluno.matricula} ${t.tema}`.toLowerCase().includes(termo))
      .sort(ordenar)
  }, [itens, busca, filtro])

  function aoCadastrar(tcc) {
    setCadastrando(false)
    setFiltro('todos')
    lista.recarregar()
    toast(`TCC de ${tcc.aluno.nome} cadastrado. O aluno foi notificado.`)
  }

  const botaoCadastrar = (
    <button className="btn btn--primario" onClick={() => setCadastrando(true)}>
      <Plus size={17} /> Cadastrar TCC
    </button>
  )

  if (lista.carregando && !lista.dados) return <Layout titulo="Meus orientandos"><Carregando /></Layout>
  if (lista.erro) return <Layout titulo="Meus orientandos"><ErroCarregamento erro={lista.erro} aoTentarDeNovo={lista.recarregar} /></Layout>

  const emAndamento = itens.filter((t) => t.situacao === 'EM_ANDAMENTO')
  const aguardandoRevisao = emAndamento.reduce((soma, t) => soma + t.entregasAguardandoRevisao, 0)
  const paraEncaminhar = emAndamento.filter((t) => t.situacaoVersaoFinal === 'ENVIADA_AO_ORIENTADOR').length
  const atrasadas = emAndamento.reduce((soma, t) => soma + t.entregasAtrasadas, 0)

  return (
    <Layout titulo="Meus orientandos">
      <div className="metricas">
        <div className="metrica"><div className="metrica__valor">{emAndamento.length}</div><div className="metrica__rotulo">TCCs em andamento</div></div>
        <div className="metrica"><div className="metrica__valor">{aguardandoRevisao}</div><div className="metrica__rotulo">Entregas aguardando revisão</div></div>
        <div className="metrica"><div className="metrica__valor">{paraEncaminhar}</div><div className="metrica__rotulo">Versões finais para encaminhar</div></div>
        <div className="metrica"><div className="metrica__valor">{atrasadas}</div><div className="metrica__rotulo">Entregas atrasadas</div></div>
      </div>

      <div className="linha linha--entre" style={{ marginBottom: 14 }}>
        <h2 className="card__titulo">Trabalhos sob sua orientação</h2>
        <div className="linha orientandos-acoes" style={{ flexWrap: 'nowrap', flex: '0 1 auto' }}>
          <label className="linha" style={{ position: 'relative', width: 300, maxWidth: '100%' }}>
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
          {botaoCadastrar}
        </div>
      </div>

      <div className="filtros" role="tablist" aria-label="Filtrar orientandos">
        {FILTROS.map((f) => {
          const quantidade = itens.filter(f.aceita).length
          return (
            <button
              key={f.id}
              role="tab"
              aria-selected={filtro === f.id}
              className={`chip ${filtro === f.id ? 'chip--ativo' : ''}`}
              onClick={() => setFiltro(f.id)}
            >
              {f.rotulo} <span className="chip__contagem">{quantidade}</span>
            </button>
          )
        })}
      </div>

      {itens.length === 0 ? (
        <div className="card">
          <Vazio icone={GraduationCap} titulo="Você ainda não orienta nenhum TCC">
            Cadastre o TCC de um aluno para começar.
            <span className="mt-16" style={{ display: 'block' }}>{botaoCadastrar}</span>
          </Vazio>
        </div>
      ) : filtrados.length === 0 ? (
        <div className="card"><Vazio icone={Users} titulo="Nenhum orientando neste filtro" /></div>
      ) : (
        <div className="orientandos">
          {filtrados.map((t) => {
            const pct = t.totalEntregas ? Math.round((t.entregasConcluidas / t.totalEntregas) * 100) : 0
            const encerrado = t.situacao !== 'EM_ANDAMENTO'
            return (
              <Link
                key={t.id}
                to={`/professor/tcc/${t.id}`}
                className={`card orientando ${t.comPendencias ? 'orientando--pendente' : ''} ${encerrado ? 'orientando--encerrado' : ''}`}
              >
                {t.comPendencias && (
                  <span className="orientando__alerta"><AlertCircle size={14} /> Precisa da sua ação</span>
                )}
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
                  {!encerrado && t.situacaoVersaoFinal === 'ENVIADA_AO_ORIENTADOR' && (
                    <span className="etiqueta etiqueta--destaque">Versão final para encaminhar</span>
                  )}
                  {!encerrado && t.entregasAtrasadas > 0 && (
                    <span className="etiqueta etiqueta--perigo">{t.entregasAtrasadas} atrasada(s)</span>
                  )}
                  {!encerrado && t.proximaEntrega && <span className="etiqueta">Próxima: {t.proximaEntrega} · {data(t.proximoPrazo)}</span>}
                  {t.situacaoVersaoFinal === 'ENCAMINHADA_BANCA' && <span className="etiqueta">Na banca</span>}
                  <span className="etiqueta">Início {data(t.dataInicio)}</span>
                </div>
              </Link>
            )
          })}
        </div>
      )}

      {cadastrando && <CadastrarTccModal aoFechar={() => setCadastrando(false)} aoCadastrar={aoCadastrar} />}
    </Layout>
  )
}
