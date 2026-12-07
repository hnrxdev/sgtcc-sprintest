import { useEffect, useRef, useState } from 'react'
import { Award, CalendarClock, Lock, Megaphone, Save, UserPlus, X } from 'lucide-react'
import Modal from './Modal.jsx'
import StatusBadge from './StatusBadge.jsx'
import ConvidarBancaModal from './ConvidarBancaModal.jsx'
import { useToast } from './Toast.jsx'
import { api } from '../api.js'
import { dataHora, iniciais, nota } from '../format.js'

/** Sprint 7 — membros da banca e andamento da avaliação de cada um (US16 a US20). */
function Membros({ membros, comAndamento }) {
  const encerradas = membros.filter((m) => m.situacaoAvaliacao === 'ENCERRADA').length
  return (
    <div className="banca">
      {comAndamento && (
        <div>
          <div className="texto-pequeno texto-suave">{encerradas} de {membros.length} avaliações encerradas</div>
          <div className="progresso mt-8"><div className="progresso__barra" style={{ width: `${(encerradas / membros.length) * 100}%` }} /></div>
        </div>
      )}
      {membros.map((m) => (
        <div key={m.id} className="membro-banca">
          <div className="banca__membro">
            <div className="avatar avatar--pequeno avatar--claro">{iniciais(m.nome)}</div>
            <div style={{ flex: 1, minWidth: 0 }}>
              <div className="negrito texto-pequeno">{m.nome}</div>
              <div className="texto-pequeno texto-suave">{m.papel === 'ORIENTADOR' ? 'Orientador' : m.instituicao}</div>
            </div>
            <StatusBadge status={m.situacaoAvaliacao} />
          </div>
          {m.nota != null && (
            <div className="parecer mt-8">
              <div className="parecer__rotulo">Nota {nota(m.nota)}{m.dataEncerramento ? ` · encerrada em ${dataHora(m.dataEncerramento)}` : ' · ainda pode mudar'}</div>
              <p className="mt-8 texto-livre">{m.mensagem}</p>
            </div>
          )}
        </div>
      ))}
    </div>
  )
}

/** US16 a US18 — convites pendentes e recusados; o orientador pode cancelar os pendentes. */
function Convites({ banca, aoCancelar, cancelando }) {
  const visiveis = banca.convites.filter((c) => c.situacao !== 'ACEITO')
  if (!visiveis.length) return null
  const podeCancelar = banca.meuPapel === 'ORIENTADOR' && banca.situacaoTcc === 'EM_ANDAMENTO'
  return (
    <div>
      <span className="campo__rotulo">Convites</span>
      <ul className="lista-convites mt-8">
        {visiveis.map((c) => (
          <li key={c.id} className="convite">
            <div style={{ flex: 1, minWidth: 0 }}>
              <div className="negrito texto-pequeno">{c.avaliador.nome}</div>
              <div className="texto-pequeno texto-suave">
                Convidado por {c.convidadoPor} em {dataHora(c.dataConvite)}
                {c.dataResposta && ` · respondeu em ${dataHora(c.dataResposta)}`}
              </div>
              {c.motivoRecusa && <div className="texto-pequeno mt-8 texto-livre"><strong>Motivo:</strong> {c.motivoRecusa}</div>}
            </div>
            <StatusBadge status={c.situacao} />
            {podeCancelar && c.situacao === 'PENDENTE' && (
              <button className="btn btn--fantasma btn--pequeno" onClick={() => aoCancelar(c)} disabled={cancelando}
                aria-label={`Cancelar convite de ${c.avaliador.nome}`}>
                <X size={15} /> Cancelar
              </button>
            )}
          </li>
        ))}
      </ul>
    </div>
  )
}

