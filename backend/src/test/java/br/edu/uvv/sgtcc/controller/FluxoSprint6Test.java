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

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

        String entrega = mvc.perform(post("/api/tccs/{id}/entregas", tccId).header(USUARIO, origem)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo":"Capítulo inicial","prazo":"%s"}
                                """.formatted(LocalDate.now().plusDays(7))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int entregaId = JsonPath.read(entrega, "$.id");
        byte[] trabalho = "%PDF-1.4 trabalho".getBytes(StandardCharsets.UTF_8);
        byte[] revisado = "%PDF-1.4 revisado".getBytes(StandardCharsets.UTF_8);
        String envio = mvc.perform(multipart("/api/entregas/{id}/envios", entregaId)
                        .file(new MockMultipartFile("arquivo", "capitulo.pdf", "application/pdf", trabalho))
                        .param("acao", "REVISAO")
                        .header(USUARIO, aluno))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int envioId = JsonPath.read(envio, "$.envios[0].id");
        String revisao = mvc.perform(multipart("/api/entregas/{id}/revisao", entregaId)
                        .file(new MockMultipartFile("documento", "anotacoes.pdf", "application/pdf", revisado))
                        .param("resultado", "CORRECAO_NECESSARIA")
                        .param("parecer", "A metodologia precisa de revisão.")
                        .param("correcoes", "Detalhar os critérios de seleção.")
                        .header(USUARIO, origem))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int revisaoId = JsonPath.read(revisao, "$.envios[0].revisao.id");

        mvc.perform(transferir(tccId, origem, destino, "Mudança de linha de pesquisa"))
                .andExpect(status().isNoContent());
        mvc.perform(transferir(tccId, origem, destino, "Repetição")).andExpect(status().isForbidden());
        mvc.perform(get("/api/orientandos").header(USUARIO, origem))
                .andExpect(jsonPath("$[*].id", not(hasItem(tccId))));
        mvc.perform(get("/api/orientandos").header(USUARIO, destino))
                .andExpect(jsonPath("$[*].id", hasItem(tccId)));
        mvc.perform(get("/api/meu-tcc").header(USUARIO, aluno))
                .andExpect(jsonPath("$.id").value(tccId))
                .andExpect(jsonPath("$.orientador.id").value(destino))
                .andExpect(jsonPath("$.orientador.nome").value("Marina Lopes Andrade"));
        mvc.perform(get("/api/tccs/{id}", tccId).header(USUARIO, destino))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entregas[0].id").value(entregaId))
                .andExpect(jsonPath("$.entregas[0].envios[0].id").value(envioId))
                .andExpect(jsonPath("$.entregas[0].envios[0].revisao.parecer").value("A metodologia precisa de revisão."))
                .andExpect(jsonPath("$.entregas[0].envios[0].revisao.correcao").value("Detalhar os critérios de seleção."));
        mvc.perform(get("/api/envios/{id}/arquivo", envioId).header(USUARIO, destino))
                .andExpect(status().isOk()).andExpect(content().bytes(trabalho));
        mvc.perform(get("/api/revisoes/{id}/documento", revisaoId).header(USUARIO, destino))
                .andExpect(status().isOk()).andExpect(content().bytes(revisado));
        mvc.perform(get("/api/revisoes/{id}/documento", revisaoId).header(USUARIO, origem))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/tccs/{id}/historico", tccId).header(USUARIO, origem))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/tccs/{id}/historico", tccId).header(USUARIO, destino))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipo").value("ORIENTACAO_TRANSFERIDA"))
                .andExpect(jsonPath("$[0].descricao", containsString("Mudança de linha de pesquisa")))
                .andExpect(jsonPath("$[0].autor", containsString("Jorge")))
                .andExpect(jsonPath("$[1].tipo").value("CORRECAO_SOLICITADA"))
                .andExpect(jsonPath("$[1].autor", containsString("Jorge")))
                .andExpect(jsonPath("$[*].tipo", hasItem("TCC_CADASTRADO")));
        mvc.perform(get("/api/notificacoes").header(USUARIO, aluno))
                .andExpect(jsonPath("$.itens[0].mensagem", containsString("Marina Lopes Andrade")))
                .andExpect(jsonPath("$.itens[0].tipoEvento").value("ORIENTACAO_TRANSFERIDA"))
                .andExpect(jsonPath("$.itens[0].tccId").value(tccId))
                .andExpect(jsonPath("$.itens[0].lida").value(false));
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
