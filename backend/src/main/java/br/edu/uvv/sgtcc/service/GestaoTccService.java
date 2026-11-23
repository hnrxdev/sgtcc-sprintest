package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.Aluno;
import br.edu.uvv.sgtcc.domain.Perfil;
import br.edu.uvv.sgtcc.domain.ProfessorOrientador;
import br.edu.uvv.sgtcc.domain.SituacaoTcc;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.domain.TipoEvento;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.dto.AlunoResumoDTO;
import br.edu.uvv.sgtcc.dto.CadastroTccRequest;
import br.edu.uvv.sgtcc.dto.EdicaoTccRequest;
import br.edu.uvv.sgtcc.dto.OrientadorResumoDTO;
import br.edu.uvv.sgtcc.dto.TccDetalheDTO;
import br.edu.uvv.sgtcc.dto.TransferenciaOrientacaoRequest;
import br.edu.uvv.sgtcc.exception.AcessoNegadoException;
import br.edu.uvv.sgtcc.exception.RecursoNaoEncontradoException;
import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import br.edu.uvv.sgtcc.repository.AlunoRepository;
import br.edu.uvv.sgtcc.repository.TccRepository;
import br.edu.uvv.sgtcc.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Gestão de TCC: cadastro, edição e transferência de orientação. */
@Service
public class GestaoTccService {

    private final TccRepository tccRepository;
    private final AlunoRepository alunoRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final NotificacaoService notificacaoService;
    private final Clock clock;

    public GestaoTccService(TccRepository tccRepository, AlunoRepository alunoRepository, UsuarioRepository usuarioRepository,
                            UsuarioService usuarioService, NotificacaoService notificacaoService, Clock clock) {
        this.tccRepository = tccRepository;
        this.alunoRepository = alunoRepository;
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.notificacaoService = notificacaoService;
        this.clock = clock;
    }

    /** Alunos que ainda não têm TCC em andamento (opções do formulário de cadastro). */
    @Transactional(readOnly = true)
    public List<AlunoResumoDTO> listarAlunosSemTcc(Long usuarioId) {
        usuarioService.exigirPerfil(usuarioId, Perfil.ORIENTADOR);
        return alunoRepository.listarSemTccNaSituacao(SituacaoTcc.EM_ANDAMENTO).stream()
                .map(AlunoResumoDTO::de)
                .toList();
    }

