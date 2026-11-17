package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.Aluno;
import br.edu.uvv.sgtcc.domain.Perfil;
import br.edu.uvv.sgtcc.domain.ProfessorOrientador;
import br.edu.uvv.sgtcc.domain.SituacaoTcc;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.dto.AlunoResumoDTO;
import br.edu.uvv.sgtcc.dto.CadastroTccRequest;
import br.edu.uvv.sgtcc.dto.EdicaoTccRequest;
import br.edu.uvv.sgtcc.dto.TccDetalheDTO;
import br.edu.uvv.sgtcc.exception.AcessoNegadoException;
import br.edu.uvv.sgtcc.exception.RecursoNaoEncontradoException;
import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import br.edu.uvv.sgtcc.repository.AlunoRepository;
import br.edu.uvv.sgtcc.repository.TccRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Sprint 5 — US01 Gerenciar TCC: o orientador cadastra e edita os TCCs dos seus alunos. */
@Service
public class GestaoTccService {

    private final TccRepository tccRepository;
    private final AlunoRepository alunoRepository;
    private final TccService tccService;
    private final UsuarioService usuarioService;
    private final NotificacaoService notificacaoService;
    private final Clock clock;

    public GestaoTccService(TccRepository tccRepository, AlunoRepository alunoRepository, TccService tccService,
                            UsuarioService usuarioService, NotificacaoService notificacaoService, Clock clock) {
        this.tccRepository = tccRepository;
        this.alunoRepository = alunoRepository;
        this.tccService = tccService;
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

    /** US01 — o orientador edita o tema e/ou a situação (concluir, cancelar ou reabrir). */
    @Transactional
    public TccDetalheDTO editar(Long tccId, Long usuarioId, EdicaoTccRequest request) {
        orientadorLogado(usuarioId);
        Tcc tcc = tccService.buscar(tccId);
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

    private void avisarAluno(Tcc tcc, SituacaoTcc anterior, boolean temaMudou) {
        String professor = tcc.getOrientador().getNome();
        if (temaMudou) {
            notificacaoService.notificar(tcc.getAluno(),
                    professor + " alterou o tema do seu TCC para \"" + tcc.getTema() + "\".", tcc.getId());
        }
        if (tcc.getSituacao() != anterior) {
            String mensagem = switch (tcc.getSituacao()) {
                case CONCLUIDO -> professor + " marcou o seu TCC como concluído. Parabéns!";
                case CANCELADO -> professor + " cancelou o seu TCC. Veja o motivo no histórico.";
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
