package br.edu.uvv.sgtcc.controller;

import br.edu.uvv.sgtcc.dto.AvaliadorDTO;
import br.edu.uvv.sgtcc.dto.TrabalhoRecebidoDTO;
import br.edu.uvv.sgtcc.service.VersaoFinalService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class AvaliadorController {

    private final VersaoFinalService versaoFinalService;

    public AvaliadorController(VersaoFinalService versaoFinalService) {
        this.versaoFinalService = versaoFinalService;
    }

    /** Professores que podem compor a banca (usado no formulário de encaminhamento). */
    @GetMapping("/api/avaliadores")
    public List<AvaliadorDTO> listar(@RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return versaoFinalService.listarAvaliadores(usuarioId);
    }

    /** Versões finais recebidas pelo avaliador logado. */
    @GetMapping("/api/trabalhos-recebidos")
    public List<TrabalhoRecebidoDTO> recebidos(@RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return versaoFinalService.listarRecebidos(usuarioId);
    }
}
