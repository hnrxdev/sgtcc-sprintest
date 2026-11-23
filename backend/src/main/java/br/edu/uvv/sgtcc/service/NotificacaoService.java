package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.Notificacao;
import br.edu.uvv.sgtcc.domain.TipoEvento;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.dto.NotificacaoDTO;
import br.edu.uvv.sgtcc.dto.NotificacoesDTO;
import br.edu.uvv.sgtcc.exception.RecursoNaoEncontradoException;
import br.edu.uvv.sgtcc.repository.NotificacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final Clock clock;

    public NotificacaoService(NotificacaoRepository notificacaoRepository, Clock clock) {
        this.notificacaoRepository = notificacaoRepository;
        this.clock = clock;
    }

    @Transactional
    public void notificar(Usuario destinatario, String mensagem, Long tccId) {
        notificar(destinatario, mensagem, tccId, null);
    }

    @Transactional
    public void notificar(Usuario destinatario, String mensagem, Long tccId, TipoEvento tipoEvento) {
        notificacaoRepository.save(new Notificacao(destinatario, mensagem, tccId, LocalDateTime.now(clock), tipoEvento));
    }

    @Transactional(readOnly = true)
    public NotificacoesDTO listar(Long usuarioId) {
        List<NotificacaoDTO> itens = notificacaoRepository
                .findTop30ByDestinatarioIdOrderByDataHoraDescIdDesc(usuarioId).stream()
                .map(NotificacaoDTO::de)
                .toList();
        long naoLidas = notificacaoRepository.findByDestinatarioIdAndLidaFalse(usuarioId).size();
        return new NotificacoesDTO(naoLidas, itens);
    }

    @Transactional
    public void marcarComoLida(Long notificacaoId, Long usuarioId) {
        Notificacao notificacao = notificacaoRepository.findById(notificacaoId)
                .filter(n -> n.pertenceA(usuarioId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Notificação não encontrada."));
        notificacao.marcarComoLida();
    }

    @Transactional
    public void marcarTodasComoLidas(Long usuarioId) {
        notificacaoRepository.findByDestinatarioIdAndLidaFalse(usuarioId).forEach(Notificacao::marcarComoLida);
    }
}
