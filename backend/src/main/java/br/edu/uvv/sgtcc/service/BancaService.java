package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.AvaliacaoBanca;
import br.edu.uvv.sgtcc.domain.ConviteBanca;
import br.edu.uvv.sgtcc.domain.Perfil;
import br.edu.uvv.sgtcc.domain.ProfessorAvaliador;
import br.edu.uvv.sgtcc.domain.SituacaoConvite;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.domain.TipoEvento;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.dto.AgendamentoApresentacaoRequest;
import br.edu.uvv.sgtcc.dto.AvaliacaoBancaRequest;
import br.edu.uvv.sgtcc.dto.AvaliadorDTO;
import br.edu.uvv.sgtcc.dto.BancaDTO;
import br.edu.uvv.sgtcc.dto.ConviteBancaRequest;
import br.edu.uvv.sgtcc.dto.RespostaConviteRequest;
import br.edu.uvv.sgtcc.dto.ResultadoBancaRequest;
import br.edu.uvv.sgtcc.exception.AcessoNegadoException;
import br.edu.uvv.sgtcc.exception.RecursoNaoEncontradoException;
import br.edu.uvv.sgtcc.repository.ConviteBancaRepository;
import br.edu.uvv.sgtcc.repository.ProfessorAvaliadorRepository;
import br.edu.uvv.sgtcc.repository.TccRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
 *   <li>US20: cada um encerra a sua avaliação;</li>
 *   <li>US21: o orientador consulta a média e divulga o resultado ao aluno.</li>
 * </ul>
 * As regras ficam no agregado Tcc; aqui ficam as permissões, a transação e as notificações.
 */
@Service
public class BancaService {

