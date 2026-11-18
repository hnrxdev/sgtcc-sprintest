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
import java.util.List;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de integração da Sprint 4: o professor solicita uma entrega, o aluno envia,
 * o professor pede correções, o aluno reenvia e o professor conclui.
 * Cria os próprios dados (só depende dos usuários de exemplo existirem).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FluxoSprint4Test {

    private static final String USUARIO = "X-Usuario-Id";

    @Autowired
    private MockMvc mvc;

    @Test
    void cicloCompletoSolicitarRevisarCorrigirEConcluir() throws Exception {
        long professor = login("prof001");
        long aluno = login("202310004"); // Rafael, orientado pelo prof001
        long tccId = idDoOrientando(professor, "202310004");
        String prazo = LocalDate.now().plusDays(15).toString();

        // US03 — professor solicita a entrega
        String criada = mvc.perform(post("/api/tccs/{id}/entregas", tccId)
                        .header(USUARIO, professor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\": \"Entrega 99 - Teste Sprint 4\", \"descricao\": \"Metodologia\", "
                                + "\"prazo\": \"" + prazo + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("PENDENTE"))
                .andExpect(jsonPath("$.prazo").value(prazo))
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn().getResponse().getContentAsString();
        long entregaId = JsonPath.<Number>read(criada, "$.id").longValue();

        // o aluno vê a entrega solicitada e foi notificado
        mvc.perform(get("/api/meu-tcc").header(USUARIO, aluno))
                .andExpect(jsonPath("$.entregas[?(@.id == " + entregaId + ")].situacao").value("PENDENTE"));
        mvc.perform(get("/api/notificacoes").header(USUARIO, aluno))
                .andExpect(jsonPath("$.naoLidas").value(greaterThanOrEqualTo(1)));

        // não dá para revisar antes do envio
        mvc.perform(revisao(entregaId, professor, "APROVADO", "Ok", null, null))
                .andExpect(status().isUnprocessableEntity());

        // aluno envia
        mvc.perform(multipart("/api/entregas/{id}/envios", entregaId)
                        .file(arquivo("arquivo", "metodologia.pdf"))
                        .param("acao", "REVISAO")
                        .header(USUARIO, aluno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("EM_REVISAO"));

        // US07 — correção sem descrição é recusada
        mvc.perform(revisao(entregaId, professor, "CORRECAO_NECESSARIA", "Precisa ajustar", null, null))
                .andExpect(status().isUnprocessableEntity());

        // US06 + US07 — professor revisa e pede correções, anexando o documento revisado
        String revisada = mvc.perform(revisao(entregaId, professor, "CORRECAO_NECESSARIA", "Precisa ajustar",
                        "Detalhar a amostra", arquivo("documento", "metodologia-revisada.pdf")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CORRECAO_SOLICITADA"))
                .andExpect(jsonPath("$.envios[0].revisao.correcao").value("Detalhar a amostra"))
                .andExpect(jsonPath("$.envios[0].revisao.nomeArquivoRevisado").value("metodologia-revisada.pdf"))
                .andReturn().getResponse().getContentAsString();
        long revisaoId = JsonPath.<Number>read(revisada, "$.envios[0].revisao.id").longValue();

        // o aluno baixa o documento revisado
        mvc.perform(get("/api/revisoes/{id}/documento", revisaoId).header(USUARIO, aluno))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"));

        // aluno reenvia (US08) e professor aprova → entrega concluída (US09)
        mvc.perform(multipart("/api/entregas/{id}/envios", entregaId)
                        .file(arquivo("arquivo", "metodologia-v2.pdf"))
                        .header(USUARIO, aluno))
                .andExpect(jsonPath("$.envios[1].versao").value(2));
        mvc.perform(revisao(entregaId, professor, "APROVADO", "Correções atendidas.", null, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CONCLUIDA"))
                .andExpect(jsonPath("$.envios[1].revisao.resultado").value("APROVADO"));

        // não revisa entrega concluída
        mvc.perform(revisao(entregaId, professor, "APROVADO", "De novo", null, null))
                .andExpect(status().isUnprocessableEntity());

        // histórico registra a conclusão
        mvc.perform(get("/api/tccs/{id}/historico", tccId).header(USUARIO, professor))
                .andExpect(jsonPath("$[0].tipo").value("REVISAO_APROVADA"));
    }

    @Test
    void validacoesEPermissoesDaSolicitacao() throws Exception {
        long jorge = login("prof001");
        long marina = login("prof002");
        long aluno = login("202310004");
        long tccId = idDoOrientando(jorge, "202310004");
        String futuro = LocalDate.now().plusDays(10).toString();

        // outra orientadora não pode solicitar entrega neste TCC
        mvc.perform(solicitar(tccId, marina, "Entrega X", futuro)).andExpect(status().isForbidden());
        // aluno não pode solicitar entrega
        mvc.perform(solicitar(tccId, aluno, "Entrega X", futuro)).andExpect(status().isForbidden());
        // título obrigatório
        mvc.perform(solicitar(tccId, jorge, "", futuro)).andExpect(status().isBadRequest());
        // prazo no passado
        mvc.perform(solicitar(tccId, jorge, "Entrega X", LocalDate.now().minusDays(1).toString()))
                .andExpect(status().isUnprocessableEntity());
    }

    // ---------------------------------------------------------------- auxiliares

    private RequestBuilder solicitar(long tccId, long usuario, String titulo, String prazo) {
        return post("/api/tccs/{id}/entregas", tccId)
                .header(USUARIO, usuario)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\": \"" + titulo + "\", \"prazo\": \"" + prazo + "\"}");
    }

    private RequestBuilder revisao(long entregaId, long professor, String resultado, String parecer,
                                                  String correcoes, MockMultipartFile documento) {
        var requisicao = multipart("/api/entregas/{id}/revisao", entregaId);
        if (documento != null) {
            requisicao.file(documento);
        }
        requisicao.param("resultado", resultado);
        requisicao.param("parecer", parecer);
        if (correcoes != null) {
            requisicao.param("correcoes", correcoes);
        }
        requisicao.header(USUARIO, professor);
        return requisicao;
    }

    private long login(String matricula) throws Exception {
        String resposta = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"matricula\": \"" + matricula + "\", \"senha\": \"123456\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(resposta, "$.id").longValue();
    }

    private long idDoOrientando(long professor, String matriculaAluno) throws Exception {
        String json = mvc.perform(get("/api/orientandos").header(USUARIO, professor))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(json, "$[?(@.aluno.matricula == '" + matriculaAluno + "')].id");
        return ids.get(0).longValue();
    }

    private static MockMultipartFile arquivo(String campo, String nome) {
        return new MockMultipartFile(campo, nome, "application/pdf", "%PDF-1.4 teste".getBytes());
    }
}
