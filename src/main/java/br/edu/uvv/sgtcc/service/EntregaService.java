package br.edu.uvv.sgtcc.service;

import br.edu.uvv.sgtcc.domain.AcaoEnvio;
import br.edu.uvv.sgtcc.domain.ArquivoArmazenado;
import br.edu.uvv.sgtcc.domain.Entrega;
import br.edu.uvv.sgtcc.domain.Envio;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.dto.ArquivoDownload;
import br.edu.uvv.sgtcc.dto.EntregaDTO;
import br.edu.uvv.sgtcc.exception.AcessoNegadoException;
import br.edu.uvv.sgtcc.exception.RecursoNaoEncontradoException;
import br.edu.uvv.sgtcc.repository.EntregaRepository;
import br.edu.uvv.sgtcc.repository.EnvioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** US05 — Aluno realizar uma entrega. */
@Service
public class EntregaService {

    private final EntregaRepository entregaRepository;
    private final EnvioRepository envioRepository;
    private final UsuarioService usuarioService;
    private final TccService tccService;
    private final ArmazenamentoArquivoService armazenamento;
    private final NotificacaoService notificacaoService;
    private final Clock clock;

    public EntregaService(EntregaRepository entregaRepository, EnvioRepository envioRepository,
                          UsuarioService usuarioService, TccService tccService,
                          ArmazenamentoArquivoService armazenamento, NotificacaoService notificacaoService,
                          Clock clock) {
        this.entregaRepository = entregaRepository;
        this.envioRepository = envioRepository;
        this.usuarioService = usuarioService;
        this.tccService = tccService;
        this.armazenamento = armazenamento;
        this.notificacaoService = notificacaoService;
        this.clock = clock;
    }

    @Transactional
    public EntregaDTO enviar(Long entregaId, Long usuarioId, MultipartFile arquivo, String observacoes,
                             AcaoEnvio acao) {
        Usuario usuario = usuarioService.buscarLogado(usuarioId);
        Entrega entrega = entregaRepository.findById(entregaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Entrega não encontrada."));
        Tcc tcc = entrega.getTcc();
        if (!tcc.pertenceAoAluno(usuario.getId())) {
            throw new AcessoNegadoException("Somente o aluno autor do TCC pode enviar esta entrega.");
        }

        entrega.garantirQuePermiteEnvio(); // valida antes de gravar o arquivo em disco
        ArquivoArmazenado armazenado = armazenamento.salvar(arquivo, ArmazenamentoArquivoService.PDF_OU_DOCX);
        LocalDateTime agora = LocalDateTime.now(clock);

        if (acao == AcaoEnvio.RASCUNHO) {
            entrega.salvarRascunho(armazenado, observacoes, agora);
        } else {
            Envio envio = entrega.enviarParaRevisao(armazenado, observacoes, agora);
            notificacaoService.notificar(tcc.getOrientador(),
                    tcc.getAluno().getNome() + " enviou a " + entrega.getTitulo() + " (versão " + envio.getVersao()
                            + ") para revisão.", tcc.getId());
        }
        // flush (e não saveAndFlush, que faz merge e gravaria uma cópia): preenche os ids dos envios
        entregaRepository.flush();

        int numero = tcc.getEntregas().indexOf(entrega) + 1;
        return EntregaDTO.de(entrega, numero, LocalDate.now(clock), true);
    }

    @Transactional(readOnly = true)
    public ArquivoDownload baixarArquivo(Long envioId, Long usuarioId) {
        Usuario usuario = usuarioService.buscarLogado(usuarioId);
        Envio envio = envioRepository.findById(envioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Envio não encontrado."));
        Tcc tcc = tccService.buscarComAcesso(envio.getEntrega().getTcc().getId(), usuario);
        if (envio.isRascunho() && !tcc.pertenceAoAluno(usuarioId)) {
            throw new AcessoNegadoException("Rascunhos só podem ser vistos pelo aluno.");
        }
        return armazenamento.carregar(envio.getArquivo());
    }
}
