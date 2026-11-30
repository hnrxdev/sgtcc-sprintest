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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sprint 7 — regras da banca: convites (US16 a US18) e avaliação (US19 e US20). */
class BancaTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 30, 10, 0);

    private ProfessorOrientador orientador;
    private ProfessorAvaliador ricardo;
    private ProfessorAvaliador julia;
    private ProfessorAvaliador claudia;
    private Tcc tcc;

    @BeforeEach
    void preparar() {
        Aluno aluno = comId(new Aluno("Aluno Teste", "aluno@uvv.br", "1", "hash", "CC", null, null), 1);
        orientador = comId(new ProfessorOrientador("Orientador", "prof@uvv.br", "2", "hash"), 2);
        ricardo = comId(new ProfessorAvaliador("Ricardo", "ricardo@uvv.br", "3", "hash", "UVV"), 3);
        julia = comId(new ProfessorAvaliador("Julia", "julia@uvv.br", "4", "hash", "UVV"), 4);
        claudia = comId(new ProfessorAvaliador("Claudia", "claudia@ufes.br", "5", "hash", "UFES"), 5);
        tcc = new Tcc("Tema", LocalDate.of(2026, 8, 1), aluno, orientador);
    }

    private TipoEvento ultimoEvento() {
        return tcc.getHistorico().get(tcc.getHistorico().size() - 1).getTipoEvento();
    }

    private void encaminharComBanca(ProfessorAvaliador... membros) {
        tcc.enviarVersaoFinalAoOrientador(new ArquivoArmazenado("final.pdf", "f.pdf", "application/pdf", 1), null, AGORA);
        tcc.convidarParaBanca(List.of(membros), orientador, AGORA);
        for (ProfessorAvaliador membro : membros) {
            tcc.responderConvite(membro, true, AGORA);
        }
        tcc.encaminharVersaoFinalParaBanca(null, AGORA);
    }

    // ---------------------------------------------------------------- US16: convidar

    @Test
    void orientadorConvidaAvaliadoresQueFicamPendentes() {
        tcc.convidarParaBanca(List.of(ricardo, julia), orientador, AGORA);

        assertEquals(2, tcc.getConvites().size());
        assertTrue(tcc.getConvites().stream().allMatch(ConviteBanca::isPendente));
        assertTrue(tcc.getMembrosBanca().isEmpty());
        assertEquals(TipoEvento.BANCA_CONVITE_ENVIADO, ultimoEvento());
    }

    @Test
    void naoConvidaDuasVezesNemSemSelecionar() {
        tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA);

        assertThrows(RegraNegocioException.class, () -> tcc.convidarParaBanca(List.of(julia, ricardo), orientador, AGORA));
        assertEquals(1, tcc.getConvites().size()); // a Julia não foi convidada pela metade
        assertThrows(RegraNegocioException.class, () -> tcc.convidarParaBanca(List.of(), orientador, AGORA));
    }

    @Test
    void avaliadorSemConviteAceitoNaoConvida() {
        assertThrows(RegraNegocioException.class, () -> tcc.convidarParaBanca(List.of(julia), ricardo, AGORA));

        tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA); // pendente ainda não basta
        assertThrows(RegraNegocioException.class, () -> tcc.convidarParaBanca(List.of(julia), ricardo, AGORA));
    }

    @Test
    void orientadorCancelaConvitePendenteEPodeConvidarDeNovo() {
        tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA);
        tcc.cancelarConvite(ricardo.getId(), AGORA);

        assertEquals(SituacaoConvite.CANCELADO, tcc.conviteDe(ricardo.getId()).orElseThrow().getSituacao());
        assertEquals(TipoEvento.BANCA_CONVITE_CANCELADO, ultimoEvento());

        tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA.plusHours(1));
        assertTrue(tcc.conviteDe(ricardo.getId()).orElseThrow().isPendente());
        assertEquals(1, tcc.getConvites().size());
    }

    // ---------------------------------------------------------------- US17: responder

    @Test
    void avaliadorAceitaEPassaACompor() {
        tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA);
        tcc.responderConvite(ricardo, true, AGORA.plusHours(1));

        assertTrue(tcc.membroDaBanca(ricardo.getId()));
        assertEquals(List.of(ricardo), tcc.getMembrosBanca());
        assertEquals(AGORA.plusHours(1), tcc.conviteDe(ricardo.getId()).orElseThrow().getDataResposta());
        assertEquals(TipoEvento.BANCA_CONVITE_ACEITO, ultimoEvento());
    }

    @Test
    void avaliadorRecusaENaoComposeABanca() {
        tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA);
        tcc.responderConvite(ricardo, false, AGORA);

        assertFalse(tcc.membroDaBanca(ricardo.getId()));
        assertEquals(TipoEvento.BANCA_CONVITE_RECUSADO, ultimoEvento());
        // não pode responder de novo nem cancelar depois da resposta
        assertThrows(RegraNegocioException.class, () -> tcc.responderConvite(ricardo, true, AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.cancelarConvite(ricardo.getId(), AGORA));
    }

    @Test
    void naoRespondeSemConvite() {
        assertThrows(RegraNegocioException.class, () -> tcc.responderConvite(julia, true, AGORA));
    }

    @Test
    void quemAceitaDepoisDoEncaminhamentoRecebeAVersaoFinal() {
        encaminharComBanca(ricardo);
        tcc.convidarParaBanca(List.of(julia), orientador, AGORA);

        tcc.responderConvite(julia, true, AGORA);

        assertTrue(tcc.avaliadoPor(julia.getId()));
        assertEquals(2, tcc.getVersaoFinal().getAvaliadores().size());
    }

    // ---------------------------------------------------------------- US18: membro convida

    @Test
    void avaliadorQueAceitouConvidaOutroProfessor() {
        tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA);
        tcc.responderConvite(ricardo, true, AGORA);

        tcc.convidarParaBanca(List.of(claudia), ricardo, AGORA);

        ConviteBanca convite = tcc.conviteDe(claudia.getId()).orElseThrow();
        assertTrue(convite.isPendente());
        assertEquals(ricardo, convite.getConvidadoPor());
        assertThrows(RegraNegocioException.class, () -> tcc.convidarParaBanca(List.of(ricardo), ricardo, AGORA));
    }

    // ---------------------------------------------------------------- US19: avaliar

    @Test
    void membroRegistraECorrigeANota() {
        encaminharComBanca(ricardo);

        tcc.registrarAvaliacao(ricardo, new BigDecimal("8"), "Bom trabalho", AGORA);
        tcc.registrarAvaliacao(ricardo, new BigDecimal("8.5"), "  Bom trabalho, metodologia clara  ", AGORA.plusHours(1));

        AvaliacaoBanca avaliacao = tcc.avaliacaoDe(ricardo.getId()).orElseThrow();
        assertEquals(new BigDecimal("8.5"), avaliacao.getNota());
        assertEquals("Bom trabalho, metodologia clara", avaliacao.getMensagem());
        assertEquals(1, tcc.getAvaliacoes().size());
        assertFalse(avaliacao.isEncerrada());
    }

    @Test
    void notaEMensagemSaoValidadas() {
        encaminharComBanca(ricardo);

        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(ricardo, null, "Ok", AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(ricardo, new BigDecimal("10.5"), "Ok", AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(ricardo, new BigDecimal("-1"), "Ok", AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(ricardo, new BigDecimal("7.25"), "Ok", AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(ricardo, new BigDecimal("7"), " ", AGORA));
        assertTrue(tcc.getAvaliacoes().isEmpty());
    }

    @Test
    void soAvaliaQuemEstaNaBancaDepoisDoEncaminhamento() {
        tcc.enviarVersaoFinalAoOrientador(new ArquivoArmazenado("final.pdf", "f.pdf", "application/pdf", 1), null, AGORA);
        tcc.convidarParaBanca(List.of(ricardo, julia), orientador, AGORA);
        tcc.responderConvite(ricardo, true, AGORA);

        // antes do encaminhamento
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(ricardo, BigDecimal.TEN, "Ok", AGORA));

        tcc.encaminharVersaoFinalParaBanca(null, AGORA);
        // convite pendente e quem não foi convidado não avaliam
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(julia, BigDecimal.TEN, "Ok", AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(claudia, BigDecimal.TEN, "Ok", AGORA));
        // o orientador avalia
        tcc.registrarAvaliacao(orientador, BigDecimal.TEN, "Excelente", AGORA);
        assertTrue(tcc.avaliacaoDe(orientador.getId()).isPresent());
    }

    // ---------------------------------------------------------------- US20: encerrar

    @Test
    void encerrarExigeAvaliacaoRegistradaEBloqueiaAlteracoes() {
        encaminharComBanca(ricardo);

        assertThrows(RegraNegocioException.class, () -> tcc.encerrarAvaliacao(ricardo, AGORA));

        tcc.registrarAvaliacao(ricardo, new BigDecimal("7.5"), "Precisa melhorar a conclusão", AGORA);
        tcc.encerrarAvaliacao(ricardo, AGORA.plusHours(1));

        AvaliacaoBanca avaliacao = tcc.avaliacaoDe(ricardo.getId()).orElseThrow();
        assertTrue(avaliacao.isEncerrada());
        assertEquals(AGORA.plusHours(1), avaliacao.getDataEncerramento());
        assertEquals(TipoEvento.AVALIACAO_ENCERRADA, ultimoEvento());
        assertThrows(RegraNegocioException.class,
                () -> tcc.registrarAvaliacao(ricardo, BigDecimal.TEN, "Mudei de ideia", AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.encerrarAvaliacao(ricardo, AGORA));
    }

    @Test
    void mediaSoExisteQuandoTodosEncerram() {
        encaminharComBanca(ricardo, julia);

        tcc.registrarAvaliacao(orientador, new BigDecimal("9"), "Ótimo", AGORA);
        tcc.encerrarAvaliacao(orientador, AGORA);
        tcc.registrarAvaliacao(ricardo, new BigDecimal("8"), "Bom", AGORA);
        tcc.encerrarAvaliacao(ricardo, AGORA);
        tcc.registrarAvaliacao(julia, new BigDecimal("8.5"), "Bom", AGORA); // registrada, mas aberta

        assertFalse(tcc.isAvaliacaoDaBancaConcluida());
        assertTrue(tcc.getMediaDaBanca().isEmpty());
        assertThrows(RegraNegocioException.class, () -> tcc.alterarSituacao(SituacaoTcc.CONCLUIDO, null, AGORA));

        tcc.encerrarAvaliacao(julia, AGORA);

        assertTrue(tcc.isAvaliacaoDaBancaConcluida());
        assertEquals(new BigDecimal("8.50"), tcc.getMediaDaBanca().orElseThrow());
        tcc.alterarSituacao(SituacaoTcc.CONCLUIDO, "Aprovado", AGORA);
        assertEquals(SituacaoTcc.CONCLUIDO, tcc.getSituacao());
    }

    @Test
    void tccEncerradoNaoRecebeConvitesNemAvaliacoes() {
        tcc.alterarSituacao(SituacaoTcc.REPROVADO, "Trancamento", AGORA);

        assertThrows(RegraNegocioException.class, () -> tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA));
    }
}
