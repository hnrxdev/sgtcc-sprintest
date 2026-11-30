package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.AvaliacaoBanca;
import br.edu.uvv.sgtcc.domain.ConviteBanca;
import br.edu.uvv.sgtcc.domain.Perfil;
import br.edu.uvv.sgtcc.domain.ProfessorAvaliador;
import br.edu.uvv.sgtcc.domain.SituacaoConvite;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.domain.TipoEvento;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.dto.AvaliacaoBancaRequest;
import br.edu.uvv.sgtcc.dto.AvaliadorDTO;
import br.edu.uvv.sgtcc.dto.BancaDTO;
import br.edu.uvv.sgtcc.dto.ConviteBancaRequest;
import br.edu.uvv.sgtcc.dto.RespostaConviteRequest;
import br.edu.uvv.sgtcc.exception.AcessoNegadoException;
import br.edu.uvv.sgtcc.exception.RecursoNaoEncontradoException;
import br.edu.uvv.sgtcc.repository.ConviteBancaRepository;
import br.edu.uvv.sgtcc.repository.ProfessorAvaliadorRepository;
import br.edu.uvv.sgtcc.repository.TccRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Sprint 7 — composição da banca e avaliação do TCC.
 * <ul>
 *   <li>US16: o orientador convida professores avaliadores (e cancela convites pendentes);</li>
 *   <li>US17: o avaliador aceita ou recusa o convite;</li>
 *   <li>US18: o avaliador que aceitou convida outros professores;</li>
 *   <li>US19: orientador e avaliadores registram nota e mensagem;</li>
 *   <li>US20: cada um encerra a sua avaliação.</li>
 * </ul>
 * As regras ficam no agregado Tcc; aqui ficam as permissões, a transação e as notificações.
 */
@Service
public class BancaService {

    private static final Set<SituacaoConvite> CONVITES_VISIVEIS_AO_AVALIADOR =
            Set.of(SituacaoConvite.PENDENTE, SituacaoConvite.ACEITO);

    private final TccRepository tccRepository;
    private final ConviteBancaRepository conviteRepository;
    private final ProfessorAvaliadorRepository avaliadorRepository;
    private final TccService tccService;
    private final UsuarioService usuarioService;
    private final NotificacaoService notificacaoService;
    private final Clock clock;

