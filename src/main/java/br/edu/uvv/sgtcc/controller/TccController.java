package br.edu.uvv.sgtcc.controller;

import br.edu.uvv.sgtcc.dto.EncaminhamentoBancaRequest;
import br.edu.uvv.sgtcc.dto.HistoricoDTO;
import br.edu.uvv.sgtcc.dto.TccDetalheDTO;
import br.edu.uvv.sgtcc.dto.TccResumoDTO;
import br.edu.uvv.sgtcc.dto.VersaoFinalDTO;
import br.edu.uvv.sgtcc.service.TccService;
import br.edu.uvv.sgtcc.service.VersaoFinalService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
public class TccController {

    private final TccService tccService;
    private final VersaoFinalService versaoFinalService;

    public TccController(TccService tccService, VersaoFinalService versaoFinalService) {
        this.tccService = tccService;
        this.versaoFinalService = versaoFinalService;
    }

    /** Dashboard do aluno. */
    @GetMapping("/api/meu-tcc")
    public TccDetalheDTO meuTcc(@RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return tccService.buscarTccDoAluno(usuarioId);
    }

    /** Lista de orientandos do professor logado. */
    @GetMapping("/api/orientandos")
    public List<TccResumoDTO> orientandos(@RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return tccService.listarOrientandos(usuarioId);
    }

    @GetMapping("/api/tccs/{tccId}")
    public TccDetalheDTO detalhe(@PathVariable Long tccId, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return tccService.buscarDetalhe(tccId, usuarioId);
    }

    @GetMapping("/api/tccs/{tccId}/historico")
    public List<HistoricoDTO> historico(@PathVariable Long tccId,
                                        @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return tccService.historico(tccId, usuarioId);
    }

    /** Sprint 3 — aluno encaminha a versão final (PDF) para o orientador. */
    @PostMapping(value = "/api/tccs/{tccId}/versao-final", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public VersaoFinalDTO enviarVersaoFinal(@PathVariable Long tccId,
                                            @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                                            @RequestParam(value = "arquivo", required = false) MultipartFile arquivo,
                                            @RequestParam(value = "observacoes", required = false) String observacoes) {
        return versaoFinalService.enviarAoOrientador(tccId, usuarioId, arquivo, observacoes);
    }

    /** Sprint 3 / US14 — orientador encaminha a versão final para a banca. */
    @PostMapping("/api/tccs/{tccId}/versao-final/encaminhamento")
    public VersaoFinalDTO encaminharParaBanca(@PathVariable Long tccId,
                                              @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                                              @Valid @RequestBody EncaminhamentoBancaRequest request) {
        return versaoFinalService.encaminharParaBanca(tccId, usuarioId, request);
    }

    @GetMapping("/api/tccs/{tccId}/versao-final/arquivo")
    public ResponseEntity<Resource> baixarVersaoFinal(@PathVariable Long tccId,
                                                      @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return Cabecalhos.download(versaoFinalService.baixarArquivo(tccId, usuarioId));
    }
}
