package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Sprint 7 — avaliação de um membro da banca (orientador ou avaliador que aceitou o convite).
 * US19: o membro registra a nota (0 a 10, com até uma casa decimal) e a mensagem, e pode
 * corrigi-las enquanto a avaliação estiver aberta.
 * US20: depois de encerrada, a avaliação não pode mais ser alterada.
 */
@Entity
@Table(name = "avaliacao_banca", uniqueConstraints = @UniqueConstraint(columnNames = {"tcc_id", "membro_id"}))
public class AvaliacaoBanca {

    public static final BigDecimal NOTA_MAXIMA = BigDecimal.TEN;
    public static final int TAMANHO_MAXIMO_MENSAGEM = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tcc_id")
    private Tcc tcc;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "membro_id")
    private Usuario membro;

    @Column(nullable = false, precision = 4, scale = 1)
    private BigDecimal nota;

    @Column(nullable = false, length = TAMANHO_MAXIMO_MENSAGEM)
    private String mensagem;

    @Column(nullable = false)
    private LocalDateTime dataRegistro;

    @Column(nullable = false)
    private boolean encerrada;

    private LocalDateTime dataEncerramento;

    protected AvaliacaoBanca() {
    }

    AvaliacaoBanca(Tcc tcc, Usuario membro) {
        this.tcc = tcc;
        this.membro = membro;
    }

    void registrar(BigDecimal novaNota, String novaMensagem, LocalDateTime momento) {
        if (encerrada) {
            throw new RegraNegocioException("Você já encerrou a sua avaliação e não pode mais alterá-la.");
        }
        this.nota = validarNota(novaNota);
        this.mensagem = validarMensagem(novaMensagem);
        this.dataRegistro = momento;
    }

    void encerrar(LocalDateTime momento) {
        if (encerrada) {
            throw new RegraNegocioException("Você já encerrou a sua avaliação.");
        }
        this.encerrada = true;
        this.dataEncerramento = momento;
    }

    static BigDecimal validarNota(BigDecimal nota) {
        if (nota == null) {
            throw new RegraNegocioException("Informe a nota do TCC.");
        }
        if (nota.signum() < 0 || nota.compareTo(NOTA_MAXIMA) > 0) {
            throw new RegraNegocioException("A nota deve estar entre 0 e 10.");
        }
        if (nota.stripTrailingZeros().scale() > 1) {
            throw new RegraNegocioException("A nota pode ter no máximo uma casa decimal.");
        }
        return nota.setScale(1);
    }

    private static String validarMensagem(String mensagem) {
        if (mensagem == null || mensagem.isBlank()) {
            throw new RegraNegocioException("Escreva a mensagem da avaliação para o orientador.");
        }
        String limpa = mensagem.trim();
        if (limpa.length() > TAMANHO_MAXIMO_MENSAGEM) {
            throw new RegraNegocioException("A mensagem deve ter no máximo " + TAMANHO_MAXIMO_MENSAGEM + " caracteres.");
        }
        return limpa;
    }

    public boolean doMembro(Long usuarioId) {
        return membro.mesmoUsuario(usuarioId);
    }

    public Long getId() {
        return id;
    }

    public Usuario getMembro() {
        return membro;
    }

    public BigDecimal getNota() {
        return nota;
    }

    public String getMensagem() {
        return mensagem;
    }

    public LocalDateTime getDataRegistro() {
        return dataRegistro;
    }

    public boolean isEncerrada() {
        return encerrada;
    }

    public LocalDateTime getDataEncerramento() {
        return dataEncerramento;
    }
}
