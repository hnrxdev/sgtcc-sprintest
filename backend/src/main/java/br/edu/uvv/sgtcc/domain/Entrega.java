package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Uma entrega solicitada pelo orientador. Guarda todos os envios do aluno
 * (versão 1, 2, 3...), preservando o histórico (critério de aceite da US08).
 */
@Entity
@Table(name = "entrega")
public class Entrega {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tcc_id")
    private Tcc tcc;

    @Column(nullable = false)
    private String titulo;

    @Column(length = 1000)
    private String descricao;

    @Column(nullable = false)
    private LocalDate prazo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SituacaoEntrega situacao = SituacaoEntrega.PENDENTE;

    @OneToMany(mappedBy = "entrega", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<Envio> envios = new ArrayList<>();

    protected Entrega() {
    }

    /** Só o TCC cria entregas (ver {@link Tcc#solicitarEntrega}). */
    Entrega(Tcc tcc, String titulo, String descricao, LocalDate prazo) {
        this.tcc = tcc;
        this.titulo = titulo;
        this.descricao = descricao;
        this.prazo = prazo;
    }

    // ------------------------------------------------------------------ US05 — enviar entrega

    /**
     * Botão "Salvar como Rascunho": guarda o arquivo, mas não avisa o orientador
     * e não muda a situação da entrega. Existe no máximo um rascunho por entrega.
     */
    public Envio salvarRascunho(ArquivoArmazenado arquivo, String observacoes, LocalDateTime momento) {
        garantirQuePermiteEnvio();
        if (arquivo == null) {
            throw new RegraNegocioException("Selecione um arquivo para salvar o rascunho.");
        }
        Optional<Envio> rascunhoAtual = getRascunho();
        if (rascunhoAtual.isPresent()) {
            rascunhoAtual.get().substituirArquivo(arquivo, observacoes, momento);
            return rascunhoAtual.get();
        }
        Envio rascunho = Envio.novoRascunho(this, arquivo, observacoes, momento);
        envios.add(rascunho);
        return rascunho;
    }

    /**
     * Botão "Enviar para Revisão": registra um envio oficial (com número de versão e data)
     * e sinaliza ao orientador que a entrega está pronta para revisão.
     * Se nenhum arquivo novo for informado, o rascunho salvo é usado.
     */
    public Envio enviarParaRevisao(ArquivoArmazenado arquivo, String observacoes, LocalDateTime momento) {
        garantirQuePermiteEnvio();
        boolean reenvio = situacao == SituacaoEntrega.CORRECAO_SOLICITADA;
        Optional<Envio> rascunho = getRascunho();

        Envio envio;
        if (arquivo != null) {
            rascunho.ifPresent(envios::remove); // o arquivo novo substitui o rascunho
            envio = Envio.novoEnvioOficial(this, arquivo, observacoes, proximaVersao(), momento);
            envios.add(envio);
        } else {
            envio = rascunho.orElseThrow(() -> new RegraNegocioException(
                    "Anexe o arquivo da entrega (PDF ou DOCX) antes de enviar para revisão."));
            envio.oficializar(proximaVersao(), observacoes, momento);
        }

        situacao = SituacaoEntrega.EM_REVISAO;
        tcc.registrarEvento(TipoEvento.ENTREGA_ENVIADA,
                (reenvio ? "Reenvio corrigido da " : "Envio da ") + titulo + " (versão " + envio.getVersao()
                        + ", arquivo " + envio.getArquivo().getNomeOriginal() + ") — pronta para revisão",
                tcc.getAluno(), momento);
        return envio;
    }

    // ------------------------------------------------------------------ Sprint 4 — US06/07/09 revisão

    /** Mantido para compatibilidade (dados de exemplo): revisão sem documento revisado. */
    public Revisao registrarRevisao(ResultadoRevisao resultado, String parecer, String descricaoCorrecao,
                                    LocalDateTime momento) {
        return registrarRevisao(resultado, parecer, descricaoCorrecao, null, momento);
    }

    /**
     * US06 — o orientador revisa o último envio e registra o resultado:
     * APROVADO conclui a entrega (US09); CORRECAO_NECESSARIA pede correções (US07)
     * e libera o reenvio para o aluno (US08).
     *
     * @param arquivoRevisado documento com as anotações do orientador (opcional)
     */
    public Revisao registrarRevisao(ResultadoRevisao resultado, String parecer, String descricaoCorrecao,
                                    ArquivoArmazenado arquivoRevisado, LocalDateTime momento) {
        validarRevisao(resultado, parecer, descricaoCorrecao);
        Envio envio = getUltimoEnvio().orElseThrow(
                () -> new RegraNegocioException("Esta entrega ainda não possui envio."));
        Revisao revisao = envio.registrarRevisao(resultado, parecer.trim(), descricaoCorrecao, arquivoRevisado, momento);

        if (resultado == ResultadoRevisao.APROVADO) {
            situacao = SituacaoEntrega.CONCLUIDA;
            tcc.registrarEvento(TipoEvento.REVISAO_APROVADA,
                    "Revisão da " + titulo + " aprovada — entrega concluída. Parecer: " + parecer.trim(),
                    tcc.getOrientador(), momento);
        } else {
            situacao = SituacaoEntrega.CORRECAO_SOLICITADA;
            tcc.registrarEvento(TipoEvento.CORRECAO_SOLICITADA,
                    "Correção solicitada na " + titulo + ": " + descricaoCorrecao.trim(),
                    tcc.getOrientador(), momento);
        }
        return revisao;
    }

    /**
     * Regras da revisão, separadas para o serviço poder validar ANTES de gravar
     * o documento revisado em disco.
     */
    public void validarRevisao(ResultadoRevisao resultado, String parecer, String descricaoCorrecao) {
        tcc.garantirEmAndamento();
        if (!situacao.permiteRevisao()) {
            String motivo = switch (situacao) {
                case CONCLUIDA -> "Esta entrega já foi concluída.";
                case CORRECAO_SOLICITADA -> "As correções já foram solicitadas. Aguarde o reenvio do aluno.";
                default -> "O aluno ainda não enviou esta entrega para revisão.";
            };
            throw new RegraNegocioException(motivo);
        }
        if (resultado == null) {
            throw new RegraNegocioException("Informe o resultado da revisão.");
        }
        if (parecer == null || parecer.isBlank()) {
            throw new RegraNegocioException("Registre o parecer da revisão.");
        }
        if (resultado == ResultadoRevisao.CORRECAO_NECESSARIA && (descricaoCorrecao == null || descricaoCorrecao.isBlank())) {
            throw new RegraNegocioException("Descreva as correções necessárias.");
        }
    }

    // ------------------------------------------------------------------ consultas

    public Optional<Envio> getRascunho() {
        return envios.stream().filter(Envio::isRascunho).findFirst();
    }

    public List<Envio> getEnviosOficiais() {
        return envios.stream().filter(envio -> !envio.isRascunho()).toList();
    }

    public Optional<Envio> getUltimoEnvio() {
        List<Envio> oficiais = getEnviosOficiais();
        return oficiais.isEmpty() ? Optional.empty() : Optional.of(oficiais.get(oficiais.size() - 1));
    }

    public boolean isAtrasada(LocalDate hoje) {
        return situacao.permiteEnvio() && prazo.isBefore(hoje);
    }

    private int proximaVersao() {
        return getEnviosOficiais().size() + 1;
    }

    /** Público para o serviço validar antes de gravar o arquivo em disco. */
    public void garantirQuePermiteEnvio() {
        tcc.garantirEmAndamento();
        if (!situacao.permiteEnvio()) {
            String motivo = situacao == SituacaoEntrega.EM_REVISAO
                    ? "Esta entrega já foi enviada e está aguardando a revisão do orientador."
                    : "Esta entrega já foi concluída.";
            throw new RegraNegocioException(motivo);
        }
    }

    // ------------------------------------------------------------------ getters

    public Long getId() {
        return id;
    }

    public Tcc getTcc() {
        return tcc;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public LocalDate getPrazo() {
        return prazo;
    }

    public SituacaoEntrega getSituacao() {
        return situacao;
    }

    public List<Envio> getEnvios() {
        return Collections.unmodifiableList(envios);
    }
}