/** US19 — o orientador agenda a apresentação; a avaliação abre sozinha nesse horário. */
function Apresentacao({ banca, aoAtualizar }) {
  const toast = useToast()
  const [valor, setValor] = useState(banca.dataApresentacao?.slice(0, 16) ?? '')
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState('')

  async function agendar() {
    setEnviando(true)
    setErro('')
    try {
      aoAtualizar(await api.put(`/tccs/${banca.tccId}/banca/apresentacao`, { dataHora: valor }))
      toast('Apresentação agendada. O aluno e a banca foram notificados.')
    } catch (falha) {
      setErro(falha.message)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div>
      <h3 className="negrito linha" style={{ marginBottom: 8 }}><CalendarClock size={17} /> Apresentação</h3>
      <p className="texto-pequeno texto-suave">
        {banca.dataApresentacao
          ? <>Agendada para <strong>{dataHora(banca.dataApresentacao)}</strong>.{banca.segundosParaAvaliacao && ' A avaliação abre automaticamente nesse horário.'}</>
          : 'Ainda não agendada. A avaliação da banca abre no horário da apresentação.'}
      </p>
      {banca.podeAgendar && (
        <div className="formulario mt-8">
          <label className="campo">
            <span className="campo__rotulo">Data e horário</span>
            <input type="datetime-local" className="entrada" value={valor} onChange={(e) => setValor(e.target.value)} disabled={enviando} />
          </label>
          {erro && <div className="aviso aviso--perigo" role="alert">{erro}</div>}
          <div>
            <button className="btn btn--primario btn--pequeno" onClick={agendar}
              disabled={!valor || valor === banca.dataApresentacao?.slice(0, 16) || enviando}>
              <CalendarClock size={15} /> {banca.dataApresentacao ? 'Reagendar' : 'Agendar apresentação'}
            </button>
          </div>
        </div>
      )}
    </div>
  )
}

/** US21 — o orientador confere a média, escreve a mensagem final e divulga o resultado ao aluno. */
function Resultado({ banca, aoAtualizar }) {
  const toast = useToast()
  const [mensagem, setMensagem] = useState('')
  const [confirmando, setConfirmando] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState('')

  if (banca.resultado) {
    return (
      <div className="parecer">
        <div className="parecer__rotulo">Resultado divulgado em {dataHora(banca.resultado.dataDivulgacao)}</div>
        <p className="resultado__nota mt-8">Nota final: {nota(banca.resultado.notaFinal)}</p>
        <p className="mt-8 texto-livre">{banca.resultado.mensagem}</p>
      </div>
    )
  }
  if (!banca.podeDivulgar) return null

  async function divulgar() {
    setEnviando(true)
    setErro('')
    try {
      aoAtualizar(await api.post(`/tccs/${banca.tccId}/banca/resultado`, { mensagem: mensagem.trim() }))
      toast('Resultado divulgado. O aluno foi notificado.')
    } catch (falha) {
      setErro(falha.message)
      setConfirmando(false)
      setEnviando(false)
    }
  }

  return (
    <div className="formulario">
      <h3 className="negrito linha"><Megaphone size={17} /> Resultado final</h3>
      <div className="aviso aviso--sucesso">
        <Award size={18} />
        <span>Todos encerraram a avaliação. Média da banca: <strong>{nota(banca.media)}</strong>.</span>
      </div>
      <label className="campo">
        <span className="campo__rotulo">Mensagem final para o aluno</span>
        <textarea className="entrada" value={mensagem} maxLength={1500} onChange={(e) => setMensagem(e.target.value)} disabled={enviando}
          placeholder="Parecer da banca que o aluno vai receber junto com a nota final" />
      </label>
      {erro && <div className="aviso aviso--perigo" role="alert">{erro}</div>}
      <div>
        <button className="btn btn--sucesso btn--pequeno" onClick={() => setConfirmando(true)} disabled={!mensagem.trim() || enviando}>
          <Megaphone size={15} /> Divulgar resultado
        </button>
      </div>
      {confirmando && (
        <Modal
          titulo="Divulgar o resultado ao aluno?"
          aoFechar={() => !enviando && setConfirmando(false)}
          rodape={
            <>
              <button className="btn btn--fantasma" onClick={() => setConfirmando(false)} disabled={enviando}>Voltar</button>
              <button className="btn btn--sucesso" onClick={divulgar} disabled={enviando}>
                {enviando ? <span className="spinner spinner--pequeno" /> : <Megaphone size={16} />} Confirmar divulgação
              </button>
            </>
          }
        >
          <p><strong>{banca.aluno}</strong> vai receber a nota final <strong>{nota(banca.media)}</strong> e esta mensagem:</p>
          <div className="parecer"><p className="texto-livre">{mensagem.trim()}</p></div>
          <p className="texto-suave texto-pequeno">
            As notas e os comentários de cada avaliador não são enviados ao aluno. Depois de divulgado, o resultado não pode ser alterado.
          </p>
        </Modal>
      )}
    </div>
  )
}

/** US19 e US20 — nota e mensagem do usuário logado, depois o encerramento. */
function MinhaAvaliacao({ banca, aoAtualizar }) {
  const toast = useToast()
  const salva = banca.minhaAvaliacao
  const [valorNota, setValorNota] = useState(salva ? String(salva.nota) : '')
  const [mensagem, setMensagem] = useState(salva?.mensagem ?? '')
  const [enviando, setEnviando] = useState(false)
  const [confirmando, setConfirmando] = useState(false)
  const [erro, setErro] = useState('')

  useEffect(() => {
    setValorNota(salva ? String(salva.nota) : '')
    setMensagem(salva?.mensagem ?? '')
    // só quando o que está salvo muda: outras atualizações da banca não apagam o que está sendo digitado
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [salva?.nota, salva?.mensagem])

  if (salva?.encerrada) {
    return (
      <div className="aviso aviso--sucesso">
        <Lock size={18} />
        <span>
          Você encerrou a sua avaliação em <strong>{dataHora(salva.dataEncerramento)}</strong> com nota <strong>{nota(salva.nota)}</strong>.
        </span>
      </div>
    )
  }

  const numero = Number(valorNota.trim().replace(',', '.'))
  const notaValida = /^\d{1,2}([.,]\d)?$/.test(valorNota.trim()) && numero <= 10
  const alterado = !salva || Number(salva.nota) !== numero || salva.mensagem !== mensagem.trim()
  const valido = notaValida && mensagem.trim()

  async function salvar() {
    setEnviando(true)
    setErro('')
    try {
      const atualizada = await api.put(`/tccs/${banca.tccId}/banca/minha-avaliacao`, { nota: numero, mensagem: mensagem.trim() })
      aoAtualizar(atualizada)
      toast('Avaliação salva. Você ainda pode alterá-la até encerrar.')
    } catch (falha) {
      setErro(falha.message)
    } finally {
      setEnviando(false)
    }
  }

  async function encerrar() {
    setEnviando(true)
    setErro('')
    try {
      const atualizada = await api.post(`/tccs/${banca.tccId}/banca/minha-avaliacao/encerramento`)
      setConfirmando(false)
      aoAtualizar(atualizada)
      toast(banca.meuPapel === 'ORIENTADOR' ? 'Avaliação encerrada.' : 'Avaliação encerrada. O orientador foi notificado.')
    } catch (falha) {
      setErro(falha.message)
      setConfirmando(false)
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="formulario">
      <label className="campo">
        <span className="campo__rotulo">Nota (0 a 10)</span>
        <input className={`entrada ${valorNota && !notaValida ? 'entrada--erro' : ''}`} inputMode="decimal" value={valorNota}
          onChange={(e) => setValorNota(e.target.value)} placeholder="Ex.: 8,5" disabled={enviando} style={{ maxWidth: 140 }} />
        {valorNota && !notaValida && <span className="campo__erro">Use um número de 0 a 10 com até uma casa decimal.</span>}
      </label>
      <label className="campo">
        <span className="campo__rotulo">Comentários sobre o TCC (só o orientador lê)</span>
        <textarea className="entrada" value={mensagem} maxLength={2000} onChange={(e) => setMensagem(e.target.value)}
          placeholder="Pontos fortes, o que melhorar e como foi o desempenho do aluno" disabled={enviando} />
      </label>
      {erro && <div className="aviso aviso--perigo" role="alert">{erro}</div>}
      <div className="acoes">
        <button className="btn btn--primario btn--pequeno" onClick={salvar} disabled={!valido || !alterado || enviando}>
          <Save size={15} /> Salvar avaliação
        </button>
        <button className="btn btn--sucesso btn--pequeno" onClick={() => setConfirmando(true)} disabled={!salva || alterado || enviando}>
          <Lock size={15} /> Encerrar avaliação
        </button>
      </div>
      {salva && alterado && <p className="texto-pequeno texto-suave">Salve as alterações antes de encerrar.</p>}

      {confirmando && (
        <Modal
          titulo="Encerrar a sua avaliação?"
          aoFechar={() => !enviando && setConfirmando(false)}
          rodape={
            <>
              <button className="btn btn--fantasma" onClick={() => setConfirmando(false)} disabled={enviando}>Voltar</button>
              <button className="btn btn--sucesso" onClick={encerrar} disabled={enviando}>
                {enviando ? <span className="spinner spinner--pequeno" /> : <Lock size={16} />} Confirmar encerramento
              </button>
            </>
          }
        >
          <p>Você vai encerrar a sua avaliação do TCC de <strong>{banca.aluno}</strong> com nota <strong>{nota(salva.nota)}</strong>.</p>
          <p className="texto-suave texto-pequeno">Depois de encerrada, a nota e a mensagem não podem mais ser alteradas.</p>
        </Modal>
      )}
    </div>
  )
}

/**
 * Painel da banca usado pelo orientador (tela do TCC) e pelo avaliador (Bancas).
 * Recebe a banca (GET /tccs/{id}/banca) e avisa a tela quando ela muda.
 */
export default function BancaPainel({ banca, aoAtualizar }) {
  const toast = useToast()
  const [convidando, setConvidando] = useState(false)
  const [cancelando, setCancelando] = useState(false)
  const encaminhada = banca.situacaoVersaoFinal === 'ENCAMINHADA_BANCA'
  const orientador = banca.meuPapel === 'ORIENTADOR'

  // US19: quando chega o horário da apresentação, recarrega a banca e o campo de avaliação aparece sozinho
  const espera = banca.segundosParaAvaliacao
  const atualizar = useRef(aoAtualizar)
  atualizar.current = aoAtualizar // o temporizador usa sempre a versão mais nova, sem sobrescrever outra banca
  useEffect(() => {
    if (!espera || espera > 86400) return undefined // mais de um dia: a tela dificilmente fica aberta até lá
    const temporizador = setTimeout(async () => {
      try {
        const aberta = await api.get(`/tccs/${banca.tccId}/banca`)
        atualizar.current(aberta)
      } catch {
        // sem conexão na hora exata: basta recarregar a página
      }
    }, espera * 1000)
    return () => clearTimeout(temporizador)
  }, [banca, espera])

  async function cancelar(convite) {
    setCancelando(true)
    try {
      aoAtualizar(await api.post(`/convites-banca/${convite.id}/cancelamento`))
      toast(`Convite de ${convite.avaliador.nome} cancelado.`)
    } catch (falha) {
      toast(falha.message, 'erro')
    } finally {
      setCancelando(false)
    }
  }

  return (
    <div className="formulario">
      <div>
        <div className="linha linha--entre">
          <span className="campo__rotulo">Membros</span>
          {banca.podeConvidar && (
            <button className="btn btn--contorno btn--pequeno" onClick={() => setConvidando(true)}>
              <UserPlus size={15} /> Convidar avaliadores
            </button>
          )}
        </div>
        <div className="mt-8"><Membros membros={banca.membros} comAndamento={encaminhada} /></div>
        {banca.membros.length === 1 && (
          <p className="texto-pequeno texto-suave mt-8">Nenhum avaliador aceitou o convite ainda.</p>
        )}
      </div>

      <Convites banca={banca} aoCancelar={cancelar} cancelando={cancelando} />

      {encaminhada && <Apresentacao key={banca.dataApresentacao ?? 'sem-data'} banca={banca} aoAtualizar={aoAtualizar} />}

      {(banca.podeAvaliar || banca.minhaAvaliacao) && (
        <div>
          <h3 className="negrito" style={{ marginBottom: 12 }}>Minha avaliação</h3>
          <MinhaAvaliacao banca={banca} aoAtualizar={aoAtualizar} />
        </div>
      )}
      {!encaminhada && banca.meuPapel !== 'CONVIDADO' && (
        <p className="texto-pequeno texto-suave">
          {orientador
            ? 'Encaminhe a versão final à banca para poder agendar a apresentação. A avaliação abre no horário agendado.'
            : 'A avaliação abre no horário da apresentação, que o orientador agenda depois de encaminhar a versão final.'}
        </p>
      )}

      {orientador && <Resultado banca={banca} aoAtualizar={aoAtualizar} />}

      {convidando && (
        <ConvidarBancaModal
          banca={banca}
          aoFechar={() => setConvidando(false)}
          aoConvidar={(atualizada, quantidade) => {
            setConvidando(false)
            aoAtualizar(atualizada)
            toast(quantidade > 1 ? `${quantidade} convites enviados.` : 'Convite enviado.')
          }}
        />
      )}
    </div>
  )
}
