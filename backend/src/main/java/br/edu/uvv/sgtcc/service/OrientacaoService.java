package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.ArquivoArmazenado;
import br.edu.uvv.sgtcc.domain.Entrega;
import br.edu.uvv.sgtcc.domain.Perfil;
import br.edu.uvv.sgtcc.domain.ResultadoRevisao;
import br.edu.uvv.sgtcc.domain.Revisao;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.dto.ArquivoDownload;
import br.edu.uvv.sgtcc.dto.EntregaDTO;
import br.edu.uvv.sgtcc.dto.SolicitacaoEntregaRequest;
import br.edu.uvv.sgtcc.exception.AcessoNegadoException;
import br.edu.uvv.sgtcc.exception.RecursoNaoEncontradoException;
import br.edu.uvv.sgtcc.repository.EntregaRepository;
import br.edu.uvv.sgtcc.repository.RevisaoRepository;
import br.edu.uvv.sgtcc.repository.TccRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

/**
 * Sprint 4 — ações do professor orientador sobre as entregas:
 * US03 solicitar entrega, US06 revisar, US07 solicitar correções e US09 concluir.
 */
@Service
public class OrientacaoService {

    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TccRepository tccRepository;
    private final EntregaRepository entregaRepository;
    private final RevisaoRepository revisaoRepository;
    private final TccService tccService;
    private final UsuarioService usuarioService;
    private final ArmazenamentoArquivoService armazenamento;
    private final NotificacaoService notificacaoService;
    private final Clock clock;

    public OrientacaoService(TccRepository tccRepository, EntregaRepository entregaRepository,
                             RevisaoRepository revisaoRepository, TccService tccService,
                             UsuarioService usuarioService, ArmazenamentoArquivoService armazenamento,
                             NotificacaoService notificacaoService, Clock clock) {
        this.tccRepository = tccRepository;
        this.entregaRepository = entregaRepository;
        this.revisaoRepository = revisaoRepository;
        this.tccService = tccService;
        this.usuarioService = usuarioService;
        this.armazenamento = armazenamento;
        this.notificacaoService = notificacaoService;
        this.clock = clock;
    }

    /** US03 — Professor solicita uma entrega ao aluno. */
    @Transactional
    public EntregaDTO solicitarEntrega(Long tccId, Long usuarioId, SolicitacaoEntregaRequest request) {
        usuarioService.exigirPerfil(usuarioId, Perfil.ORIENTADOR);
        Tcc tcc = tccService.buscar(tccId);
        exigirOrientador(tcc, usuarioId, "Somente o orientador atual do TCC pode solicitar entregas.");

        Entrega entrega = tcc.solicitarEntrega(request.titulo(), request.descricao(), request.prazo(),
                LocalDateTime.now(clock));
        // flush (e não saveAndFlush, que faz merge e gravaria uma cópia): preenche o id da nova entrega
        tccRepository.flush();

        notificacaoService.notificar(tcc.getAluno(),
                tcc.getOrientador().getNome() + " solicitou a " + entrega.getTitulo() + " com prazo para "
                        + entrega.getPrazo().format(DATA_BR) + ".", tcc.getId());
        return dto(tcc, entrega);
    }

    /**
     * US06 — revisa o último envio. Conforme o resultado:
     * APROVADO conclui a entrega (US09); CORRECAO_NECESSARIA solicita correções (US07).
     */
    @Transactional
    public EntregaDTO revisarEntrega(Long entregaId, Long usuarioId, ResultadoRevisao resultado, String parecer,
                                     String correcoes, MultipartFile documentoRevisado) {
        usuarioService.exigirPerfil(usuarioId, Perfil.ORIENTADOR);
        Entrega entrega = entregaRepository.findById(entregaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrega não encontrada."));
        Tcc tcc = entrega.getTcc();
        exigirOrientador(tcc, usuarioId, "Somente o orientador atual do TCC pode revisar esta entrega.");

        entrega.validarRevisao(resultado, parecer, correcoes); // antes de gravar o arquivo em disco
        ArquivoArmazenado arquivo = armazenamento.salvar(documentoRevisado, ArmazenamentoArquivoService.PDF_OU_DOCX);
        entrega.registrarRevisao(resultado, parecer, correcoes, arquivo, LocalDateTime.now(clock));
        entregaRepository.flush();

        String mensagem = resultado == ResultadoRevisao.APROVADO
                ? tcc.getOrientador().getNome() + " aprovou a " + entrega.getTitulo() + ". Entrega concluída!"
                : tcc.getOrientador().getNome() + " solicitou correções na " + entrega.getTitulo() + ".";
        notificacaoService.notificar(tcc.getAluno(), mensagem, tcc.getId());
        return dto(tcc, entrega);
    }

    /** "Ver documento revisado": aluno e orientador baixam o arquivo anexado à revisão. */
    @Transactional(readOnly = true)
    public ArquivoDownload baixarDocumentoRevisado(Long revisaoId, Long usuarioId) {
        Revisao revisao = revisaoRepository.findById(revisaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Revisão não encontrada."));
        tccService.buscarComAcesso(revisao.getEnvio().getEntrega().getTcc().getId(),
                usuarioService.buscarLogado(usuarioId));
        if (revisao.getArquivoRevisado() == null) {
            throw new RecursoNaoEncontradoException("Esta revisão não tem documento anexado.");
        }
        return armazenamento.carregar(revisao.getArquivoRevisado());
    }

    private static void exigirOrientador(Tcc tcc, Long usuarioId, String mensagem) {
        if (!tcc.orientadoPor(usuarioId)) {
            throw new AcessoNegadoException(mensagem);
        }
    }

    /** Número da entrega na ordem exibida (por prazo), igual ao usado nas telas. */
    private EntregaDTO dto(Tcc tcc, Entrega entrega) {
        List<Entrega> ordenadas = tcc.getEntregas().stream()
                .sorted(Comparator.comparing(Entrega::getPrazo).thenComparing(Entrega::getId))
                .toList();
        return EntregaDTO.de(entrega, ordenadas.indexOf(entrega) + 1, LocalDate.now(clock), false);
    }
}