    private static final DateTimeFormatter DATA_HORA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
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
        return BancaDTO.de(tcc, usuario, agora());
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
        LocalDateTime agora = agora();
        return tccRepository.listarBancasDoAvaliador(usuarioId, CONVITES_VISIVEIS_AO_AVALIADOR).stream()
                .map(tcc -> BancaDTO.de(tcc, avaliador, agora))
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
        return BancaDTO.de(tcc, quemConvida, agora());
    }

    /** US16 — o orientador cancela um convite ainda não respondido. */
    @Transactional
    public BancaDTO cancelarConvite(Long conviteId, Long usuarioId) {
        Usuario usuario = usuarioService.exigirPerfil(usuarioId, Perfil.ORIENTADOR);
        Tcc tcc = buscarTccDoConvite(conviteId);
        ConviteBanca convite = buscarConvite(tcc, conviteId);
        if (!tcc.orientadoPor(usuarioId)) {
            throw new AcessoNegadoException("Somente o orientador atual pode cancelar convites da banca.");
        }

        tcc.cancelarConvite(convite.getAvaliador().getId(), agora());
        tccRepository.flush();

        notificacaoService.notificar(convite.getAvaliador(), "O convite para a banca do TCC " + trabalho(tcc)
                + " foi cancelado pelo orientador.", tcc.getId(), TipoEvento.BANCA_CONVITE_CANCELADO);
        return BancaDTO.de(tcc, usuario, agora());
    }

    // ------------------------------------------------------------------ US17: responder

    @Transactional
    public BancaDTO responderConvite(Long conviteId, Long usuarioId, RespostaConviteRequest request) {
        Usuario usuario = usuarioService.exigirPerfil(usuarioId, Perfil.AVALIADOR);
        Tcc tcc = buscarTccDoConvite(conviteId);
        ConviteBanca convite = buscarConvite(tcc, conviteId);
        if (!convite.doAvaliador(usuarioId) || !(usuario instanceof ProfessorAvaliador avaliador)) {
            throw new AcessoNegadoException("Este convite não foi feito para você.");
        }
        boolean aceitar = request.aceitar();

        tcc.responderConvite(avaliador, aceitar, request.motivo(), agora());
        tccRepository.flush();

        TipoEvento tipo = aceitar ? TipoEvento.BANCA_CONVITE_ACEITO : TipoEvento.BANCA_CONVITE_RECUSADO;
        String mensagem = avaliador.getNome() + (aceitar ? " aceitou" : " recusou") + " o convite para a banca do TCC "
                + trabalho(tcc) + (aceitar ? "." : ". Veja o motivo na banca.");
        notificacaoService.notificar(tcc.getOrientador(), mensagem, tcc.getId(), tipo);
        Usuario quemConvidou = convite.getConvidadoPor();
        if (!tcc.orientadoPor(quemConvidou.getId())) {
            notificacaoService.notificar(quemConvidou, mensagem, tcc.getId(), tipo);
        }
        return BancaDTO.de(tcc, avaliador, agora());
    }

    // ------------------------------------------------------------------ US19: agendar a apresentação

    /** O orientador agenda (ou reagenda) a apresentação; a avaliação abre sozinha nesse horário. */
    @Transactional
    public BancaDTO agendarApresentacao(Long tccId, Long usuarioId, AgendamentoApresentacaoRequest request) {
        Usuario orientador = usuarioService.exigirPerfil(usuarioId, Perfil.ORIENTADOR);
        Tcc tcc = buscarParaAlteracao(tccId);
        if (!tcc.orientadoPor(usuarioId)) {
            throw new AcessoNegadoException("Somente o orientador atual pode agendar a apresentação.");
        }

        LocalDateTime anterior = tcc.getDataApresentacao();
        tcc.agendarApresentacao(request.dataHora(), agora());
        tccRepository.flush();

        if (!tcc.getDataApresentacao().equals(anterior)) {
            String mensagem = "A apresentação do TCC " + trabalho(tcc) + " foi " + (anterior == null ? "" : "re")
                    + "agendada para " + tcc.getDataApresentacao().format(DATA_HORA_BR) + ".";
            notificacaoService.notificar(tcc.getAluno(), mensagem + " Veja em Versão final e banca.", tccId,
                    TipoEvento.APRESENTACAO_AGENDADA);
            for (ProfessorAvaliador membro : tcc.getMembrosBanca()) {
                notificacaoService.notificar(membro, mensagem + " A avaliação abre nesse horário.", tccId,
                        TipoEvento.APRESENTACAO_AGENDADA);
            }
        }
        return BancaDTO.de(tcc, orientador, agora());
    }

    // ------------------------------------------------------------------ US19 / US20: avaliar

    @Transactional
    public BancaDTO registrarAvaliacao(Long tccId, Long usuarioId, AvaliacaoBancaRequest request) {
        Usuario membro = usuarioService.buscarLogado(usuarioId);
        Tcc tcc = buscarParaAlteracao(tccId);
        exigirPodeAvaliar(tcc, usuarioId);

        tcc.registrarAvaliacao(membro, request.nota(), request.mensagem(), agora());
        tccRepository.flush();
        return BancaDTO.de(tcc, membro, agora());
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
                        + Tcc.formatarNota(media) + ". Escreva a mensagem final e divulgue o resultado ao aluno.",
                tcc.getId(), TipoEvento.AVALIACAO_ENCERRADA));
        return BancaDTO.de(tcc, membro, agora());
    }

    // ------------------------------------------------------------------ US21: divulgar o resultado

    /** O aluno recebe só a nota final e a mensagem do orientador, nunca as avaliações individuais. */
    @Transactional
    public BancaDTO divulgarResultado(Long tccId, Long usuarioId, ResultadoBancaRequest request) {
        Usuario orientador = usuarioService.exigirPerfil(usuarioId, Perfil.ORIENTADOR);
        Tcc tcc = buscarParaAlteracao(tccId);
        if (!tcc.orientadoPor(usuarioId)) {
            throw new AcessoNegadoException("Somente o orientador atual pode divulgar o resultado da banca.");
        }

        List<ProfessorAvaliador> cancelados = tcc.divulgarResultado(request.mensagem(), agora());
        tccRepository.flush();

        notificacaoService.notificar(tcc.getAluno(), "O resultado da banca do seu TCC foi divulgado. Nota final: "
                + Tcc.formatarNota(tcc.getMediaDaBanca().orElseThrow())
                + ". Leia a mensagem do orientador em Versão final e banca.", tccId, TipoEvento.RESULTADO_DIVULGADO);
        for (ProfessorAvaliador cancelado : cancelados) {
            notificacaoService.notificar(cancelado, "O convite para a banca do TCC " + trabalho(tcc)
                    + " foi cancelado porque a avaliação já terminou.", tccId, TipoEvento.BANCA_CONVITE_CANCELADO);
        }
        return BancaDTO.de(tcc, orientador, agora());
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

    /** Bloqueia o TCC antes de ler o convite: duas respostas simultâneas são processadas em sequência. */
    private Tcc buscarTccDoConvite(Long conviteId) {
        return buscarParaAlteracao(conviteRepository.buscarTccId(conviteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Convite não encontrado.")));
    }

    private static ConviteBanca buscarConvite(Tcc tcc, Long conviteId) {
        return tcc.getConvites().stream().filter(c -> c.getId().equals(conviteId)).findFirst()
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
