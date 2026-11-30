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

import java.util.List;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de integração (API + serviços + JPA + PostgreSQL) das três user stories da Sprint 3,
 * usando os dados de exemplo carregados na inicialização.
 * Cada teste usa uma entrega/TCC diferente para não depender da ordem de execução.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxoSprint3Test {

    private static final String USUARIO = "X-Usuario-Id";

    @Autowired
    private MockMvc mvc;

    // ------------------------------------------------------------------ US: aluno realizar uma entrega

    @Test
    void alunoEnviaEntregaPendenteParaRevisao() throws Exception {
        long aluno = login("202310001");
        long entregaId = idDaEntrega(aluno, 5); // "Entrega 05 - Implementação", PENDENTE

        mvc.perform(multipart("/api/entregas/{id}/envios", entregaId)
                        .file(arquivo("sprint3.pdf"))
                        .param("acao", "REVISAO")
                        .param("observacoes", "Código no repositório")
                        .header(USUARIO, aluno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("EM_REVISAO"))
                .andExpect(jsonPath("$.envios[0].versao").value(1))
                .andExpect(jsonPath("$.envios[0].id").isNumber())
                .andExpect(jsonPath("$.envios[0].nomeArquivo").value("sprint3.pdf"))
                .andExpect(jsonPath("$.envios[0].dataEnvio").exists());

        // não pode enviar de novo enquanto aguarda revisão
        mvc.perform(multipart("/api/entregas/{id}/envios", entregaId)
                        .file(arquivo("outra.pdf"))
                        .header(USUARIO, aluno))
                .andExpect(status().isUnprocessableEntity());

        // o orientador vê o envio e foi notificado
        long professor = login("prof001");
        long tccId = JsonPath.<Number>read(json(get("/api/meu-tcc"), aluno), "$.id").longValue();
        mvc.perform(get("/api/tccs/{id}", tccId).header(USUARIO, professor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entregas[4].situacao").value("EM_REVISAO"));
        mvc.perform(get("/api/notificacoes").header(USUARIO, professor))
                .andExpect(jsonPath("$.naoLidas").value(greaterThanOrEqualTo(1)));
    }

    @Test
    void alunoSalvaRascunhoEDepoisReenviaEntregaCorrigida() throws Exception {
        long aluno = login("202310001");
        long entregaId = idDaEntrega(aluno, 3); // "Entrega 03 - Protótipo", CORRECAO_SOLICITADA

        mvc.perform(multipart("/api/entregas/{id}/envios", entregaId)
                        .file(new MockMultipartFile("arquivo", "virus.exe", "application/octet-stream", new byte[]{1}))
                        .param("acao", "RASCUNHO")
                        .header(USUARIO, aluno))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(multipart("/api/entregas/{id}/envios", entregaId)
                        .file(arquivo("prototipo_v2.docx"))
                        .param("acao", "RASCUNHO")
                        .header(USUARIO, aluno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CORRECAO_SOLICITADA"))
                .andExpect(jsonPath("$.rascunho.nomeArquivo").value("prototipo_v2.docx"))
                .andExpect(jsonPath("$.rascunho.id").isNumber());

        // envia o rascunho salvo, sem anexar arquivo novo
        mvc.perform(multipart("/api/entregas/{id}/envios", entregaId)
                        .param("acao", "REVISAO")
                        .header(USUARIO, aluno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("EM_REVISAO"))
                .andExpect(jsonPath("$.envios.length()").value(2))
                .andExpect(jsonPath("$.envios[1].versao").value(2))
                .andExpect(jsonPath("$.rascunho").doesNotExist());
    }

    @Test
    void outroAlunoNaoPodeEnviarEntregaAlheia() throws Exception {
        long dono = login("202310001");
        long outro = login("202310004");
        long entregaId = idDaEntrega(dono, 5);

        mvc.perform(multipart("/api/entregas/{id}/envios", entregaId)
                        .file(arquivo("intruso.pdf"))
                        .header(USUARIO, outro))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ US: aluno encaminha versão final ao orientador

    @Test
    void alunoEncaminhaVersaoFinalAoOrientador() throws Exception {
        long aluno = login("202310001");
        long tccId = JsonPath.<Number>read(json(get("/api/meu-tcc"), aluno), "$.id").longValue();

        mvc.perform(multipart("/api/tccs/{id}/versao-final", tccId)
                        .file(arquivo("monografia.docx"))
                        .header(USUARIO, aluno))
                .andExpect(status().isUnprocessableEntity()); // versão final só em PDF

        mvc.perform(multipart("/api/tccs/{id}/versao-final", tccId)
                        .file(arquivo("monografia_final.pdf"))
                        .param("observacoes", "Versão final revisada")
                        .header(USUARIO, aluno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("ENVIADA_AO_ORIENTADOR"))
                .andExpect(jsonPath("$.nomeArquivo").value("monografia_final.pdf"))
                .andExpect(jsonPath("$.dataEnvioOrientador").exists());

        mvc.perform(get("/api/tccs/{id}/historico", tccId).header(USUARIO, aluno))
                .andExpect(jsonPath("$[0].tipo").value("VERSAO_FINAL_ENVIADA"));
    }

    // ------------------------------------------------------------------ US14: professor encaminha à banca

    @Test
    void orientadorEncaminhaVersaoFinalParaBanca() throws Exception {
        long professor = login("prof001");
        // Nos dados de exemplo, Ricardo aceitou o convite para a banca da Ana e o da Claudia está pendente.
        long tccAna = idDoOrientando(professor, "202310002"); // versão final ENVIADA_AO_ORIENTADOR

        mvc.perform(get("/api/tccs/{id}/versao-final/arquivo", tccAna).header(USUARIO, professor))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"));

        // Sprint 7: a banca vem dos convites aceitos
        mvc.perform(post("/api/tccs/{id}/versao-final/encaminhamento", tccAna)
                        .header(USUARIO, professor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observacoes\": \"Defesa em 30/11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("ENCAMINHADA_BANCA"))
                .andExpect(jsonPath("$.dataEncaminhamento").exists())
                .andExpect(jsonPath("$.avaliadores.length()").value(1));

        // o avaliador que aceitou recebe o trabalho
        long ricardo = login("aval001");
        mvc.perform(get("/api/trabalhos-recebidos").header(USUARIO, ricardo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tccId", hasItem((int) tccAna)));

        // a avaliadora que aceita depois do encaminhamento também recebe o trabalho e a notificação
        long claudia = login("aval003");
        List<Number> convites = JsonPath.read(json(get("/api/minhas-bancas"), claudia),
                "$[?(@.tccId == " + tccAna + ")].meuConvite.id");
        mvc.perform(post("/api/convites-banca/{id}/resposta", convites.get(0).longValue())
                        .header(USUARIO, claudia)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"aceitar\": true}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/trabalhos-recebidos").header(USUARIO, claudia))
                .andExpect(jsonPath("$[*].tccId", hasItem((int) tccAna)));
        mvc.perform(get("/api/notificacoes").header(USUARIO, claudia))
                .andExpect(jsonPath("$.naoLidas").value(greaterThanOrEqualTo(1)));

        // não pode encaminhar duas vezes
        mvc.perform(post("/api/tccs/{id}/versao-final/encaminhamento", tccAna)
                        .header(USUARIO, professor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void somenteOOrientadorDoTccPodeEncaminhar() throws Exception {
        long jorge = login("prof001");
        long marina = login("prof002");
        long tccAna = idDoOrientando(jorge, "202310002");

        mvc.perform(post("/api/tccs/{id}/versao-final/encaminhamento", tccAna)
                        .header(USUARIO, marina)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginInvalidoESemSessao() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricula\": \"202310001\", \"senha\": \"errada\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get("/api/meu-tcc")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ auxiliares

    private long login(String matricula) throws Exception {
        String resposta = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricula\": \"" + matricula + "\", \"senha\": \"123456\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(resposta, "$.id").longValue();
    }

    private String json(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder requisicao,
                        long usuario) throws Exception {
        return mvc.perform(requisicao.header(USUARIO, usuario))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private long idDaEntrega(long aluno, int numero) throws Exception {
        List<Number> ids = JsonPath.read(json(get("/api/meu-tcc"), aluno), "$.entregas[?(@.numero == " + numero + ")].id");
        return ids.get(0).longValue();
    }

    private long idDoOrientando(long professor, String matriculaAluno) throws Exception {
        List<Number> ids = JsonPath.read(json(get("/api/orientandos"), professor),
                "$[?(@.aluno.matricula == '" + matriculaAluno + "')].id");
        return ids.get(0).longValue();
    }

    private long idDoAvaliador(long usuario, String email) throws Exception {
        List<Number> ids = JsonPath.read(json(get("/api/avaliadores"), usuario), "$[?(@.email == '" + email + "')].id");
        return ids.get(0).longValue();
    }

    private static MockMultipartFile arquivo(String nome) {
        return new MockMultipartFile("arquivo", nome, "application/pdf", "%PDF-1.4 teste".getBytes());
    }
}
