package br.edu.uvv.sgtcc.controller;

import br.edu.uvv.sgtcc.dto.AgendamentoApresentacaoRequest;
import br.edu.uvv.sgtcc.dto.AvaliacaoBancaRequest;
import br.edu.uvv.sgtcc.dto.AvaliadorDTO;
import br.edu.uvv.sgtcc.dto.BancaDTO;
import br.edu.uvv.sgtcc.dto.ConviteBancaRequest;
import br.edu.uvv.sgtcc.dto.RespostaConviteRequest;
import br.edu.uvv.sgtcc.dto.ResultadoBancaRequest;
import br.edu.uvv.sgtcc.service.BancaService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Sprint 7 — banca avaliadora: convites (US16 a US18), avaliação (US19 e US20) e resultado (US21). */
@RestController
public class BancaController {

    private final BancaService bancaService;

    public BancaController(BancaService bancaService) {
        this.bancaService = bancaService;
    }

    @GetMapping("/api/tccs/{tccId}/banca")
    public BancaDTO consultar(@PathVariable Long tccId, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return bancaService.consultar(tccId, usuarioId);
    }

    @GetMapping("/api/tccs/{tccId}/banca/avaliadores-disponiveis")
    public List<AvaliadorDTO> disponiveis(@PathVariable Long tccId, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return bancaService.listarDisponiveis(tccId, usuarioId);
    }

    /** US16 e US18 — convida professores avaliadores para a banca. */
    @PostMapping("/api/tccs/{tccId}/banca/convites")
    public BancaDTO convidar(@PathVariable Long tccId, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                             @Valid @RequestBody ConviteBancaRequest request) {
        return bancaService.convidar(tccId, usuarioId, request);
    }

    /** US16 — o orientador cancela um convite pendente. */
    @PostMapping("/api/convites-banca/{conviteId}/cancelamento")
    public BancaDTO cancelar(@PathVariable Long conviteId, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return bancaService.cancelarConvite(conviteId, usuarioId);
    }

    /** US17 — o avaliador aceita ou recusa o convite (a recusa exige o motivo). */
    @PostMapping("/api/convites-banca/{conviteId}/resposta")
    public BancaDTO responder(@PathVariable Long conviteId, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                              @Valid @RequestBody RespostaConviteRequest request) {
        return bancaService.responderConvite(conviteId, usuarioId, request);
    }

    /** US19 — agenda a apresentação; a avaliação da banca abre nesse horário. */
    @PutMapping("/api/tccs/{tccId}/banca/apresentacao")
    public BancaDTO agendar(@PathVariable Long tccId, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                            @Valid @RequestBody AgendamentoApresentacaoRequest request) {
        return bancaService.agendarApresentacao(tccId, usuarioId, request);
    }

    /** US21 — divulga ao aluno a nota final e a mensagem do orientador. */
    @PostMapping("/api/tccs/{tccId}/banca/resultado")
    public BancaDTO divulgar(@PathVariable Long tccId, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                             @Valid @RequestBody ResultadoBancaRequest request) {
        return bancaService.divulgarResultado(tccId, usuarioId, request);
    }

    /** US19 — registra ou corrige a nota e a mensagem do usuário logado. */
    @PutMapping("/api/tccs/{tccId}/banca/minha-avaliacao")
    public BancaDTO avaliar(@PathVariable Long tccId, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                            @Valid @RequestBody AvaliacaoBancaRequest request) {
        return bancaService.registrarAvaliacao(tccId, usuarioId, request);
    }

    /** US20 — encerra a avaliação do usuário logado. */
    @PostMapping("/api/tccs/{tccId}/banca/minha-avaliacao/encerramento")
    public BancaDTO encerrar(@PathVariable Long tccId, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return bancaService.encerrarAvaliacao(tccId, usuarioId);
    }

    /** Tela do avaliador: convites pendentes e bancas de que participa. */
    @GetMapping("/api/minhas-bancas")
    public List<BancaDTO> minhasBancas(@RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return bancaService.listarBancasDoAvaliador(usuarioId);
    }
}
