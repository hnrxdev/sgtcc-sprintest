package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static br.edu.uvv.sgtcc.domain.UsuariosDeTeste.comId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sprint 5 — regras da US01 Gerenciar TCC. */
class GestaoTccTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 11, 17);
    private static final LocalDateTime AGORA = HOJE.atTime(10, 0);

    private Aluno aluno;
    private ProfessorOrientador orientador;
    private Tcc tcc;

    @BeforeEach
    void preparar() {
        aluno = comId(new Aluno("Aluno Teste", "aluno@uvv.br", "1", "hash", "Ciência da Computação", null, null), 1);
        orientador = comId(new ProfessorOrientador("Orientador Teste", "prof@uvv.br", "2", "hash"), 2);
        tcc = Tcc.cadastrar("  Tema inicial  ", HOJE.minusDays(10), aluno, orientador, HOJE);
    }

    private TipoEvento ultimoEvento() {
        return tcc.getHistorico().get(tcc.getHistorico().size() - 1).getTipoEvento();
    }

    // ---------------------------------------------------------------- cadastrar

    @Test
    void cadastrarCriaTccEmAndamentoComTemaLimpoEHistorico() {
        assertEquals("Tema inicial", tcc.getTema());
        assertEquals(SituacaoTcc.EM_ANDAMENTO, tcc.getSituacao());
        assertEquals(TipoEvento.TCC_CADASTRADO, ultimoEvento());
    }

    @Test
    void cadastrarValidaTemaEDataDeInicio() {
        assertThrows(RegraNegocioException.class, () -> Tcc.cadastrar(" ", HOJE, aluno, orientador, HOJE));
        assertThrows(RegraNegocioException.class, () -> Tcc.cadastrar("x".repeat(301), HOJE, aluno, orientador, HOJE));
        assertThrows(RegraNegocioException.class, () -> Tcc.cadastrar("Tema", null, aluno, orientador, HOJE));
        RegraNegocioException futuro = assertThrows(RegraNegocioException.class,
                () -> Tcc.cadastrar("Tema", HOJE.plusDays(1), aluno, orientador, HOJE));
        assertTrue(futuro.getMessage().contains("futuro"));
    }

    // ---------------------------------------------------------------- tema

    @Test
    void alterarTemaRegistraNoHistorico() {
        tcc.alterarTema("Tema novo", AGORA);

        assertEquals("Tema novo", tcc.getTema());
        assertEquals(TipoEvento.TEMA_ALTERADO, ultimoEvento());
    }

    @Test
    void alterarParaOMesmoTemaNaoGeraEvento() {
        int eventos = tcc.getHistorico().size();
        tcc.alterarTema("Tema inicial", AGORA);
        assertEquals(eventos, tcc.getHistorico().size());
    }

    // ---------------------------------------------------------------- situação

    @Test
    void reprovarExigeMotivoEBloqueiaNovasEntregas() {
        assertThrows(RegraNegocioException.class, () -> tcc.alterarSituacao(SituacaoTcc.REPROVADO, " ", AGORA));

        tcc.alterarSituacao(SituacaoTcc.REPROVADO, "Aluno trancou o curso", AGORA);

        assertEquals(SituacaoTcc.REPROVADO, tcc.getSituacao());
        assertEquals(TipoEvento.TCC_REPROVADO, ultimoEvento());
        assertThrows(RegraNegocioException.class,
                () -> tcc.solicitarEntrega("Entrega 01", null, HOJE.plusDays(5), AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.alterarTema("Outro", AGORA));
    }

    @Test
    void tccReprovadoNaoAceitaEnvioDoAluno() {
        Entrega entrega = tcc.solicitarEntrega("Entrega 01", null, HOJE.plusDays(5), AGORA);
        tcc.alterarSituacao(SituacaoTcc.REPROVADO, "Trancamento", AGORA);

        assertThrows(RegraNegocioException.class, () -> entrega.enviarParaRevisao(
                new ArquivoArmazenado("a.pdf", "a.pdf", "application/pdf", 1), null, AGORA));
    }

    @Test
    void concluirExigeVersaoFinalEncaminhadaEAvaliacaoDaBancaEncerrada() {
        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> tcc.alterarSituacao(SituacaoTcc.CONCLUIDO, null, AGORA));
        assertTrue(erro.getMessage().contains("banca"));

        tcc.enviarVersaoFinalAoOrientador(new ArquivoArmazenado("final.pdf", "f.pdf", "application/pdf", 1), null, AGORA);
        ProfessorAvaliador avaliador = comId(new ProfessorAvaliador("Avaliador", "av@uvv.br", "3", "hash", "UVV"), 3);
        tcc.convidarParaBanca(List.of(avaliador), orientador, AGORA);
        tcc.responderConvite(avaliador, true, null, AGORA);
        tcc.encaminharVersaoFinalParaBanca(null, AGORA);
        tcc.agendarApresentacao(AGORA, AGORA);

        // Sprint 7: ainda falta a avaliação da banca
        assertThrows(RegraNegocioException.class, () -> tcc.alterarSituacao(SituacaoTcc.CONCLUIDO, null, AGORA));
        tcc.registrarAvaliacao(orientador, new BigDecimal("9.5"), "Ótimo trabalho", AGORA);
        tcc.encerrarAvaliacao(orientador, AGORA);
        tcc.registrarAvaliacao(avaliador, new BigDecimal("9.5"), "Muito bom", AGORA);
        tcc.encerrarAvaliacao(avaliador, AGORA);

        tcc.alterarSituacao(SituacaoTcc.CONCLUIDO, "Aprovado com nota 9,5", AGORA);
        assertEquals(SituacaoTcc.CONCLUIDO, tcc.getSituacao());
        assertEquals(TipoEvento.TCC_CONCLUIDO, ultimoEvento());
    }

    @Test
    void reabrirExigeMotivo() {
        tcc.alterarSituacao(SituacaoTcc.REPROVADO, "Engano", AGORA);
        assertThrows(RegraNegocioException.class, () -> tcc.alterarSituacao(SituacaoTcc.EM_ANDAMENTO, null, AGORA));

        tcc.alterarSituacao(SituacaoTcc.EM_ANDAMENTO, "Reprovado por engano", AGORA);
        assertEquals(SituacaoTcc.EM_ANDAMENTO, tcc.getSituacao());
        assertEquals(TipoEvento.TCC_REABERTO, ultimoEvento());
    }
}
