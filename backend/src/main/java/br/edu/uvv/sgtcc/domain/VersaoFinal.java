package br.edu.uvv.sgtcc.domain;

import br.edu.uvv.sgtcc.exception.RegraNegocioException;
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
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Versão final da monografia. Passa por dois momentos:
 * 1) o aluno envia para o orientador (ENVIADA_AO_ORIENTADOR);
 * 2) o orientador encaminha para a banca (ENCAMINHADA_BANCA), escolhendo os avaliadores.
 */
@Entity
@Table(name = "versao_final")
public class VersaoFinal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "tcc_id", unique = true)
    private Tcc tcc;

    @Embedded
    private ArquivoArmazenado arquivo;

    @Column(length = 2000)
    private String observacoesAluno;

    private LocalDateTime dataEnvioOrientador;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SituacaoVersaoFinal situacao = SituacaoVersaoFinal.AGUARDANDO_ENVIO;

    private LocalDateTime dataEncaminhamento;

    @Column(length = 2000)
    private String observacoesOrientador;

    @ManyToMany
    @JoinTable(name = "versao_final_avaliador",
            joinColumns = @JoinColumn(name = "versao_final_id"),
            inverseJoinColumns = @JoinColumn(name = "avaliador_id"))
    private Set<ProfessorAvaliador> avaliadores = new LinkedHashSet<>();

    protected VersaoFinal() {
    }

    VersaoFinal(Tcc tcc) {
        this.tcc = tcc;
    }

    void registrarEnvioDoAluno(ArquivoArmazenado novoArquivo, String observacoes, LocalDateTime momento) {
        if (situacao == SituacaoVersaoFinal.ENCAMINHADA_BANCA) {
            throw new RegraNegocioException(
                    "A versão final já foi encaminhada à banca e não pode mais ser substituída.");
        }
        if (novoArquivo == null) {
            throw new RegraNegocioException("Anexe o arquivo PDF da versão final.");
        }
        this.arquivo = novoArquivo;
        this.observacoesAluno = observacoes == null || observacoes.isBlank() ? null : observacoes.trim();
        this.dataEnvioOrientador = momento;
        this.situacao = SituacaoVersaoFinal.ENVIADA_AO_ORIENTADOR;
    }

    void encaminharParaBanca(Collection<ProfessorAvaliador> banca, String observacoes, LocalDateTime momento) {
        if (situacao == SituacaoVersaoFinal.ENCAMINHADA_BANCA) {
            throw new RegraNegocioException("Esta versão final já foi encaminhada à banca.");
        }
        if (situacao != SituacaoVersaoFinal.ENVIADA_AO_ORIENTADOR) {
            throw new RegraNegocioException("O aluno ainda não enviou a versão final do TCC.");
        }
        if (banca == null || banca.isEmpty()) {
            throw new RegraNegocioException(
                    "A banca ainda não tem avaliadores. Convide professores e aguarde ao menos um aceite.");
        }
        this.avaliadores.clear();
        this.avaliadores.addAll(banca);
        this.observacoesOrientador = observacoes == null || observacoes.isBlank() ? null : observacoes.trim();
        this.dataEncaminhamento = momento;
        this.situacao = SituacaoVersaoFinal.ENCAMINHADA_BANCA;
    }

    /** Sprint 7 — quem aceita o convite depois do encaminhamento também recebe a versão final. */
    void incluirAvaliador(ProfessorAvaliador avaliador) {
        if (situacao != SituacaoVersaoFinal.ENCAMINHADA_BANCA) {
            throw new RegraNegocioException("A versão final ainda não foi encaminhada à banca.");
        }
        if (!temAvaliador(avaliador.getId())) {
            avaliadores.add(avaliador);
        }
    }

    public boolean temAvaliador(Long avaliadorId) {
        return avaliadores.stream().anyMatch(avaliador -> avaliador.mesmoUsuario(avaliadorId));
    }

    public Long getId() {
        return id;
    }

    public Tcc getTcc() {
        return tcc;
    }

    public ArquivoArmazenado getArquivo() {
        return arquivo;
    }

    public String getObservacoesAluno() {
        return observacoesAluno;
    }

    public LocalDateTime getDataEnvioOrientador() {
        return dataEnvioOrientador;
    }

    public SituacaoVersaoFinal getSituacao() {
        return situacao;
    }

    public LocalDateTime getDataEncaminhamento() {
        return dataEncaminhamento;
    }

    public String getObservacoesOrientador() {
        return observacoesOrientador;
    }

    public Set<ProfessorAvaliador> getAvaliadores() {
        return Collections.unmodifiableSet(avaliadores);
    }
}
