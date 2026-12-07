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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de integração da Sprint 5 (US01 Gerenciar TCC e US02 Visualizar orientandos).
 * Cria um aluno novo pelo cadastro público, então não depende dos dados de exemplo
 * além dos professores prof001/prof002 e de algum avaliador.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxoSprint5Test {

    private static final String USUARIO = "X-Usuario-Id";

    @Autowired
    private MockMvc mvc;

    @Test
    void cadastrarEditarReprovarEReabrirTcc() throws Exception {
        long professor = login("prof001");
        long aluno = cadastrarAluno("2025050001");
        String hoje = LocalDate.now().toString();

        // o aluno novo aparece entre os alunos sem TCC
        mvc.perform(get("/api/alunos-sem-tcc").header(USUARIO, professor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem((int) aluno)));

        // validações do cadastro
        mvc.perform(cadastrarTcc(professor, aluno, "", hoje)).andExpect(status().isBadRequest());
        mvc.perform(cadastrarTcc(professor, aluno, "Tema", LocalDate.now().plusDays(1).toString()))
                .andExpect(status().isUnprocessableEntity());

        // US01 — cadastra o TCC
        String criado = mvc.perform(cadastrarTcc(professor, aluno, "Sistema de Reserva de Laboratórios", hoje))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.situacao").value("EM_ANDAMENTO"))
                .andExpect(jsonPath("$.orientador.id").value((int) professor))
                .andReturn().getResponse().getContentAsString();
        long tccId = JsonPath.<Number>read(criado, "$.id").longValue();

        // um aluno só pode ter um TCC em andamento
        mvc.perform(cadastrarTcc(professor, aluno, "Outro tema", hoje)).andExpect(status().isUnprocessableEntity());
        mvc.perform(get("/api/alunos-sem-tcc").header(USUARIO, professor))
                .andExpect(jsonPath("$[*].id", not(hasItem((int) aluno))));

        // o aluno vê o TCC; o professor o vê na lista de orientandos (US02)
        mvc.perform(get("/api/meu-tcc").header(USUARIO, aluno))
                .andExpect(jsonPath("$.tema").value("Sistema de Reserva de Laboratórios"));
        mvc.perform(get("/api/orientandos").header(USUARIO, professor))
                .andExpect(jsonPath("$[?(@.id == " + tccId + ")].comPendencias").value(false))
                .andExpect(jsonPath("$[?(@.id == " + tccId + ")].entregasAtrasadas").value(0));

        // outra orientadora não pode editar
        long marina = login("prof002");
        mvc.perform(editar(tccId, marina, "Tema", "EM_ANDAMENTO", null)).andExpect(status().isForbidden());

        // US01 — edita o tema
        mvc.perform(editar(tccId, professor, "Sistema Web de Reserva de Laboratórios", "EM_ANDAMENTO", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tema").value("Sistema Web de Reserva de Laboratórios"));
        mvc.perform(get("/api/tccs/{id}/historico", tccId).header(USUARIO, professor))
                .andExpect(jsonPath("$[0].tipo").value("TEMA_ALTERADO"));

        // concluir sem banca é recusado; reprovar exige motivo
        mvc.perform(editar(tccId, professor, "Sistema Web de Reserva de Laboratórios", "CONCLUIDO", null))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(editar(tccId, professor, "Sistema Web de Reserva de Laboratórios", "REPROVADO", null))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(editar(tccId, professor, "Sistema Web de Reserva de Laboratórios", "REPROVADO", "Aluno trancou"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("REPROVADO"));

        // TCC reprovado não recebe entregas
        mvc.perform(post("/api/tccs/{id}/entregas", tccId)
                        .header(USUARIO, professor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\": \"Entrega 01\", \"prazo\": \"" + LocalDate.now().plusDays(5) + "\"}"))
                .andExpect(status().isUnprocessableEntity());

        // reabrir exige motivo
        mvc.perform(editar(tccId, professor, "Sistema Web de Reserva de Laboratórios", "EM_ANDAMENTO", " "))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(editar(tccId, professor, "Sistema Web de Reserva de Laboratórios", "EM_ANDAMENTO", "Rematrícula"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("EM_ANDAMENTO"));
    }

    @Test
    void concluirTccDepoisDoEncaminhamentoABanca() throws Exception {
        long professor = login("prof001");
        long aluno = cadastrarAluno("2025050002");
        String criado = mvc.perform(cadastrarTcc(professor, aluno, "Tema para concluir", LocalDate.now().toString()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long tccId = JsonPath.<Number>read(criado, "$.id").longValue();

        // aluno envia a versão final; professor encaminha à banca
        mvc.perform(multipart("/api/tccs/{id}/versao-final", tccId)
                        .file(new MockMultipartFile("arquivo", "final.pdf", "application/pdf", "%PDF-1.4".getBytes()))
                        .header(USUARIO, aluno))
                .andExpect(status().isOk());

        // versão final aguardando o professor = pendência na lista de orientandos (US02)
        mvc.perform(get("/api/orientandos").header(USUARIO, professor))
                .andExpect(jsonPath("$[?(@.id == " + tccId + ")].comPendencias").value(true));

        String avaliadores = mvc.perform(get("/api/avaliadores").header(USUARIO, professor))
                .andReturn().getResponse().getContentAsString();
        long avaliador = JsonPath.<Number>read(avaliadores, "$[0].id").longValue();

        // Sprint 7: o avaliador é convidado, aceita e só então a versão final vai para a banca
        String banca = mvc.perform(post("/api/tccs/{id}/banca/convites", tccId)
                        .header(USUARIO, professor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"avaliadoresIds\": [" + avaliador + "]}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        java.util.List<Number> convite = JsonPath.read(banca, "$.convites[?(@.avaliador.id == " + avaliador + ")].id");
        mvc.perform(post("/api/convites-banca/{id}/resposta", convite.get(0).longValue())
                        .header(USUARIO, avaliador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"aceitar\": true}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/tccs/{id}/versao-final/encaminhamento", tccId)
                        .header(USUARIO, professor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mvc.perform(put("/api/tccs/{id}/banca/apresentacao", tccId)
                        .header(USUARIO, professor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataHora\": \"" + minutoAtual() + "\"}"))
                .andExpect(status().isOk());

        // sem as avaliações encerradas, não conclui
        mvc.perform(editar(tccId, professor, "Tema para concluir", "CONCLUIDO", "Aprovado pela banca"))
                .andExpect(status().isUnprocessableEntity());
        for (long membro : new long[]{professor, avaliador}) {
            mvc.perform(put("/api/tccs/{id}/banca/minha-avaliacao", tccId)
                            .header(USUARIO, membro)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nota\": 9.5, \"mensagem\": \"Trabalho aprovado\"}"))
                    .andExpect(status().isOk());
            mvc.perform(post("/api/tccs/{id}/banca/minha-avaliacao/encerramento", tccId).header(USUARIO, membro))
                    .andExpect(status().isOk());
        }

        mvc.perform(editar(tccId, professor, "Tema para concluir", "CONCLUIDO", "Aprovado pela banca"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CONCLUIDO"));
        mvc.perform(get("/api/tccs/{id}/historico", tccId).header(USUARIO, professor))
                .andExpect(jsonPath("$[0].tipo").value("TCC_CONCLUIDO"));
    }

    // ---------------------------------------------------------------- auxiliares

    /** O agendamento vale por minuto: perto da virada, espera o próximo para o horário não ficar no passado. */
    private static LocalDateTime minutoAtual() throws InterruptedException {
        LocalDateTime agora = LocalDateTime.now(ZoneId.of("America/Sao_Paulo"));
        if (agora.getSecond() >= 57) {
            Thread.sleep((61 - agora.getSecond()) * 1000L);
            agora = LocalDateTime.now(ZoneId.of("America/Sao_Paulo"));
        }
        return agora.truncatedTo(ChronoUnit.MINUTES);
    }

    private RequestBuilder cadastrarTcc(long professor, long aluno, String tema, String dataInicio) {
        return post("/api/tccs")
                .header(USUARIO, professor)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"alunoId\": " + aluno + ", \"tema\": \"" + tema + "\", \"dataInicio\": \"" + dataInicio + "\"}");
    }

    private RequestBuilder editar(long tccId, long professor, String tema, String situacao, String motivo) {
        String json = "{\"tema\": \"" + tema + "\", \"situacao\": \"" + situacao + "\""
                + (motivo != null ? ", \"motivo\": \"" + motivo + "\"" : "") + "}";
        return put("/api/tccs/{id}", tccId)
                .header(USUARIO, professor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json);
    }

    private long cadastrarAluno(String matricula) throws Exception {
        String resposta = mvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Aluno Sprint 5 " + matricula + "\", \"matricula\": \"" + matricula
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
