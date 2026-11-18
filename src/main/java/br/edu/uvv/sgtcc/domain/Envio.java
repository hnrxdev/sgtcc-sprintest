package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Um arquivo enviado pelo aluno para uma entrega. Enquanto é rascunho não tem
 * número de versão; ao ser enviado para revisão recebe a versão e a data do envio.
 */
@Entity
@Table(name = "envio")
public class Envio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "entrega_id")
    private Entrega entrega;

    @Embedded
    private ArquivoArmazenado arquivo;

    @Column(length = 2000)
    private String observacoes;

    @Column(nullable = false)
    private LocalDateTime dataEnvio;

    /** null enquanto for rascunho. */
    private Integer versao;

    @Column(nullable = false)
    private boolean rascunho;

    @OneToOne(mappedBy = "envio", cascade = CascadeType.ALL, orphanRemoval = true)
    private Revisao revisao;

    protected Envio() {
    }

    private Envio(Entrega entrega, ArquivoArmazenado arquivo, String observacoes, Integer versao,
                  boolean rascunho, LocalDateTime momento) {
        this.entrega = entrega;
        this.arquivo = arquivo;
        this.observacoes = textoOuNulo(observacoes);
        this.versao = versao;
        this.rascunho = rascunho;
        this.dataEnvio = momento;
    }

    static Envio novoRascunho(Entrega entrega, ArquivoArmazenado arquivo, String observacoes, LocalDateTime momento) {
        return new Envio(entrega, arquivo, observacoes, null, true, momento);
    }

    static Envio novoEnvioOficial(Entrega entrega, ArquivoArmazenado arquivo, String observacoes, int versao,
                                  LocalDateTime momento) {
        return new Envio(entrega, arquivo, observacoes, versao, false, momento);
    }

    void substituirArquivo(ArquivoArmazenado novoArquivo, String novasObservacoes, LocalDateTime momento) {
        this.arquivo = novoArquivo;
        this.observacoes = textoOuNulo(novasObservacoes);
        this.dataEnvio = momento;
    }

    /** Transforma o rascunho em envio oficial. */
    void oficializar(int numeroVersao, String novasObservacoes, LocalDateTime momento) {
        this.rascunho = false;
        this.versao = numeroVersao;
        this.dataEnvio = momento;
        if (textoOuNulo(novasObservacoes) != null) {
            this.observacoes = novasObservacoes.trim();
        }
    }

    Revisao registrarRevisao(ResultadoRevisao resultado, String parecer, String descricaoCorrecao,
                             ArquivoArmazenado arquivoRevisado, LocalDateTime momento) {
        if (revisao != null) {
            throw new RegraNegocioException("Este envio já foi revisado.");
        }
        Revisao nova = new Revisao(this, resultado, parecer, arquivoRevisado, momento);
        if (resultado == ResultadoRevisao.CORRECAO_NECESSARIA) {
            nova.solicitarCorrecao(descricaoCorrecao, momento);
        }
        this.revisao = nova;
        return nova;
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    public Long getId() {
        return id;
    }

    public Entrega getEntrega() {
        return entrega;
    }

    public ArquivoArmazenado getArquivo() {
        return arquivo;
    }

    public String getObservacoes() {
        return observacoes;
    }

    public LocalDateTime getDataEnvio() {
        return dataEnvio;
    }

    public Integer getVersao() {
        return versao;
    }

    public boolean isRascunho() {
        return rascunho;
    }

    public Revisao getRevisao() {
        return revisao;
    }
}
