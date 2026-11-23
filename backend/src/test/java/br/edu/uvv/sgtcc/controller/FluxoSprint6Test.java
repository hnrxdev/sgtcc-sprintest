package br.edu.uvv.sgtcc.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxoSprint6Test {

    private static final String USUARIO = "X-Usuario-Id";

    @Autowired
    private MockMvc mvc;

    @Test
    void transfereMesmoTccERegistraMotivoNoHistorico() throws Exception {
        int origem = login("prof001");
        int destino = login("prof002");
        int avaliador = login("aval001");
        String cadastro = mvc.perform(post("/api/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Aluno Sprint 6","matricula":"2026060001","curso":"Ciência da Computação",
                                 "email":"sprint6@aluno.uvv.br","senha":"123456"}
                                """))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int aluno = JsonPath.read(cadastro, "$.id");
        String tcc = mvc.perform(post("/api/tccs").header(USUARIO, origem)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"alunoId":%d,"tema":"TCC para transferência","dataInicio":"%s"}
                                """.formatted(aluno, LocalDate.now())))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int tccId = JsonPath.read(tcc, "$.id");

        mvc.perform(get("/api/tccs/{id}/orientadores-disponiveis", tccId).header(USUARIO, origem))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(destino)))
                .andExpect(jsonPath("$[*].id", not(hasItem(origem))))
                .andExpect(jsonPath("$[*].id", not(hasItem(avaliador))));
        mvc.perform(transferir(tccId, destino, origem, "Troca indevida")).andExpect(status().isForbidden());
        mvc.perform(transferir(tccId, origem, destino, " ")).andExpect(status().isBadRequest());
        mvc.perform(transferir(tccId, origem, origem, "Mesmo orientador")).andExpect(status().isUnprocessableEntity());
        mvc.perform(transferir(tccId, origem, avaliador, "Perfil inválido")).andExpect(status().isUnprocessableEntity());

        mvc.perform(transferir(tccId, origem, destino, "Mudança de linha de pesquisa"))
                .andExpect(status().isNoContent());
        mvc.perform(transferir(tccId, origem, destino, "Repetição")).andExpect(status().isForbidden());
        mvc.perform(get("/api/orientandos").header(USUARIO, origem))
                .andExpect(jsonPath("$[*].id", not(hasItem(tccId))));
        mvc.perform(get("/api/orientandos").header(USUARIO, destino))
                .andExpect(jsonPath("$[*].id", hasItem(tccId)));
        mvc.perform(get("/api/meu-tcc").header(USUARIO, aluno))
                .andExpect(jsonPath("$.id").value(tccId))
                .andExpect(jsonPath("$.orientador.id").value(destino));
        mvc.perform(get("/api/tccs/{id}/historico", tccId).header(USUARIO, origem))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/tccs/{id}/historico", tccId).header(USUARIO, destino))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("ORIENTACAO_TRANSFERIDA"))
                .andExpect(jsonPath("$[0].descricao", containsString("Mudança de linha de pesquisa")))
                .andExpect(jsonPath("$[0].autor", containsString("Jorge")))
                .andExpect(jsonPath("$[1].tipo").value("TCC_CADASTRADO"));
        mvc.perform(get("/api/notificacoes").header(USUARIO, aluno))
                .andExpect(jsonPath("$.itens[0].mensagem", containsString("novo orientador")));
        mvc.perform(get("/api/notificacoes").header(USUARIO, destino))
                .andExpect(jsonPath("$.itens[0].tccId").value(tccId));
    }

    private RequestBuilder transferir(int tccId, int origem, int destino, String motivo) {
        return post("/api/tccs/{id}/transferencia-orientacao", tccId)
                .header(USUARIO, origem)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"novoOrientadorId":%d,"motivo":"%s"}
                        """.formatted(destino, motivo));
    }

    private int login(String matricula) throws Exception {
        String resposta = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricula":"%s","senha":"123456"}
                                """.formatted(matricula)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.id");
    }
}
