import { dataHora } from '../format.js'
import Arquivo from './Arquivo.jsx'
import Modal from './Modal.jsx'
import StatusBadge from './StatusBadge.jsx'
import { Vazio } from './Feedback.jsx'

/** Lista os envios de uma entrega (versão, arquivo, observações) e a revisão de cada um. */
export function ListaEnvios({ entrega }) {
  if (entrega.envios.length === 0) {
    return <p className="texto-suave texto-pequeno">Nenhum envio ainda.</p>
  }
  return (
    <div className="envios">
      {[...entrega.envios].reverse().map((envio) => (
        <div key={envio.id} className="formulario" style={{ gap: 8 }}>
          <Arquivo
            nome={envio.nomeArquivo}
            bytes={envio.tamanhoBytes}
            detalhe={`versão ${envio.versao} · enviada em ${dataHora(envio.dataEnvio)}`}
            urlDownload={`/envios/${envio.id}/arquivo`}
          />
          {envio.observacoes && (
            <p className="texto-pequeno texto-suave" style={{ paddingLeft: 4 }}>
              Observação do aluno: “{envio.observacoes}”
            </p>
          )}
          {envio.revisao && (
            <div className="parecer">
              <div className="linha linha--entre">
                <span className="parecer__rotulo">Revisão de {dataHora(envio.revisao.dataRevisao)}</span>
                <StatusBadge status={envio.revisao.resultado} />
              </div>
              {envio.revisao.parecer && <p className="mt-8">{envio.revisao.parecer}</p>}
              {envio.revisao.correcao && (
                <p className="mt-8">
                  <strong>Correções solicitadas:</strong> {envio.revisao.correcao}
                </p>
              )}
              {envio.revisao.nomeArquivoRevisado && (
                <div className="mt-8">
                  <Arquivo
                    nome={envio.revisao.nomeArquivoRevisado}
                    bytes={envio.revisao.tamanhoArquivoRevisado}
                    detalhe="documento revisado pelo orientador"
                    urlDownload={`/revisoes/${envio.revisao.id}/documento`}
                  />
                </div>
              )}
            </div>
          )}
        </div>
      ))}
    </div>
  )
}

export default function DetalheEntregaModal({ entrega, aoFechar }) {
  return (
    <Modal titulo={entrega.titulo} aoFechar={aoFechar} largura={640}>
      <div className="linha linha--entre">
        <span className="texto-suave">{entrega.descricao}</span>
        <StatusBadge status={entrega.situacao} />
      </div>
      {entrega.envios.length ? <ListaEnvios entrega={entrega} /> : <Vazio titulo="Nenhum envio ainda" />}
    </Modal>
  )
}
