package br.edu.uvv.sgtcc.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de integração da Sprint 7: composição da banca (US16 a US18), avaliação (US19 e US20) e resultado (US21).
 * Cria um aluno e um TCC novos, então só depende dos professores e avaliadores de exemplo.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxoSprint7Test {

    private static final String USUARIO = "X-Usuario-Id";

    @Autowired
    private MockMvc mvc;

    @Test
    void bancaConvidaAvaliaEEncerra() throws Exception {
        long jorge = login("prof001");
        long marina = login("prof002");
        long ricardo = login("aval001");
        long julia = login("aval002");
        long claudia = login("aval003");
        long aluno = cadastrarAluno("2025070001");
        long tccId = tccComVersaoFinal(jorge, aluno);

        // ---------------------------------------------------------- US16: o orientador convida
        mvc.perform(get("/api/tccs/{id}/banca/avaliadores-disponiveis", tccId).header(USUARIO, jorge))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItems((int) ricardo, (int) julia, (int) claudia)));
        convidar(tccId, marina, ricardo).andExpect(status().isForbidden());
        convidar(tccId, jorge, ricardo, julia)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convites.length()").value(2))
                .andExpect(jsonPath("$.convites[*].situacao", hasItem("PENDENTE")));
        convidar(tccId, jorge, ricardo).andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/tccs/{id}/banca/avaliadores-disponiveis", tccId).header(USUARIO, jorge))
                .andExpect(jsonPath("$[*].id", not(hasItem((int) ricardo))));

        // ---------------------------------------------------------- US17: aceitar ou recusar
        mvc.perform(get("/api/minhas-bancas").header(USUARIO, ricardo))
                .andExpect(jsonPath("$[?(@.tccId == " + tccId + ")].meuPapel", hasItem("CONVIDADO")));
        long conviteRicardo = idDoMeuConvite(ricardo, tccId);
        long conviteJulia = idDoMeuConvite(julia, tccId);

        responder(conviteRicardo, claudia, true).andExpect(status().isForbidden()); // convite de outra pessoa
        responder(conviteRicardo, ricardo, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meuPapel").value("MEMBRO"))
                .andExpect(jsonPath("$.podeConvidar").value(true));
        mvc.perform(post("/api/convites-banca/{id}/resposta", conviteJulia)
                        .header(USUARIO, julia)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"aceitar\": false}"))
                .andExpect(status().isUnprocessableEntity()); // recusar exige o motivo
        responder(conviteJulia, julia, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meuConvite.situacao").value("RECUSADO"));
        responder(conviteJulia, julia, true).andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/tccs/{id}/banca", tccId).header(USUARIO, julia)).andExpect(status().isForbidden());

        // o orientador vê a resposta e o motivo; o colega de banca, que não fez o convite, só a situação
        mvc.perform(get("/api/tccs/{id}/banca", tccId).header(USUARIO, jorge))
                .andExpect(jsonPath("$.convites[?(@.avaliador.id == " + julia + ")].motivoRecusa", hasItem("Estarei em viagem")))
                .andExpect(jsonPath("$.convites[?(@.avaliador.id == " + julia + ")].dataResposta", not(hasItem((Object) null))));
        mvc.perform(get("/api/tccs/{id}/banca", tccId).header(USUARIO, ricardo))
                .andExpect(jsonPath("$.convites[?(@.avaliador.id == " + julia + ")].motivoRecusa", hasItem((Object) null)));

        // ---------------------------------------------------------- US18: o membro convida outro professor
        convidar(tccId, julia, claudia).andExpect(status().isForbidden()); // recusou: não convida
        convidar(tccId, ricardo, claudia)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convites[?(@.avaliador.id == " + claudia + ")].convidadoPor",
                        hasItem("Dr. Ricardo Martins")));
        responder(idDoMeuConvite(claudia, tccId), claudia, true).andExpect(status().isOk());

        // US16: o orientador convida de novo quem recusou e cancela o convite
        convidar(tccId, jorge, julia).andExpect(status().isOk());
        mvc.perform(post("/api/convites-banca/{id}/cancelamento", conviteJulia).header(USUARIO, ricardo))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/convites-banca/{id}/cancelamento", conviteJulia).header(USUARIO, jorge))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convites[*].avaliador.id", not(hasItem((int) julia))));

        // ---------------------------------------------------------- encaminhamento à banca (US14)
        avaliar(tccId, ricardo, "8.5", "Antes do encaminhamento").andExpect(status().isUnprocessableEntity());
        agendar(tccId, jorge, agora().plusDays(1)).andExpect(status().isUnprocessableEntity()); // falta encaminhar
        mvc.perform(post("/api/tccs/{id}/versao-final/encaminhamento", tccId)
                        .header(USUARIO, jorge)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observacoes\": \"Defesa na sexta\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avaliadores.length()").value(2));

        // ---------------------------------------------------------- US19: a avaliação abre no horário agendado
        avaliar(tccId, ricardo, "8.5", "Sem agendamento").andExpect(status().isUnprocessableEntity());
        agendar(tccId, ricardo, agora().plusDays(1)).andExpect(status().isForbidden());
        agendar(tccId, marina, agora().plusDays(1)).andExpect(status().isForbidden());
        agendar(tccId, jorge, agora().minusDays(1)).andExpect(status().isUnprocessableEntity());
        agendar(tccId, jorge, agora().plusDays(1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.podeAvaliar").value(false))
                .andExpect(jsonPath("$.segundosParaAvaliacao").isNumber());
        avaliar(tccId, ricardo, "8.5", "Antes da hora").andExpect(status().isUnprocessableEntity());
        avaliar(tccId, jorge, "8.5", "Antes da hora").andExpect(status().isUnprocessableEntity());
        agendar(tccId, jorge, minutoAtual())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.podeAvaliar").value(true));
        mvc.perform(get("/api/notificacoes").header(USUARIO, aluno))
                .andExpect(jsonPath("$.itens[*].tipoEvento", hasItem("APRESENTACAO_AGENDADA")));

        // ---------------------------------------------------------- US19: registrar nota e mensagem
        avaliar(tccId, ricardo, "11", "Nota inválida").andExpect(status().isBadRequest());
        avaliar(tccId, ricardo, "8.25", "Duas casas").andExpect(status().isUnprocessableEntity());
        avaliar(tccId, julia, "9", "Não sou da banca").andExpect(status().isForbidden());
        avaliar(tccId, ricardo, "8.5", "Metodologia clara; revisar a conclusão.")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minhaAvaliacao.nota").value(8.5))
                .andExpect(jsonPath("$.minhaAvaliacao.encerrada").value(false));
        agendar(tccId, jorge, agora().plusDays(2)).andExpect(status().isUnprocessableEntity()); // já começou
        // o orientador consulta a avaliação salva; o colega de banca vê só a situação
        mvc.perform(get("/api/tccs/{id}/banca", tccId).header(USUARIO, jorge))
                .andExpect(jsonPath("$.membros[?(@.id == " + ricardo + ")].situacaoAvaliacao", hasItem("REGISTRADA")))
                .andExpect(jsonPath("$.membros[?(@.id == " + ricardo + ")].nota", hasItem(8.5)));
        mvc.perform(get("/api/tccs/{id}/banca", tccId).header(USUARIO, claudia))
                .andExpect(jsonPath("$.membros[?(@.id == " + ricardo + ")].nota", hasItem((Object) null)))
                .andExpect(jsonPath("$.membros[?(@.id == " + ricardo + ")].mensagem", hasItem((Object) null)));

        // ---------------------------------------------------------- US20: encerrar
        encerrar(tccId, ricardo).andExpect(status().isOk()).andExpect(jsonPath("$.minhaAvaliacao.encerrada").value(true));
        encerrar(tccId, ricardo).andExpect(status().isUnprocessableEntity());
        avaliar(tccId, ricardo, "10", "Mudei de ideia").andExpect(status().isUnprocessableEntity());
        encerrar(tccId, claudia).andExpect(status().isUnprocessableEntity()); // sem nota registrada
        mvc.perform(get("/api/tccs/{id}/banca", tccId).header(USUARIO, jorge))
                .andExpect(jsonPath("$.membros[?(@.id == " + ricardo + ")].nota", hasItem(8.5)))
                .andExpect(jsonPath("$.avaliacaoConcluida").value(false));
        mvc.perform(get("/api/notificacoes").header(USUARIO, jorge))
                .andExpect(jsonPath("$.itens[*].tipoEvento", hasItem("AVALIACAO_ENCERRADA")));

        avaliar(tccId, claudia, "9", "Bom trabalho").andExpect(status().isOk());
        encerrar(tccId, claudia).andExpect(status().isOk());
        mvc.perform(put("/api/tccs/{id}", tccId)
                        .header(USUARIO, jorge)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tema\": \"Tema da Sprint 7\", \"situacao\": \"CONCLUIDO\"}"))
                .andExpect(status().isUnprocessableEntity()); // falta a avaliação do orientador

        divulgar(tccId, jorge, "Cedo demais").andExpect(status().isUnprocessableEntity());
        avaliar(tccId, jorge, "9.5", "Excelente evolução").andExpect(status().isOk());
        encerrar(tccId, jorge)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avaliacaoConcluida").value(true))
                .andExpect(jsonPath("$.media").value(9.0))
                .andExpect(jsonPath("$.podeDivulgar").value(true));

        // ---------------------------------------------------------- US21: divulgar o resultado
        mvc.perform(get("/api/meu-tcc").header(USUARIO, aluno))
                .andExpect(jsonPath("$.resultado").doesNotExist()); // nada antes da divulgação
        mvc.perform(get("/api/tccs/{id}/banca", tccId).header(USUARIO, aluno)).andExpect(status().isForbidden());
        divulgar(tccId, ricardo, "Não sou o orientador").andExpect(status().isForbidden());
        divulgar(tccId, jorge, " ").andExpect(status().isBadRequest());
        divulgar(tccId, jorge, "Parabéns pela defesa!")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultado.notaFinal").value(9.0))
                .andExpect(jsonPath("$.resultado.dataDivulgacao").exists());
        divulgar(tccId, jorge, "Outra vez").andExpect(status().isUnprocessableEntity());
        convidar(tccId, jorge, julia).andExpect(status().isUnprocessableEntity()); // banca encerrada

        mvc.perform(get("/api/meu-tcc").header(USUARIO, aluno))
                .andExpect(jsonPath("$.resultado.notaFinal").value(9.0))
                .andExpect(jsonPath("$.resultado.mensagem").value("Parabéns pela defesa!"));
        // nenhuma resposta que o aluno pode ler traz nota ou comentário individual, nem o motivo da recusa
        for (String rota : List.of("/api/meu-tcc", "/api/tccs/" + tccId, "/api/tccs/" + tccId + "/historico", "/api/notificacoes")) {
            mvc.perform(get(rota).header(USUARIO, aluno))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("Metodologia clara"))))
                    .andExpect(content().string(not(containsString("Excelente evolu"))))
                    .andExpect(content().string(not(containsString("Estarei em viagem"))))
                    .andExpect(content().string(not(containsString("8,5"))))
                    .andExpect(content().string(not(containsString("9,5"))));
        }
        mvc.perform(get("/api/notificacoes").header(USUARIO, aluno))
                .andExpect(jsonPath("$.itens[*].tipoEvento", hasItem("RESULTADO_DIVULGADO")));

        mvc.perform(put("/api/tccs/{id}", tccId)
                        .header(USUARIO, jorge)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tema\": \"Tema da Sprint 7\", \"situacao\": \"CONCLUIDO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CONCLUIDO"));
        mvc.perform(get("/api/tccs/{id}/historico", tccId).header(USUARIO, jorge))
                .andExpect(jsonPath("$[*].tipo", hasItems("BANCA_CONVITE_ENVIADO", "BANCA_CONVITE_ACEITO",
                        "BANCA_CONVITE_RECUSADO", "BANCA_CONVITE_CANCELADO", "AVALIACAO_ENCERRADA",
                        "APRESENTACAO_AGENDADA", "RESULTADO_DIVULGADO")));
    }

    // ---------------------------------------------------------------- auxiliares

    private long tccComVersaoFinal(long professor, long aluno) throws Exception {
        String criado = mvc.perform(post("/api/tccs")
                        .header(USUARIO, professor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alunoId\": " + aluno + ", \"tema\": \"Tema da Sprint 7\", \"dataInicio\": \""
                                + LocalDate.now() + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long tccId = JsonPath.<Number>read(criado, "$.id").longValue();
        mvc.perform(multipart("/api/tccs/{id}/versao-final", tccId)
                        .file(new MockMultipartFile("arquivo", "final.pdf", "application/pdf", "%PDF-1.4".getBytes()))
                        .header(USUARIO, aluno))
                .andExpect(status().isOk());
        return tccId;
    }

    private ResultActions convidar(long tccId, long usuario, long... avaliadores) throws Exception {
        StringBuilder ids = new StringBuilder();
        for (long id : avaliadores) {
            ids.append(ids.isEmpty() ? "" : ", ").append(id);
        }
        return mvc.perform(post("/api/tccs/{id}/banca/convites", tccId)
                .header(USUARIO, usuario)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"avaliadoresIds\": [" + ids + "]}"));
    }

    private ResultActions responder(long conviteId, long usuario, boolean aceitar) throws Exception {
        return mvc.perform(post("/api/convites-banca/{id}/resposta", conviteId)
                .header(USUARIO, usuario)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"aceitar\": " + aceitar + ", \"motivo\": \"Estarei em viagem\"}"));
    }

    private static LocalDateTime agora() {
        return LocalDateTime.now(ZoneId.of("America/Sao_Paulo")).withNano(0);
    }

    /** O agendamento vale por minuto: perto da virada, espera o próximo para o horário não ficar no passado. */
    private static LocalDateTime minutoAtual() throws InterruptedException {
        LocalDateTime agora = LocalDateTime.now(ZoneId.of("America/Sao_Paulo"));
        if (agora.getSecond() >= 57) {
            Thread.sleep((61 - agora.getSecond()) * 1000L);
            agora = LocalDateTime.now(ZoneId.of("America/Sao_Paulo"));
        }
        return agora.truncatedTo(ChronoUnit.MINUTES);
    }

    private ResultActions agendar(long tccId, long usuario, LocalDateTime dataHora) throws Exception {
        return mvc.perform(put("/api/tccs/{id}/banca/apresentacao", tccId)
                .header(USUARIO, usuario)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"dataHora\": \"" + dataHora + "\"}"));
    }

    private ResultActions divulgar(long tccId, long usuario, String mensagem) throws Exception {
        return mvc.perform(post("/api/tccs/{id}/banca/resultado", tccId)
                .header(USUARIO, usuario)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"mensagem\": \"" + mensagem + "\"}"));
    }

    private ResultActions avaliar(long tccId, long usuario, String nota, String mensagem) throws Exception {
        return mvc.perform(put("/api/tccs/{id}/banca/minha-avaliacao", tccId)
                .header(USUARIO, usuario)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nota\": " + nota + ", \"mensagem\": \"" + mensagem + "\"}"));
    }

    private ResultActions encerrar(long tccId, long usuario) throws Exception {
        RequestBuilder requisicao = post("/api/tccs/{id}/banca/minha-avaliacao/encerramento", tccId).header(USUARIO, usuario);
        return mvc.perform(requisicao);
    }

    private long idDoMeuConvite(long avaliador, long tccId) throws Exception {
        String bancas = mvc.perform(get("/api/minhas-bancas").header(USUARIO, avaliador))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(bancas, "$[?(@.tccId == " + tccId + ")].meuConvite.id");
        return ids.get(0).longValue();
    }

    private long cadastrarAluno(String matricula) throws Exception {
        String resposta = mvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Aluno Sprint 7 " + matricula + "\", \"matricula\": \"" + matricula
                                + "\", \"curso\": \"Ciência da Computação\", \"email\": \"" + matricula
                                + "@aluno.uvv.br\", \"senha\": \"123456\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(resposta, "$.id").longValue();
    }

    private long login(String matricula) throws Exception {
        String resposta = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricula\": \"" + matricula + "\", \"senha\": \"123456\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(resposta, "$.id").longValue();
    }
}
