import { Inbox } from 'lucide-react'
import Layout from '../../components/Layout.jsx'
import Arquivo from '../../components/Arquivo.jsx'
import { Carregando, ErroCarregamento, Vazio } from '../../components/Feedback.jsx'
import { useCarregar } from '../../useCarregar.js'
import { dataHora } from '../../format.js'
import { MembrosBanca } from '../aluno/VersaoFinal.jsx'

/** Professor avaliador: versões finais que o orientador encaminhou para ele. */
export default function TrabalhosRecebidos() {
  const lista = useCarregar('/trabalhos-recebidos')

  return (
    <Layout titulo="Trabalhos recebidos para avaliação">
      {lista.carregando && !lista.dados ? (
        <Carregando />
      ) : lista.erro ? (
        <ErroCarregamento erro={lista.erro} aoTentarDeNovo={lista.recarregar} />
      ) : lista.dados.length === 0 ? (
        <div className="card">
          <Vazio icone={Inbox} titulo="Nenhum trabalho recebido">Quando um orientador encaminhar uma versão final para você, ela aparecerá aqui.</Vazio>
        </div>
      ) : (
        <div className="orientandos">
          {lista.dados.map((t) => (
            <section key={t.tccId} className="card formulario">
              <div>
                <div className="orientando__tema">{t.tema}</div>
                <div className="texto-pequeno texto-suave mt-8">
                  Aluno: <strong>{t.aluno}</strong> · {t.curso}
                  <br />
                  Orientador: {t.orientador}
                  <br />
                  Recebido em {dataHora(t.dataEncaminhamento)}
                </div>
              </div>
              <Arquivo nome={t.nomeArquivo} detalhe="versão final" urlDownload={`/tccs/${t.tccId}/versao-final/arquivo`} />
              {t.observacoesOrientador && (
                <div className="parecer">
                  <div className="parecer__rotulo">Observações do orientador</div>
                  <p className="mt-8">{t.observacoesOrientador}</p>
                </div>
              )}
              <div>
                <span className="campo__rotulo">Banca</span>
                <div className="mt-8"><MembrosBanca avaliadores={t.banca} /></div>
              </div>
            </section>
          ))}
        </div>
      )}
    </Layout>
  )
}
