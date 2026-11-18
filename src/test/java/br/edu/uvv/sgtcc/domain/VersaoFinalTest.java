package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Regras da versão final: aluno → orientador → banca. */
class VersaoFinalTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 20, 10, 0);

    private Tcc tcc;
    private ProfessorAvaliador avaliador;

    @BeforeEach
    void preparar() {
        Aluno aluno = new Aluno("Aluno Teste", "aluno@uvv.br", "1", "hash", "CC", null, null);
        ProfessorOrientador orientador = new ProfessorOrientador("Orientador", "prof@uvv.br", "2", "hash");
        avaliador = new ProfessorAvaliador("Avaliador", "aval@uvv.br", "3", "hash", "UVV");
        tcc = new Tcc("Tema", LocalDate.of(2026, 8, 1), aluno, orientador);
    }

    private static ArquivoArmazenado pdf(String nome) {
        return new ArquivoArmazenado(nome, nome, "application/pdf", 100);
    }

    @Test
    void semEnvioASituacaoEAguardandoEnvio() {
        assertNull(tcc.getVersaoFinal());
        assertEquals(SituacaoVersaoFinal.AGUARDANDO_ENVIO, tcc.getSituacaoVersaoFinal());
    }

    @Test
    void alunoEnviaVersaoFinalAoOrientador() {
        tcc.enviarVersaoFinalAoOrientador(pdf("final.pdf"), "Versão revisada", AGORA);

        assertEquals(SituacaoVersaoFinal.ENVIADA_AO_ORIENTADOR, tcc.getSituacaoVersaoFinal());
        assertEquals(AGORA, tcc.getVersaoFinal().getDataEnvioOrientador());
        assertEquals(TipoEvento.VERSAO_FINAL_ENVIADA, tcc.getHistorico().get(tcc.getHistorico().size() - 1).getTipoEvento());
    }

    @Test
    void alunoPodeSubstituirAntesDoEncaminhamento() {
        tcc.enviarVersaoFinalAoOrientador(pdf("final-v1.pdf"), null, AGORA);
        tcc.enviarVersaoFinalAoOrientador(pdf("final-v2.pdf"), null, AGORA.plusHours(2));

        assertEquals("final-v2.pdf", tcc.getVersaoFinal().getArquivo().getNomeOriginal());
    }

    @Test
    void envioSemArquivoNaoCriaVersaoFinal() {
        assertThrows(RegraNegocioException.class, () -> tcc.enviarVersaoFinalAoOrientador(null, null, AGORA));
        assertNull(tcc.getVersaoFinal());
    }

    @Test
    void orientadorEncaminhaParaBancaRegistrandoDataEAvaliadores() {
        tcc.enviarVersaoFinalAoOrientador(pdf("final.pdf"), null, AGORA);

        tcc.encaminharVersaoFinalParaBanca(List.of(avaliador), "Defesa dia 30", AGORA.plusDays(1));

        VersaoFinal versao = tcc.getVersaoFinal();
        assertEquals(SituacaoVersaoFinal.ENCAMINHADA_BANCA, versao.getSituacao());
        assertEquals(AGORA.plusDays(1), versao.getDataEncaminhamento());
        assertEquals(1, versao.getAvaliadores().size());
        assertEquals(TipoEvento.VERSAO_FINAL_ENCAMINHADA,
                tcc.getHistorico().get(tcc.getHistorico().size() - 1).getTipoEvento());
    }

    @Test
    void naoEncaminhaSemVersaoFinalEnviada() {
        assertThrows(RegraNegocioException.class,
                () -> tcc.encaminharVersaoFinalParaBanca(List.of(avaliador), null, AGORA));
    }

    @Test
    void naoEncaminhaSemAvaliadores() {
        tcc.enviarVersaoFinalAoOrientador(pdf("final.pdf"), null, AGORA);

        assertThrows(RegraNegocioException.class,
                () -> tcc.encaminharVersaoFinalParaBanca(List.of(), null, AGORA));
        assertEquals(SituacaoVersaoFinal.ENVIADA_AO_ORIENTADOR, tcc.getSituacaoVersaoFinal());
    }

    @Test
    void depoisDeEncaminhadaNaoPodeSerSubstituidaNemReencaminhada() {
        tcc.enviarVersaoFinalAoOrientador(pdf("final.pdf"), null, AGORA);
        tcc.encaminharVersaoFinalParaBanca(List.of(avaliador), null, AGORA);

        assertThrows(RegraNegocioException.class,
                () -> tcc.enviarVersaoFinalAoOrientador(pdf("outra.pdf"), null, AGORA));
        assertThrows(RegraNegocioException.class,
                () -> tcc.encaminharVersaoFinalParaBanca(List.of(avaliador), null, AGORA));
    }
}
