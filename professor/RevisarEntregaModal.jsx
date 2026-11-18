import { useState } from 'react'
import { CheckCircle2, RotateCcw } from 'lucide-react'
import Modal from '../../components/Modal.jsx'
import Arquivo from '../../components/Arquivo.jsx'
import SeletorArquivo from '../../components/SeletorArquivo.jsx'
import { api } from '../../api.js'
import { dataHora } from '../../format.js'

const OPCOES = [
  {
    valor: 'APROVADO',
    titulo: 'Aprovar e concluir',
    texto: 'A entrega fica concluída.',
    icone: CheckCircle2,
  },
  {
    valor: 'CORRECAO_NECESSARIA',
    titulo: 'Solicitar correções',
    texto: 'O aluno ajusta e reenvia.',
    icone: RotateCcw,
  },
]

/** Sprint 4 — US06 (revisar), US07 (solicitar correções) e US09 (concluir). */
export default function RevisarEntregaModal({ entrega, aoFechar, aoRevisar }) {
  const envio = entrega.envios[entrega.envios.length - 1]
  const [resultado, setResultado] = useState(null)
  const [parecer, setParecer] = useState('')
  const [correcoes, setCorrecoes] = useState('')
  const [documento, setDocumento] = useState(null)
  const [erro, setErro] = useState('')
  const [enviando, setEnviando] = useState(false)

  const pedeCorrecao = resultado === 'CORRECAO_NECESSARIA'
  const valido = resultado && parecer.trim() && (!pedeCorrecao || correcoes.trim())

  async function registrar() {
    setEnviando(true)
    setErro('')
    try {
      const atualizada = await api.enviarArquivo(`/entregas/${entrega.id}/revisao`, {
        resultado,
        parecer: parecer.trim(),
        correcoes: pedeCorrecao ? correcoes.trim() : '',
        documento,
      })
      aoRevisar(atualizada, resultado)
    } catch (falha) {
      setErro(falha.message)
      setEnviando(false)
    }
  }

  return (
    <Modal
      titulo={`Revisar: ${entrega.titulo}`}
      largura={640}
      aoFechar={() => !enviando && aoFechar()}
      rodape={
        <>
          <button className="btn btn--fantasma" onClick={aoFechar} disabled={enviando}>Cancelar</button>
          <button
            className={`btn ${pedeCorrecao ? 'btn--primario' : 'btn--sucesso'}`}
            onClick={registrar}
            disabled={!valido || enviando}
          >
            {enviando && <span className="spinner spinner--pequeno" />}
            {pedeCorrecao ? 'Solicitar correções' : 'Concluir entrega'}
          </button>
        </>
      }
    >
      <div>
        <span className="campo__rotulo">Envio a revisar</span>
        <div className="mt-8">
          <Arquivo
            nome={envio.nomeArquivo}
            bytes={envio.tamanhoBytes}
            detalhe={`versão ${envio.versao} · enviada em ${dataHora(envio.dataEnvio)}`}
            urlDownload={`/envios/${envio.id}/arquivo`}
          />
        </div>
        {envio.observacoes && <p className="texto-pequeno texto-suave mt-8">Observação do aluno: “{envio.observacoes}”</p>}
      </div>

      <div>
        <span className="campo__rotulo">Resultado da revisão</span>
        <div className="opcoes-resultado mt-8" role="radiogroup">
          {OPCOES.map(({ valor, titulo, texto, icone: Icone }) => (
            <button
              key={valor}
              type="button"
              role="radio"
              aria-checked={resultado === valor}
              className={`opcao opcao--${valor === 'APROVADO' ? 'sucesso' : 'alerta'} ${resultado === valor ? 'opcao--marcada' : ''}`}
              onClick={() => setResultado(valor)}
            >
              <Icone size={20} />
              <span>
                <span className="opcao__titulo">{titulo}</span>
                <span className="opcao__texto">{texto}</span>
              </span>
            </button>
          ))}
        </div>
      </div>

      <label className="campo">
        <span className="campo__rotulo">Parecer</span>
        <textarea className="entrada" value={parecer} maxLength={2000} onChange={(e) => setParecer(e.target.value)} placeholder="Comentário geral sobre o material enviado" />
      </label>

      {pedeCorrecao && (
        <label className="campo">
          <span className="campo__rotulo">Correções necessárias</span>
          <textarea className="entrada" value={correcoes} maxLength={2000} onChange={(e) => setCorrecoes(e.target.value)} placeholder="O que o aluno precisa ajustar antes de reenviar" />
        </label>
      )}

      <div>
        <span className="campo__rotulo">Documento revisado (opcional)</span>
        <p className="texto-pequeno texto-suave" style={{ margin: '4px 0 8px' }}>Anexe o arquivo com seus comentários, se houver.</p>
        <SeletorArquivo arquivo={documento} aoSelecionar={setDocumento} aoErro={setErro} />
      </div>

      {erro && <div className="aviso aviso--perigo">{erro}</div>}
    </Modal>
  )
}
