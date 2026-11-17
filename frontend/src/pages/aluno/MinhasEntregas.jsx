import { useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { AlertTriangle, Info, MousePointerClick, Save, Send } from 'lucide-react'
import Layout from '../../components/Layout.jsx'
import TabelaEntregas from '../../components/TabelaEntregas.jsx'
import DetalheEntregaModal from '../../components/DetalheEntrega.jsx'
import SeletorArquivo from '../../components/SeletorArquivo.jsx'
import Arquivo from '../../components/Arquivo.jsx'
import { AvisoTccEncerrado } from '../../components/CabecalhoTcc.jsx'
import StatusBadge from '../../components/StatusBadge.jsx'
import { Carregando, ErroCarregamento, Vazio } from '../../components/Feedback.jsx'
import { useToast } from '../../components/Toast.jsx'
import { useCarregar } from '../../useCarregar.js'
import { api } from '../../api.js'
import { data, dataHora } from '../../format.js'

/**
 * US05 — Aluno realizar uma entrega.
 * À esquerda, a tabela de entregas; à direita, o painel "Nova entrega" do protótipo.
 */
export default function MinhasEntregas() {
  const toast = useToast()
  const [parametros, setParametros] = useSearchParams()
  const tcc = useCarregar('/meu-tcc')
  const [selecionadaId, setSelecionadaId] = useState(null)
  const [arquivo, setArquivo] = useState(null)
  const [observacoes, setObservacoes] = useState('')
  const [enviando, setEnviando] = useState(null) // 'RASCUNHO' | 'REVISAO'
  const [erro, setErro] = useState('')
  const [detalhe, setDetalhe] = useState(null)

  const entregas = useMemo(() => tcc.dados?.entregas ?? [], [tcc.dados])
  const selecionada = entregas.find((e) => e.id === selecionadaId)

  // Seleciona a entrega vinda do dashboard (?entrega=) ou a primeira que aceita envio.
  useEffect(() => {
    if (!entregas.length || selecionadaId || tcc.dados?.situacao !== 'EM_ANDAMENTO') return
    const pedida = Number(parametros.get('entrega'))
    const alvo = entregas.find((e) => e.id === pedida) || entregas.find((e) => e.situacao === 'CORRECAO_SOLICITADA') || entregas.find((e) => e.situacao === 'PENDENTE')
    if (alvo) setSelecionadaId(alvo.id)
  }, [entregas, parametros, selecionadaId, tcc.dados])

  function selecionar(entrega) {
    setSelecionadaId(entrega.id)
    setArquivo(null)
    setObservacoes('')
    setErro('')
    setParametros({}, { replace: true })
  }

  function cancelar() {
    setArquivo(null)
    setObservacoes('')
    setErro('')
  }

  async function enviar(acao) {
    setErro('')
    setEnviando(acao)
    try {
      const atualizada = await api.enviarArquivo(`/entregas/${selecionada.id}/envios`, {
        arquivo,
        observacoes: observacoes.trim(),
        acao,
      })
      tcc.setDados({ ...tcc.dados, entregas: entregas.map((e) => (e.id === atualizada.id ? atualizada : e)) })
      setArquivo(null)
      setObservacoes('')
      toast(acao === 'RASCUNHO' ? 'Rascunho salvo. Ele ainda não foi enviado ao orientador.' : 'Entrega enviada para revisão. Seu orientador foi notificado.')
    } catch (falha) {
      setErro(falha.message)
    } finally {
      setEnviando(null)
    }
  }

  if (tcc.carregando && !tcc.dados) return <Layout titulo="Minhas entregas"><Carregando /></Layout>
  if (tcc.erro) return <Layout titulo="Minhas entregas"><ErroCarregamento erro={tcc.erro} aoTentarDeNovo={tcc.recarregar} /></Layout>

  const tccEncerrado = tcc.dados.situacao !== 'EM_ANDAMENTO' // Sprint 5: TCC concluído ou cancelado
  const podeEnviar = !tccEncerrado && selecionada && ['PENDENTE', 'CORRECAO_SOLICITADA'].includes(selecionada.situacao)
  const ultimaCorrecao = selecionada?.situacao === 'CORRECAO_SOLICITADA' ? selecionada.envios[selecionada.envios.length - 1]?.revisao : null

  return (
    <Layout titulo="Minhas entregas">
      <div className="grade grade--lateral">
        <section className="card card--sem-padding">
          <div className="card__cabecalho">
            <div>
              <h2 className="card__titulo">Minhas entregas e situação</h2>
              <p className="card__subtitulo">Clique em “Enviar” ou “Reenviar” para anexar o arquivo no painel ao lado.</p>
            </div>
          </div>
          {entregas.length ? (
            <TabelaEntregas entregas={entregas} selecionadaId={selecionadaId} aoEnviar={selecionar} aoVerDetalhes={setDetalhe} somenteLeitura={tccEncerrado} />
          ) : (
            <Vazio titulo="Nenhuma entrega solicitada ainda">Quando o orientador solicitar uma entrega, ela aparecerá aqui.</Vazio>
          )}
        </section>

        <aside className="card" aria-label="Nova entrega">
          <h2 className="card__titulo">Nova entrega</h2>

          {tccEncerrado && <AvisoTccEncerrado situacao={tcc.dados.situacao} />}

          {!tccEncerrado && !selecionada && (
            <Vazio icone={MousePointerClick} titulo="Selecione uma entrega">
              Escolha na tabela uma entrega pendente ou com correção solicitada.
            </Vazio>
          )}

          {!tccEncerrado && selecionada && (
            <div className="formulario mt-16">
              <div>
                <div className="linha linha--entre">
                  <span className="negrito">{selecionada.titulo}</span>
                  <StatusBadge status={selecionada.situacao} />
                </div>
                {selecionada.descricao && <p className="texto-pequeno mt-8">{selecionada.descricao}</p>}
                <p className={`texto-pequeno mt-8 ${selecionada.atrasada ? 'prazo--atrasado' : 'texto-suave'}`}>
                  Prazo: {data(selecionada.prazo)} {selecionada.atrasada && '(atrasada)'}
                </p>
              </div>

              {!podeEnviar && (
                <div className="aviso aviso--info">
                  <Info size={18} />
                  <span>
                    {selecionada.situacao === 'EM_REVISAO'
                      ? 'Esta entrega já foi enviada e está aguardando a revisão do orientador.'
                      : 'Esta entrega já foi concluída.'}
                  </span>
                </div>
              )}

              {ultimaCorrecao && (
                <div className="aviso aviso--alerta">
                  <AlertTriangle size={18} />
                  <span>
                    <strong>Correções solicitadas:</strong> {ultimaCorrecao.correcao}
                  </span>
                </div>
              )}

              {podeEnviar && (
                <>
                  {selecionada.rascunho && !arquivo && (
                    <div>
                      <span className="campo__rotulo">Rascunho salvo</span>
                      <div className="mt-8">
                        <Arquivo
                          nome={selecionada.rascunho.nomeArquivo}
                          bytes={selecionada.rascunho.tamanhoBytes}
                          detalhe={`salvo em ${dataHora(selecionada.rascunho.dataEnvio)}`}
                          urlDownload={`/envios/${selecionada.rascunho.id}/arquivo`}
                        />
                      </div>
                      <p className="texto-pequeno texto-suave mt-8">Envie o rascunho para revisão ou anexe outro arquivo para substituí-lo.</p>
                    </div>
                  )}

                  <SeletorArquivo arquivo={arquivo} aoSelecionar={setArquivo} aoErro={setErro} />

                  <label className="campo">
                    <span className="campo__rotulo">Observações (opcional)</span>
                    <textarea
                      className="entrada"
                      value={observacoes}
                      maxLength={2000}
                      onChange={(e) => setObservacoes(e.target.value)}
                      placeholder="Ex.: o que mudou nesta versão, dúvidas para o orientador..."
                    />
                  </label>

                  {erro && <div className="aviso aviso--perigo">{erro}</div>}

                  <div className="acoes acoes--coluna">
                    <button className="btn btn--claro" onClick={() => enviar('RASCUNHO')} disabled={!arquivo || !!enviando}>
                      {enviando === 'RASCUNHO' ? <span className="spinner spinner--pequeno" style={{ borderTopColor: 'var(--primary)' }} /> : <Save size={16} />}
                      Salvar como rascunho
                    </button>
                    <button
                      className="btn btn--sucesso"
                      onClick={() => enviar('REVISAO')}
                      disabled={(!arquivo && !selecionada.rascunho) || !!enviando}
                    >
                      {enviando === 'REVISAO' ? <span className="spinner spinner--pequeno" /> : <Send size={16} />}
                      Enviar para revisão
                    </button>
                    <button className="btn btn--perigo" onClick={cancelar} disabled={!!enviando || (!arquivo && !observacoes)}>
                      Cancelar
                    </button>
                  </div>
                </>
              )}
            </div>
          )}
        </aside>
      </div>

      {detalhe && <DetalheEntregaModal entrega={detalhe} aoFechar={() => setDetalhe(null)} />}
    </Layout>
  )
}