    /** US01 — o orientador logado cadastra o TCC de um aluno e passa a ser o orientador dele. */
    @Transactional
    public TccDetalheDTO cadastrar(Long usuarioId, CadastroTccRequest request) {
        ProfessorOrientador orientador = orientadorLogado(usuarioId);
        Aluno aluno = alunoRepository.findById(request.alunoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aluno não encontrado."));
        if (tccRepository.existsByAlunoIdAndSituacao(aluno.getId(), SituacaoTcc.EM_ANDAMENTO)) {
            throw new RegraNegocioException("Este aluno já tem um TCC em andamento.");
        }

        Tcc tcc = Tcc.cadastrar(request.tema(), request.dataInicio(), aluno, orientador, hoje());
        tccRepository.save(tcc);

        notificacaoService.notificar(aluno, orientador.getNome() + " cadastrou o seu TCC: \"" + tcc.getTema()
                + "\". Ele é o seu orientador.", tcc.getId());
        return TccDetalheDTO.de(tcc, hoje(), false);
    }

    /** US01 — o orientador edita o tema e/ou a situação (concluir, reprovar ou reabrir). */
    @Transactional
    public TccDetalheDTO editar(Long tccId, Long usuarioId, EdicaoTccRequest request) {
        orientadorLogado(usuarioId);
        Tcc tcc = buscarParaAlteracao(tccId);
        if (!tcc.orientadoPor(usuarioId)) {
            throw new AcessoNegadoException("Somente o orientador atual pode editar este TCC.");
        }

        LocalDateTime agora = LocalDateTime.now(clock);
        SituacaoTcc anterior = tcc.getSituacao();
        boolean temaMudou = !request.tema().trim().equals(tcc.getTema());
        boolean reabrindo = request.situacao() == SituacaoTcc.EM_ANDAMENTO && !tcc.isEmAndamento();

        if (reabrindo) {
            // regra que depende do banco: o aluno não pode ficar com dois TCCs em andamento
            if (tccRepository.existsByAlunoIdAndSituacao(tcc.getAluno().getId(), SituacaoTcc.EM_ANDAMENTO)) {
                throw new RegraNegocioException("O aluno já tem outro TCC em andamento. Não é possível reabrir este.");
            }
            tcc.alterarSituacao(SituacaoTcc.EM_ANDAMENTO, request.motivo(), agora);
            if (temaMudou) {
                tcc.alterarTema(request.tema(), agora);
            }
        } else {
            if (temaMudou) {
                tcc.alterarTema(request.tema(), agora); // tema só muda enquanto está em andamento
            }
            tcc.alterarSituacao(request.situacao(), request.motivo(), agora);
        }
        tccRepository.flush();

        avisarAluno(tcc, anterior, temaMudou);
        return TccDetalheDTO.de(tcc, hoje(), false);
    }

    @Transactional(readOnly = true)
    public List<OrientadorResumoDTO> listarDestinos(Long tccId, Long usuarioId) {
        orientadorLogado(usuarioId);
        Tcc tcc = tccRepository.findById(tccId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("TCC não encontrado."));
        exigirPermissaoDeTransferencia(tcc, usuarioId);
        return usuarioRepository.listarOutrosOrientadores(usuarioId).stream()
                .map(p -> new OrientadorResumoDTO(p.getId(), p.getNome(), p.getMatricula()))
                .toList();
    }

    @Transactional
    public void transferirOrientacao(Long tccId, Long usuarioId, TransferenciaOrientacaoRequest request) {
        ProfessorOrientador anterior = orientadorLogado(usuarioId);
        Tcc tcc = buscarParaAlteracao(tccId);
        exigirPermissaoDeTransferencia(tcc, usuarioId);
        Usuario destino = usuarioRepository.findById(request.novoOrientadorId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Professor orientador não encontrado."));
        if (!(destino instanceof ProfessorOrientador novoOrientador)) {
            throw new RegraNegocioException("Escolha um professor com perfil de orientador.");
        }

        tcc.transferirOrientacao(novoOrientador, request.motivo(), LocalDateTime.now(clock));
        notificacaoService.notificar(tcc.getAluno(),
                novoOrientador.getNome() + " é o novo orientador do seu TCC. Veja o motivo no histórico.",
                tccId, TipoEvento.ORIENTACAO_TRANSFERIDA);
        notificacaoService.notificar(novoOrientador,
                anterior.getNome() + " transferiu para você a orientação do TCC de " + tcc.getAluno().getNome()
                        + ". Veja o motivo no histórico.", tccId, TipoEvento.ORIENTACAO_TRANSFERIDA);
    }

    private Tcc buscarParaAlteracao(Long tccId) {
        return tccRepository.buscarParaAlteracao(tccId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("TCC não encontrado."));
    }

    private static void exigirPermissaoDeTransferencia(Tcc tcc, Long usuarioId) {
        if (!tcc.orientadoPor(usuarioId)) {
            throw new AcessoNegadoException("Somente o orientador atual pode transferir este TCC.");
        }
    }

    private void avisarAluno(Tcc tcc, SituacaoTcc anterior, boolean temaMudou) {
        String professor = tcc.getOrientador().getNome();
        if (temaMudou) {
            notificacaoService.notificar(tcc.getAluno(),
                    professor + " alterou o tema do seu TCC para \"" + tcc.getTema() + "\".", tcc.getId());
        }
        if (tcc.getSituacao() != anterior) {
            String mensagem = switch (tcc.getSituacao()) {
                case CONCLUIDO -> professor + " marcou o seu TCC como concluído. Parabéns!";
                case REPROVADO -> professor + " reprovou o seu TCC. Veja o motivo no histórico.";
                case EM_ANDAMENTO -> professor + " reabriu o seu TCC.";
            };
            notificacaoService.notificar(tcc.getAluno(), mensagem, tcc.getId());
        }
    }

    private ProfessorOrientador orientadorLogado(Long usuarioId) {
        Usuario usuario = usuarioService.exigirPerfil(usuarioId, Perfil.ORIENTADOR);
        if (!(usuario instanceof ProfessorOrientador orientador)) {
            throw new AcessoNegadoException("Esta funcionalidade é exclusiva do professor orientador.");
        }
        return orientador;
    }

    private LocalDate hoje() {
        return LocalDate.now(clock);
    }
}
