package br.edu.uvv.sgtcc.controller;

import br.edu.uvv.sgtcc.dto.NotificacoesDTO;
import br.edu.uvv.sgtcc.service.NotificacaoService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {

    private final NotificacaoService notificacaoService;

    public NotificacaoController(NotificacaoService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @GetMapping
    public NotificacoesDTO listar(@RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        return notificacaoService.listar(usuarioId);
    }

    @PatchMapping("/{id}/lida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarLida(@PathVariable Long id, @RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        notificacaoService.marcarComoLida(id, usuarioId);
    }

    @PatchMapping("/lidas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarTodasLidas(@RequestHeader(Cabecalhos.USUARIO) Long usuarioId) {
        notificacaoService.marcarTodasComoLidas(usuarioId);
    }
}
