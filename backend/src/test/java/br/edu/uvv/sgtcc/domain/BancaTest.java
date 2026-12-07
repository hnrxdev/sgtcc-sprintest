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

/** Sprint 7 — regras da banca: convites (US16 a US18), avaliação (US19 e US20) e resultado (US21). */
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

    /** Banca formada, versão final encaminhada e apresentação marcada para AGORA (avaliação aberta). */
    private void encaminharComBanca(ProfessorAvaliador... membros) {
        tcc.enviarVersaoFinalAoOrientador(new ArquivoArmazenado("final.pdf", "f.pdf", "application/pdf", 1), null, AGORA);
        tcc.convidarParaBanca(List.of(membros), orientador, AGORA);
        for (ProfessorAvaliador membro : membros) {
            tcc.responderConvite(membro, true, null, AGORA);
        }
        tcc.encaminharVersaoFinalParaBanca(null, AGORA);
        tcc.agendarApresentacao(AGORA, AGORA);
    }

    private void avaliarEEncerrar(Usuario membro, String nota) {
        tcc.registrarAvaliacao(membro, new BigDecimal(nota), "Comentário reservado de " + membro.getNome(), AGORA);
        tcc.encerrarAvaliacao(membro, AGORA);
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
        tcc.responderConvite(ricardo, true, null, AGORA.plusHours(1));

        assertTrue(tcc.membroDaBanca(ricardo.getId()));
        assertEquals(List.of(ricardo), tcc.getMembrosBanca());
        assertEquals(AGORA.plusHours(1), tcc.conviteDe(ricardo.getId()).orElseThrow().getDataResposta());
        assertEquals(TipoEvento.BANCA_CONVITE_ACEITO, ultimoEvento());
    }

    @Test
    void avaliadorRecusaENaoComposeABanca() {
        tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA);
        assertThrows(RegraNegocioException.class, () -> tcc.responderConvite(ricardo, false, null, AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.responderConvite(ricardo, false, "  ", AGORA));
        assertTrue(tcc.conviteDe(ricardo.getId()).orElseThrow().isPendente()); // sem motivo, nada muda

        tcc.responderConvite(ricardo, false, " Estarei em viagem ", AGORA);

        ConviteBanca convite = tcc.conviteDe(ricardo.getId()).orElseThrow();
        assertEquals("Estarei em viagem", convite.getMotivoRecusa());
        assertEquals(AGORA, convite.getDataResposta());
        assertTrue(tcc.getHistorico().stream().noneMatch(r -> r.getDescricao().contains("viagem"))); // o aluno lê o histórico
        assertFalse(tcc.membroDaBanca(ricardo.getId()));
        assertEquals(TipoEvento.BANCA_CONVITE_RECUSADO, ultimoEvento());
        // não pode responder de novo nem cancelar depois da resposta
        assertThrows(RegraNegocioException.class, () -> tcc.responderConvite(ricardo, true, null, AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.cancelarConvite(ricardo.getId(), AGORA));
    }

    @Test
    void naoRespondeSemConvite() {
        assertThrows(RegraNegocioException.class, () -> tcc.responderConvite(julia, true, null, AGORA));
    }

    @Test
    void quemAceitaDepoisDoEncaminhamentoRecebeAVersaoFinal() {
        encaminharComBanca(ricardo);
        tcc.convidarParaBanca(List.of(julia), orientador, AGORA);

        tcc.responderConvite(julia, true, null, AGORA);

        assertTrue(tcc.avaliadoPor(julia.getId()));
        assertEquals(2, tcc.getVersaoFinal().getAvaliadores().size());
    }

    // ---------------------------------------------------------------- US18: membro convida

    @Test
    void avaliadorQueAceitouConvidaOutroProfessor() {
        tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA);
        tcc.responderConvite(ricardo, true, null, AGORA);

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
        tcc.responderConvite(ricardo, true, null, AGORA);

        // antes do encaminhamento
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(ricardo, BigDecimal.TEN, "Ok", AGORA));

        tcc.encaminharVersaoFinalParaBanca(null, AGORA);
        tcc.agendarApresentacao(AGORA, AGORA);
        // convite pendente e quem não foi convidado não avaliam
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(julia, BigDecimal.TEN, "Ok", AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(claudia, BigDecimal.TEN, "Ok", AGORA));
        // o orientador avalia
        tcc.registrarAvaliacao(orientador, BigDecimal.TEN, "Excelente", AGORA);
        assertTrue(tcc.avaliacaoDe(orientador.getId()).isPresent());
    }

    @Test
    void avaliacaoAbreSozinhaNoHorarioDaApresentacao() {
        encaminharComBanca(ricardo);
        LocalDateTime defesa = AGORA.plusDays(2);
        tcc.agendarApresentacao(defesa, AGORA); // ninguém avaliou: pode reagendar

        assertFalse(tcc.isAvaliacaoAberta(defesa.minusSeconds(1)));
        assertThrows(RegraNegocioException.class,
                () -> tcc.registrarAvaliacao(ricardo, BigDecimal.TEN, "Cedo demais", defesa.minusSeconds(1)));
        assertThrows(RegraNegocioException.class,
                () -> tcc.registrarAvaliacao(orientador, BigDecimal.TEN, "Cedo demais", defesa.minusSeconds(1)));

        assertTrue(tcc.isAvaliacaoAberta(defesa));
        tcc.registrarAvaliacao(ricardo, BigDecimal.TEN, "Na hora", defesa);
        // com a avaliação em curso, a data não muda mais
        assertThrows(RegraNegocioException.class, () -> tcc.agendarApresentacao(defesa.plusDays(1), defesa));
    }

    @Test
    void agendamentoExigeEncaminhamentoEDataFutura() {
        assertThrows(RegraNegocioException.class, () -> tcc.agendarApresentacao(AGORA.plusDays(1), AGORA));

        tcc.enviarVersaoFinalAoOrientador(new ArquivoArmazenado("final.pdf", "f.pdf", "application/pdf", 1), null, AGORA);
        tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA);
        tcc.responderConvite(ricardo, true, null, AGORA);
        tcc.encaminharVersaoFinalParaBanca(null, AGORA);

        // sem agendamento, a avaliação não abre
        assertThrows(RegraNegocioException.class, () -> tcc.registrarAvaliacao(ricardo, BigDecimal.TEN, "Ok", AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.agendarApresentacao(null, AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.agendarApresentacao(AGORA.minusMinutes(1), AGORA));

        tcc.agendarApresentacao(AGORA.plusDays(1), AGORA);
        assertEquals(AGORA.plusDays(1), tcc.getDataApresentacao());
        assertEquals(TipoEvento.APRESENTACAO_AGENDADA, ultimoEvento());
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
        assertTrue(tcc.getHistorico().stream().noneMatch(r -> r.getDescricao().contains("7,5"))); // o aluno lê o histórico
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

    // ---------------------------------------------------------------- US21: resultado

    @Test
    void orientadorDivulgaMediaEMensagemDepoisQueTodosEncerram() {
        encaminharComBanca(ricardo, julia);
        avaliarEEncerrar(orientador, "9.5");
        avaliarEEncerrar(ricardo, "8");
        assertThrows(RegraNegocioException.class, () -> tcc.divulgarResultado("Parabéns", AGORA)); // falta a Julia
        avaliarEEncerrar(julia, "9");
        assertThrows(RegraNegocioException.class, () -> tcc.divulgarResultado(" ", AGORA));
        assertThrows(RegraNegocioException.class, () -> tcc.divulgarResultado("x".repeat(1501), AGORA));
        assertTrue(tcc.getResultado().isEmpty());

        tcc.divulgarResultado("  Parabéns pelo trabalho!  ", AGORA.plusHours(1));

        ResultadoBanca resultado = tcc.getResultado().orElseThrow();
        assertEquals(new BigDecimal("8.83"), resultado.getNotaFinal());
        assertEquals("Parabéns pelo trabalho!", resultado.getMensagemFinal());
        assertEquals(AGORA.plusHours(1), resultado.getDataDivulgacao());
        RegistroHistorico registro = tcc.getHistorico().get(tcc.getHistorico().size() - 1);
        assertEquals(TipoEvento.RESULTADO_DIVULGADO, registro.getTipoEvento());
        assertTrue(registro.getDescricao().contains("8,83") && registro.getDescricao().contains("Parabéns pelo trabalho!"));
        assertTrue(tcc.getHistorico().stream().noneMatch(r -> r.getDescricao().contains("reservado")));
        assertThrows(RegraNegocioException.class, () -> tcc.divulgarResultado("De novo", AGORA));
    }

    @Test
    void divulgarEncerraABancaEOResultadoNaoMudaMais() {
        encaminharComBanca(ricardo);
        tcc.convidarParaBanca(List.of(julia), orientador, AGORA); // não respondeu
        avaliarEEncerrar(orientador, "9");
        avaliarEEncerrar(ricardo, "8");

        assertEquals(List.of(julia), tcc.divulgarResultado("Aprovado", AGORA));

        assertEquals(SituacaoConvite.CANCELADO, tcc.conviteDe(julia.getId()).orElseThrow().getSituacao());
        assertThrows(RegraNegocioException.class, () -> tcc.convidarParaBanca(List.of(claudia), orientador, AGORA));
        tcc.transferirOrientacao(comId(new ProfessorOrientador("Nova", "nova@uvv.br", "9", "hash"), 9), "Licença", AGORA);
        assertTrue(tcc.isAvaliacaoDaBancaConcluida());
        assertEquals(new BigDecimal("8.50"), tcc.getMediaDaBanca().orElseThrow());
    }

    @Test
    void notaFormatadaComUmaOuDuasCasas() {
        assertEquals("10,0", Tcc.formatarNota(BigDecimal.TEN));
        assertEquals("8,5", Tcc.formatarNota(new BigDecimal("8.50")));
        assertEquals("8,83", Tcc.formatarNota(new BigDecimal("8.83")));
    }

    @Test
    void tccEncerradoNaoRecebeConvitesNemAvaliacoes() {
        tcc.alterarSituacao(SituacaoTcc.REPROVADO, "Trancamento", AGORA);

        assertThrows(RegraNegocioException.class, () -> tcc.convidarParaBanca(List.of(ricardo), orientador, AGORA));
    }
}
