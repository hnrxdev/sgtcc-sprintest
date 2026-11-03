package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.ArquivoArmazenado;
import br.edu.uvv.sgtcc.domain.Perfil;
import br.edu.uvv.sgtcc.domain.ProfessorAvaliador;
import br.edu.uvv.sgtcc.domain.SituacaoVersaoFinal;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.dto.ArquivoDownload;
import br.edu.uvv.sgtcc.dto.AvaliadorDTO;
import br.edu.uvv.sgtcc.dto.EncaminhamentoBancaRequest;
import br.edu.uvv.sgtcc.dto.TrabalhoRecebidoDTO;
import br.edu.uvv.sgtcc.dto.VersaoFinalDTO;
import br.edu.uvv.sgtcc.exception.AcessoNegadoException;
import br.edu.uvv.sgtcc.exception.RecursoNaoEncontradoException;
import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import br.edu.uvv.sgtcc.repository.ProfessorAvaliadorRepository;
import br.edu.uvv.sgtcc.repository.TccRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Sprint 3:
 * - Aluno encaminha a versão final do TCC para o professor orientador.
 * - Professor encaminha a versão final do aluno para a banca de avaliadores (US14).
 */
@Service
public class VersaoFinalService {

    private final TccRepository tccRepository;
    private final ProfessorAvaliadorRepository avaliadorRepository;
    private final TccService tccService;
    private final UsuarioService usuarioService;
    private final ArmazenamentoArquivoService armazenamento;
    private final NotificacaoService notificacaoService;
    private final Clock clock;

    public VersaoFinalService(TccRepository tccRepository, ProfessorAvaliadorRepository avaliadorRepository,
                              TccService tccService, UsuarioService usuarioService,
                              ArmazenamentoArquivoService armazenamento, NotificacaoService notificacaoService,
                              Clock clock) {
        this.tccRepository = tccRepository;
        this.avaliadorRepository = avaliadorRepository;
        this.tccService = tccService;
        this.usuarioService = usuarioService;
        this.armazenamento = armazenamento;
        this.notificacaoService = notificacaoService;
        this.clock = clock;
    }

    @Transactional
    public VersaoFinalDTO enviarAoOrientador(Long tccId, Long usuarioId, MultipartFile arquivo, String observacoes) {
        usuarioService.exigirPerfil(usuarioId, Perfil.ALUNO);
        Tcc tcc = tccService.buscar(tccId);
        if (!tcc.pertenceAoAluno(usuarioId)) {
            throw new AcessoNegadoException("Somente o aluno autor do TCC pode enviar a versão final.");
        }
        if (tcc.getSituacaoVersaoFinal() == SituacaoVersaoFinal.ENCAMINHADA_BANCA) {
            throw new RegraNegocioException(
                    "A versão final já foi encaminhada à banca e não pode mais ser substituída.");
        }
        ArquivoArmazenado armazenado = armazenamento.salvar(arquivo, ArmazenamentoArquivoService.SOMENTE_PDF);
        if (armazenado == null) {
            throw new RegraNegocioException("Anexe o arquivo PDF da versão final.");
        }

        tcc.enviarVersaoFinalAoOrientador(armazenado, observacoes, LocalDateTime.now(clock));
        tccRepository.saveAndFlush(tcc);

        notificacaoService.notificar(tcc.getOrientador(),
                tcc.getAluno().getNome() + " enviou a versão final do TCC \"" + tcc.getTema()
                        + "\" para sua análise e encaminhamento à banca.", tcc.getId());
        return VersaoFinalDTO.de(tcc);
    }

    @Transactional
    public VersaoFinalDTO encaminharParaBanca(Long tccId, Long usuarioId, EncaminhamentoBancaRequest request) {
        usuarioService.exigirPerfil(usuarioId, Perfil.ORIENTADOR);
        Tcc tcc = tccService.buscar(tccId);
        if (!tcc.orientadoPor(usuarioId)) {
            throw new AcessoNegadoException("Somente o orientador atual do TCC pode encaminhá-lo à banca.");
        }

        Set<Long> ids = new LinkedHashSet<>(request.avaliadoresIds());
        List<ProfessorAvaliador> banca = avaliadorRepository.findAllById(ids);
        if (banca.size() != ids.size()) {
            throw new RecursoNaoEncontradoException("Um ou mais professores avaliadores não foram encontrados.");
        }

        tcc.encaminharVersaoFinalParaBanca(banca, request.observacoes(), LocalDateTime.now(clock));
        tccRepository.saveAndFlush(tcc);

        String nomesBanca = banca.stream().map(Usuario::getNome).collect(Collectors.joining(", "));
        String trabalho = "\"" + tcc.getTema() + "\" (" + tcc.getAluno().getNome() + ")";
        for (ProfessorAvaliador avaliador : banca) {
            notificacaoService.notificar(avaliador,
                    "Você recebeu a versão final do TCC " + trabalho + " para avaliação. Orientador: "
                            + tcc.getOrientador().getNome() + ".", tcc.getId());
        }
        notificacaoService.notificar(tcc.getOrientador(),
                "Cópia: a versão final do TCC " + trabalho + " foi encaminhada à banca (" + nomesBanca + ").",
                tcc.getId());
        notificacaoService.notificar(tcc.getAluno(),
                "Sua versão final foi encaminhada à banca avaliadora: " + nomesBanca + ".", tcc.getId());
        return VersaoFinalDTO.de(tcc);
    }

    @Transactional(readOnly = true)
    public ArquivoDownload baixarArquivo(Long tccId, Long usuarioId) {
        Tcc tcc = tccService.buscarComAcesso(tccId, usuarioService.buscarLogado(usuarioId));
        if (tcc.getVersaoFinal() == null) {
            throw new RecursoNaoEncontradoException("A versão final ainda não foi enviada.");
        }
        return armazenamento.carregar(tcc.getVersaoFinal().getArquivo());
    }

    @Transactional(readOnly = true)
    public List<AvaliadorDTO> listarAvaliadores(Long usuarioId) {
        usuarioService.buscarLogado(usuarioId);
        return avaliadorRepository.findAllByOrderByNomeAsc().stream().map(AvaliadorDTO::de).toList();
    }

    /** Tela do professor avaliador: versões finais que chegaram para ele. */
    @Transactional(readOnly = true)
    public List<TrabalhoRecebidoDTO> listarRecebidos(Long usuarioId) {
        usuarioService.exigirPerfil(usuarioId, Perfil.AVALIADOR);
        return tccRepository.listarPorAvaliador(usuarioId).stream().map(TrabalhoRecebidoDTO::de).toList();
    }
}