    public BancaService(TccRepository tccRepository, ConviteBancaRepository conviteRepository,
                        ProfessorAvaliadorRepository avaliadorRepository, TccService tccService,
                        UsuarioService usuarioService, NotificacaoService notificacaoService, Clock clock) {
        this.tccRepository = tccRepository;
        this.conviteRepository = conviteRepository;
        this.avaliadorRepository = avaliadorRepository;
        this.tccService = tccService;
        this.usuarioService = usuarioService;
        this.notificacaoService = notificacaoService;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ consultas

    /** Banca do TCC: o orientador, os membros e quem tem convite pendente podem consultar. */
    @Transactional(readOnly = true)
    public BancaDTO consultar(Long tccId, Long usuarioId) {
        Usuario usuario = usuarioService.buscarLogado(usuarioId);
        Tcc tcc = tccService.buscar(tccId);
        boolean convidado = tcc.conviteDe(usuarioId).map(c -> c.getSituacao().ativo()).orElse(false);
        if (!tcc.orientadoPor(usuarioId) && !tcc.membroDaBanca(usuarioId) && !convidado) {
            throw new AcessoNegadoException("Você não faz parte da banca deste TCC.");
        }
        return BancaDTO.de(tcc, usuario);
    }

    /** Avaliadores que ainda podem ser convidados (sem convite pendente ou aceito). */
    @Transactional(readOnly = true)
    public List<AvaliadorDTO> listarDisponiveis(Long tccId, Long usuarioId) {
        usuarioService.buscarLogado(usuarioId);
        Tcc tcc = tccService.buscar(tccId);
        exigirPodeConvidar(tcc, usuarioId);
        return avaliadorRepository.findAllByOrderByNomeAsc().stream()
                .filter(a -> !tcc.membroDaBanca(a.getId()))
                .filter(a -> tcc.conviteDe(a.getId()).map(c -> !c.getSituacao().ativo()).orElse(true))
                .map(AvaliadorDTO::de)
                .toList();
    }

    /** Tela do avaliador: convites pendentes e bancas de que participa. */
    @Transactional(readOnly = true)
    public List<BancaDTO> listarBancasDoAvaliador(Long usuarioId) {
        Usuario avaliador = usuarioService.exigirPerfil(usuarioId, Perfil.AVALIADOR);
        return tccRepository.listarBancasDoAvaliador(usuarioId, CONVITES_VISIVEIS_AO_AVALIADOR).stream()
                .map(tcc -> BancaDTO.de(tcc, avaliador))
                .toList();
    }

    // ------------------------------------------------------------------ US16 / US18: convidar

    @Transactional
    public BancaDTO convidar(Long tccId, Long usuarioId, ConviteBancaRequest request) {
        Usuario quemConvida = usuarioService.buscarLogado(usuarioId);
        Tcc tcc = buscarParaAlteracao(tccId);
        exigirPodeConvidar(tcc, usuarioId);

        Set<Long> ids = new LinkedHashSet<>(request.avaliadoresIds());
        List<ProfessorAvaliador> convidados = avaliadorRepository.findAllById(ids);
        if (convidados.size() != ids.size()) {
            throw new RecursoNaoEncontradoException("Um ou mais professores avaliadores não foram encontrados.");
        }

        tcc.convidarParaBanca(convidados, quemConvida, agora());
        tccRepository.flush();

        String trabalho = trabalho(tcc);
        for (ProfessorAvaliador convidado : convidados) {
            notificacaoService.notificar(convidado, quemConvida.getNome() + " convidou você para compor a banca do TCC "
                    + trabalho + ". Responda ao convite em Bancas.", tcc.getId(), TipoEvento.BANCA_CONVITE_ENVIADO);
        }
        if (!tcc.orientadoPor(usuarioId)) {
            String nomes = convidados.stream().map(Usuario::getNome).collect(Collectors.joining(", "));
            notificacaoService.notificar(tcc.getOrientador(), quemConvida.getNome() + " convidou " + nomes
                    + " para a banca do TCC " + trabalho + ".", tcc.getId(), TipoEvento.BANCA_CONVITE_ENVIADO);
        }
        return BancaDTO.de(tcc, quemConvida);
    }

    /** US16 — o orientador cancela um convite ainda não respondido. */
    @Transactional
    public BancaDTO cancelarConvite(Long conviteId, Long usuarioId) {
        Usuario usuario = usuarioService.exigirPerfil(usuarioId, Perfil.ORIENTADOR);
        ConviteBanca convite = buscarConvite(conviteId);
        Tcc tcc = buscarParaAlteracao(convite.getTcc().getId());
        if (!tcc.orientadoPor(usuarioId)) {
            throw new AcessoNegadoException("Somente o orientador atual pode cancelar convites da banca.");
        }

        tcc.cancelarConvite(convite.getAvaliador().getId(), agora());
        tccRepository.flush();

        notificacaoService.notificar(convite.getAvaliador(), "O convite para a banca do TCC " + trabalho(tcc)
                + " foi cancelado pelo orientador.", tcc.getId(), TipoEvento.BANCA_CONVITE_CANCELADO);
        return BancaDTO.de(tcc, usuario);
    }

    // ------------------------------------------------------------------ US17: responder

    @Transactional
    public BancaDTO responderConvite(Long conviteId, Long usuarioId, RespostaConviteRequest request) {
        Usuario usuario = usuarioService.exigirPerfil(usuarioId, Perfil.AVALIADOR);
        ConviteBanca convite = buscarConvite(conviteId);
        if (!convite.doAvaliador(usuarioId) || !(usuario instanceof ProfessorAvaliador avaliador)) {
            throw new AcessoNegadoException("Este convite não foi feito para você.");
        }
        Tcc tcc = buscarParaAlteracao(convite.getTcc().getId());
        boolean aceitar = request.aceitar();

        tcc.responderConvite(avaliador, aceitar, agora());
        tccRepository.flush();

        TipoEvento tipo = aceitar ? TipoEvento.BANCA_CONVITE_ACEITO : TipoEvento.BANCA_CONVITE_RECUSADO;
        String mensagem = avaliador.getNome() + (aceitar ? " aceitou" : " recusou") + " o convite para a banca do TCC "
                + trabalho(tcc) + ".";
        notificacaoService.notificar(tcc.getOrientador(), mensagem, tcc.getId(), tipo);
        Usuario quemConvidou = convite.getConvidadoPor();
        if (!tcc.orientadoPor(quemConvidou.getId())) {
            notificacaoService.notificar(quemConvidou, mensagem, tcc.getId(), tipo);
        }
        return BancaDTO.de(tcc, avaliador);
    }

    // ------------------------------------------------------------------ US19 / US20: avaliar

    @Transactional
    public BancaDTO registrarAvaliacao(Long tccId, Long usuarioId, AvaliacaoBancaRequest request) {
        Usuario membro = usuarioService.buscarLogado(usuarioId);
        Tcc tcc = buscarParaAlteracao(tccId);
        exigirPodeAvaliar(tcc, usuarioId);

        tcc.registrarAvaliacao(membro, request.nota(), request.mensagem(), agora());
        tccRepository.flush();
        return BancaDTO.de(tcc, membro);
    }

    @Transactional
    public BancaDTO encerrarAvaliacao(Long tccId, Long usuarioId) {
        Usuario membro = usuarioService.buscarLogado(usuarioId);
        Tcc tcc = buscarParaAlteracao(tccId);
        exigirPodeAvaliar(tcc, usuarioId);

        AvaliacaoBanca avaliacao = tcc.encerrarAvaliacao(membro, agora());
        tccRepository.flush();

        String trabalho = trabalho(tcc);
        if (!tcc.orientadoPor(usuarioId)) {
            notificacaoService.notificar(tcc.getOrientador(), membro.getNome() + " encerrou a avaliação do TCC "
                    + trabalho + " com nota " + Tcc.formatarNota(avaliacao.getNota()) + ". Veja a mensagem na banca.",
                    tcc.getId(), TipoEvento.AVALIACAO_ENCERRADA);
        }
        tcc.getMediaDaBanca().ifPresent(media -> notificacaoService.notificar(tcc.getOrientador(),
                "Todos os membros da banca encerraram a avaliação do TCC " + trabalho + ". Média: "
                        + Tcc.formatarNota(media) + ". Você já pode concluir o TCC.",
                tcc.getId(), TipoEvento.AVALIACAO_ENCERRADA));
        return BancaDTO.de(tcc, membro);
    }

    // ------------------------------------------------------------------ auxiliares

    private static void exigirPodeConvidar(Tcc tcc, Long usuarioId) {
        if (!tcc.podeConvidarParaBanca(usuarioId)) {
            throw new AcessoNegadoException(
                    "Somente o orientador e os avaliadores que aceitaram participar podem convidar para a banca.");
        }
    }

    private static void exigirPodeAvaliar(Tcc tcc, Long usuarioId) {
        if (!tcc.podeAvaliar(usuarioId)) {
            throw new AcessoNegadoException(
                    "Somente o orientador e os avaliadores que aceitaram participar da banca podem avaliar o TCC.");
        }
    }

    private ConviteBanca buscarConvite(Long conviteId) {
        return conviteRepository.findById(conviteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Convite não encontrado."));
    }

    private Tcc buscarParaAlteracao(Long tccId) {
        return tccRepository.buscarParaAlteracao(tccId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("TCC não encontrado."));
    }

    private static String trabalho(Tcc tcc) {
        return "\"" + tcc.getTema() + "\" (" + tcc.getAluno().getNome() + ")";
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(clock);
    }
}
