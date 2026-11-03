package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "revisao")
public class Revisao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "envio_id", unique = true)
    private Envio envio;

    @Column(length = 2000)
    private String parecer;

    @Column(nullable = false)
    private LocalDateTime dataRevisao;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ResultadoRevisao resultado;

    @OneToOne(mappedBy = "revisao", cascade = CascadeType.ALL, orphanRemoval = true)
    private Correcao correcao;

    /** Documento com as anotações do orientador (opcional) — "Ver documento revisado" no protótipo. */
    @Embedded
    private ArquivoArmazenado arquivoRevisado;

    protected Revisao() {
    }

    Revisao(Envio envio, ResultadoRevisao resultado, String parecer, ArquivoArmazenado arquivoRevisado,
            LocalDateTime momento) {
        this.envio = envio;
        this.resultado = resultado;
        this.parecer = parecer;
        this.arquivoRevisado = arquivoRevisado;
        this.dataRevisao = momento;
    }

    void solicitarCorrecao(String descricao, LocalDateTime momento) {
        if (descricao == null || descricao.isBlank()) {
            throw new RegraNegocioException("Descreva as correções necessárias.");
        }
        this.correcao = new Correcao(this, descricao.trim(), momento);
    }

    public Long getId() {
        return id;
    }

    public Envio getEnvio() {
        return envio;
    }

    public String getParecer() {
        return parecer;
    }

    public LocalDateTime getDataRevisao() {
        return dataRevisao;
    }

    public ResultadoRevisao getResultado() {
        return resultado;
    }

    public Correcao getCorrecao() {
        return correcao;
    }

    public ArquivoArmazenado getArquivoRevisado() {
        return arquivoRevisado;
    }
}
