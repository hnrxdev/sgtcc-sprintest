package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sprint 4 — regras de US03 (solicitar), US06 (revisar), US07 (correções) e US09 (concluir). */
class RevisaoEntregaTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 10, 27, 10, 0);

    private Tcc tcc;
    private Entrega entrega;

    @BeforeEach
    void preparar() {
        Aluno aluno = new Aluno("Aluno Teste", "aluno@uvv.br", "1", "hash", "Ciência da Computação", null, null);
        ProfessorOrientador orientador = new ProfessorOrientador("Orientador Teste", "prof@uvv.br", "2", "hash");
        tcc = new Tcc("Tema de teste", LocalDate.of(2026, 8, 1), aluno, orientador);
        entrega = tcc.solicitarEntrega("Entrega 01", "Capítulo 1", LocalDate.of(2026, 11, 10), AGORA);
    }

    private static ArquivoArmazenado arquivo(String nome) {
        return new ArquivoArmazenado(nome, nome, "application/pdf", 100);
    }

    private void alunoEnvia() {
        entrega.enviarParaRevisao(arquivo("cap1.pdf"), null, AGORA.plusDays(1));
    }

    // ---------------------------------------------------------------- US03

    @Test
    void solicitarEntregaCriaEntregaPendenteERegistraNoHistorico() {
        assertEquals(SituacaoEntrega.PENDENTE, entrega.getSituacao());
        assertEquals(1, tcc.getEntregas().size());
        assertEquals(TipoEvento.ENTREGA_SOLICITADA, ultimoEvento());
    }

    @Test
    void naoSolicitaEntregaComPrazoNoPassado() {
        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> tcc.solicitarEntrega("Entrega 02", null, LocalDate.of(2026, 10, 26), AGORA));
        assertTrue(erro.getMessage().contains("passado"));
        assertEquals(1, tcc.getEntregas().size());
    }

    @Test
    void naoSolicitaEntregaSemTitulo() {
        assertThrows(RegraNegocioException.class,
                () -> tcc.solicitarEntrega("  ", null, LocalDate.of(2026, 11, 30), AGORA));
    }

    @Test
    void prazoNoProprioDiaEhPermitido() {
        Entrega hoje = tcc.solicitarEntrega("Entrega 02", null, AGORA.toLocalDate(), AGORA);
        assertEquals(AGORA.toLocalDate(), hoje.getPrazo());
    }

    // ---------------------------------------------------------------- US06 / US09

    @Test
    void aprovarRevisaoConcluiAEntrega() {
        alunoEnvia();

        Revisao revisao = entrega.registrarRevisao(ResultadoRevisao.APROVADO, "Ótimo capítulo.", null,
                arquivo("cap1-revisado.pdf"), AGORA.plusDays(2));

        assertEquals(SituacaoEntrega.CONCLUIDA, entrega.getSituacao());
        assertEquals(AGORA.plusDays(2), revisao.getDataRevisao());
        assertEquals("cap1-revisado.pdf", revisao.getArquivoRevisado().getNomeOriginal());
        assertNull(revisao.getCorrecao());
        assertEquals(TipoEvento.REVISAO_APROVADA, ultimoEvento());
    }

    @Test
    void naoRevisaEntregaQueAindaNaoFoiEnviada() {
        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> entrega.registrarRevisao(ResultadoRevisao.APROVADO, "Ok", null, AGORA));
        assertTrue(erro.getMessage().contains("ainda não enviou"));
    }

    @Test
    void naoConcluiDuasVezes() {
        alunoEnvia();
        entrega.registrarRevisao(ResultadoRevisao.APROVADO, "Ok", null, AGORA.plusDays(2));

        assertThrows(RegraNegocioException.class,
                () -> entrega.registrarRevisao(ResultadoRevisao.APROVADO, "De novo", null, AGORA.plusDays(3)));
    }

    @Test
    void revisaoExigeParecer() {
        alunoEnvia();

        assertThrows(RegraNegocioException.class,
                () -> entrega.registrarRevisao(ResultadoRevisao.APROVADO, " ", null, AGORA.plusDays(2)));
        assertEquals(SituacaoEntrega.EM_REVISAO, entrega.getSituacao());
    }

    // ---------------------------------------------------------------- US07

    @Test
    void solicitarCorrecoesExigeDescricaoEMudaSituacao() {
        alunoEnvia();
        assertThrows(RegraNegocioException.class, () -> entrega.registrarRevisao(
                ResultadoRevisao.CORRECAO_NECESSARIA, "Precisa ajustar", " ", AGORA.plusDays(2)));

        Revisao revisao = entrega.registrarRevisao(ResultadoRevisao.CORRECAO_NECESSARIA, "Precisa ajustar",
                "Corrigir as referências", AGORA.plusDays(2));

        assertEquals(SituacaoEntrega.CORRECAO_SOLICITADA, entrega.getSituacao());
        assertNotNull(revisao.getCorrecao());
        assertEquals("Corrigir as referências", revisao.getCorrecao().getDescricao());
        assertEquals(TipoEvento.CORRECAO_SOLICITADA, ultimoEvento());
    }

    @Test
    void cicloCompletoCorrecaoReenvioEAprovacao() {
        alunoEnvia();
        entrega.registrarRevisao(ResultadoRevisao.CORRECAO_NECESSARIA, "Ajustar", "Rever objetivos", AGORA.plusDays(2));
        assertThrows(RegraNegocioException.class, // não revisa de novo antes do reenvio
                () -> entrega.registrarRevisao(ResultadoRevisao.APROVADO, "Ok", null, AGORA.plusDays(3)));

        entrega.enviarParaRevisao(arquivo("cap1-v2.pdf"), "Objetivos revistos", AGORA.plusDays(4));
        entrega.registrarRevisao(ResultadoRevisao.APROVADO, "Agora sim.", null, AGORA.plusDays(5));

        assertEquals(SituacaoEntrega.CONCLUIDA, entrega.getSituacao());
        assertEquals(2, entrega.getEnviosOficiais().size());
        assertEquals(ResultadoRevisao.CORRECAO_NECESSARIA, entrega.getEnviosOficiais().get(0).getRevisao().getResultado());
        assertEquals(ResultadoRevisao.APROVADO, entrega.getEnviosOficiais().get(1).getRevisao().getResultado());
    }

    private TipoEvento ultimoEvento() {
        return tcc.getHistorico().get(tcc.getHistorico().size() - 1).getTipoEvento();
    }
}
