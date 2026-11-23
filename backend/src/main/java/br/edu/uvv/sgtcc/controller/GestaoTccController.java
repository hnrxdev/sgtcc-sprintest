package br.edu.uvv.sgtcc.controller;

import br.edu.uvv.sgtcc.dto.AlunoResumoDTO;
import br.edu.uvv.sgtcc.dto.CadastroTccRequest;
import br.edu.uvv.sgtcc.dto.EdicaoTccRequest;
import br.edu.uvv.sgtcc.dto.OrientadorResumoDTO;
import br.edu.uvv.sgtcc.dto.TccDetalheDTO;
import br.edu.uvv.sgtcc.dto.TransferenciaOrientacaoRequest;
import br.edu.uvv.sgtcc.service.GestaoTccService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints de gestão do TCC. */
@RestController
public class GestaoTccController {

    private final GestaoTccService gestaoTccService;

    public GestaoTccController(GestaoTccService gestaoTccService) {
        this.gestaoTccService = gestaoTccService;
    }

    /** Alunos sem TCC em andamento, para o formulário de cadastro. */
    @GetMapping("/api/alunos-sem-tcc")
    public List<AlunoResumoDTO> alunosSemTcc(@RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return gestaoTccService.listarAlunosSemTcc(usuarioId);
    }

    /** Cadastra o TCC de um aluno; o professor logado vira o orientador. */
    @PostMapping("/api/tccs")
    @ResponseStatus(HttpStatus.CREATED)
    public TccDetalheDTO cadastrar(@RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                                   @Valid @RequestBody CadastroTccRequest request) {
        return gestaoTccService.cadastrar(usuarioId, request);
    }

    /** Edita o tema e/ou a situação (EM_ANDAMENTO, CONCLUIDO, REPROVADO). */
    @PutMapping("/api/tccs/{tccId}")
    public TccDetalheDTO editar(@PathVariable Long tccId,
                                @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                                @Valid @RequestBody EdicaoTccRequest request) {
        return gestaoTccService.editar(tccId, usuarioId, request);
    }

    @GetMapping("/api/tccs/{tccId}/orientadores-disponiveis")
    public List<OrientadorResumoDTO> orientadoresDisponiveis(@PathVariable Long tccId,
                                                             @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return gestaoTccService.listarDestinos(tccId, usuarioId);
    }

    @PostMapping("/api/tccs/{tccId}/transferencia-orientacao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void transferirOrientacao(@PathVariable Long tccId,
                                     @RequestHeader(Cabecalhos.USUARIO) Long usuarioId,
                                     @Valid @RequestBody TransferenciaOrientacaoRequest request) {
        gestaoTccService.transferirOrientacao(tccId, usuarioId, request);
    }
}
