package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras da US05 (enviar entrega) testadas direto no domínio, sem Spring. */
class EntregaTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 10, 20, 10, 0);

    private Tcc tcc;
    private Entrega entrega;

    @BeforeEach
    void preparar() {
        Aluno aluno = new Aluno("Aluno Teste", "aluno@uvv.br", "1", "hash", "Ciência da Computação", null, null);
        ProfessorOrientador orientador = new ProfessorOrientador("Orientador Teste", "prof@uvv.br", "2", "hash");
        tcc = new Tcc("Tema de teste", LocalDate.of(2026, 8, 1), aluno, orientador);
        entrega = tcc.solicitarEntrega("Entrega 01", "Descrição", LocalDate.of(2026, 10, 30), AGORA.minusDays(10));
    }

    private static ArquivoArmazenado arquivo(String nome) {
        return new ArquivoArmazenado(nome, nome, "application/pdf", 100);
    }

    @Test
    void enviarParaRevisaoMudaSituacaoERegistraVersaoDataEHistorico() {
        Envio envio = entrega.enviarParaRevisao(arquivo("cap1.pdf"), "Segue", AGORA);

        assertEquals(SituacaoEntrega.EM_REVISAO, entrega.getSituacao());
        assertEquals(1, (int) envio.getVersao());
        assertEquals(AGORA, envio.getDataEnvio());
        assertFalse(envio.isRascunho());
        assertEquals(TipoEvento.ENTREGA_ENVIADA, tcc.getHistorico().get(tcc.getHistorico().size() - 1).getTipoEvento());
    }

    @Test
    void naoPermiteEnviarEntregaQueJaEstaEmRevisao() {
        entrega.enviarParaRevisao(arquivo("cap1.pdf"), null, AGORA);

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> entrega.enviarParaRevisao(arquivo("cap1-de-novo.pdf"), null, AGORA));
        assertTrue(erro.getMessage().contains("aguardando a revisão"));
    }

    @Test
    void naoPermiteEnviarParaRevisaoSemArquivoNemRascunho() {
        assertThrows(RegraNegocioException.class, () -> entrega.enviarParaRevisao(null, null, AGORA));
        assertEquals(SituacaoEntrega.PENDENTE, entrega.getSituacao());
    }

    @Test
    void rascunhoNaoMudaSituacaoEPodeSerEnviadoDepois() {
        Envio rascunho = entrega.salvarRascunho(arquivo("rascunho.pdf"), "ainda revisando", AGORA);

        assertTrue(rascunho.isRascunho());
        assertNull(rascunho.getVersao());
        assertEquals(SituacaoEntrega.PENDENTE, entrega.getSituacao());
        assertTrue(entrega.getEnviosOficiais().isEmpty());

        Envio enviado = entrega.enviarParaRevisao(null, null, AGORA.plusHours(1));

        assertEquals(rascunho, enviado);
        assertFalse(enviado.isRascunho());
        assertEquals(1, (int) enviado.getVersao());
        assertEquals(SituacaoEntrega.EM_REVISAO, entrega.getSituacao());
        assertTrue(entrega.getRascunho().isEmpty());
    }

    @Test
    void salvarRascunhoDuasVezesSubstituiOMesmoRascunho() {
        entrega.salvarRascunho(arquivo("a.pdf"), null, AGORA);
        entrega.salvarRascunho(arquivo("b.pdf"), null, AGORA.plusMinutes(5));

        assertEquals(1, entrega.getEnvios().size());
        assertEquals("b.pdf", entrega.getRascunho().orElseThrow().getArquivo().getNomeOriginal());
    }

    @Test
    void reenvioAposCorrecaoGeraNovaVersaoEPreservaAAnterior() {
        entrega.enviarParaRevisao(arquivo("v1.pdf"), null, AGORA);
        entrega.registrarRevisao(ResultadoRevisao.CORRECAO_NECESSARIA, "Ajustar", "Corrigir o DER", AGORA.plusDays(1));
        assertEquals(SituacaoEntrega.CORRECAO_SOLICITADA, entrega.getSituacao());

        Envio v2 = entrega.enviarParaRevisao(arquivo("v2.pdf"), null, AGORA.plusDays(2));

        assertEquals(2, (int) v2.getVersao());
        assertEquals(2, entrega.getEnviosOficiais().size());
        assertEquals("Corrigir o DER",
                entrega.getEnviosOficiais().get(0).getRevisao().getCorrecao().getDescricao());
        assertEquals(SituacaoEntrega.EM_REVISAO, entrega.getSituacao());
    }

    @Test
    void naoPermiteEnviarEntregaConcluida() {
        entrega.enviarParaRevisao(arquivo("v1.pdf"), null, AGORA);
        entrega.registrarRevisao(ResultadoRevisao.APROVADO, "Ok", null, AGORA.plusDays(1));

        assertEquals(SituacaoEntrega.CONCLUIDA, entrega.getSituacao());
        assertThrows(RegraNegocioException.class,
                () -> entrega.salvarRascunho(arquivo("x.pdf"), null, AGORA.plusDays(2)));
    }

    @Test
    void entregaPendenteComPrazoVencidoEstaAtrasada() {
        assertTrue(entrega.isAtrasada(LocalDate.of(2026, 10, 31)));
        assertFalse(entrega.isAtrasada(LocalDate.of(2026, 10, 30)));
    }
}
