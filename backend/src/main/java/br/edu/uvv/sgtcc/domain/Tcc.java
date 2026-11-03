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
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Raiz do agregado: as entregas, a versão final e o histórico só são alterados
 * através dos métodos desta classe (ou de Entrega, que pertence ao TCC).
 * Assim toda mudança importante fica registrada no histórico automaticamente,
 * e o histórico acompanha o TCC mesmo se o orientador mudar (US12/US13).
 */
@Entity
@Table(name = "tcc")
public class Tcc {

    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 300)
    private String tema;

    @Column(nullable = false)
    private LocalDate dataInicio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SituacaoTcc situacao = SituacaoTcc.EM_ANDAMENTO;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "aluno_id")
    private Aluno aluno;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "orientador_id")
    private ProfessorOrientador orientador;

    @OneToMany(mappedBy = "tcc", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("prazo ASC, id ASC")
    private List<Entrega> entregas = new ArrayList<>();

    @OneToOne(mappedBy = "tcc", cascade = CascadeType.ALL, orphanRemoval = true)
    private VersaoFinal versaoFinal;

    @OneToMany(mappedBy = "tcc", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dataHora DESC, id DESC")
    private List<RegistroHistorico> historico = new ArrayList<>();

    protected Tcc() {
    }

    public Tcc(String tema, LocalDate dataInicio, Aluno aluno, ProfessorOrientador orientador) {
        this.tema = tema;
        this.dataInicio = dataInicio;
        this.aluno = aluno;
        this.orientador = orientador;
        registrarEvento(TipoEvento.TCC_CADASTRADO,
                "TCC cadastrado com o tema \"" + tema + "\"", orientador, dataInicio.atTime(9, 0));
    }

    // ------------------------------------------------------------------ comportamento

    /** Sprint 4 — US03: o orientador solicita uma entrega ao aluno. */
    public Entrega solicitarEntrega(String titulo, String descricao, LocalDate prazo, LocalDateTime momento) {
        garantirEmAndamento();
        if (titulo == null || titulo.isBlank()) {
            throw new RegraNegocioException("Informe o título da entrega.");
        }
        if (prazo == null) {
            throw new RegraNegocioException("Informe o prazo da entrega.");
        }
        if (prazo.isBefore(momento.toLocalDate())) {
            throw new RegraNegocioException("O prazo da entrega não pode estar no passado.");
        }
        titulo = titulo.trim();
        descricao = descricao == null || descricao.isBlank() ? null : descricao.trim();
        Entrega entrega = new Entrega(this, titulo, descricao, prazo);
        entregas.add(entrega);
        registrarEvento(TipoEvento.ENTREGA_SOLICITADA,
                "Entrega solicitada: " + titulo + " (prazo " + prazo.format(DATA_BR) + ")", orientador, momento);
        return entrega;
    }

    /** Sprint 3 — o aluno encaminha a versão final da monografia para o orientador. */
    public VersaoFinal enviarVersaoFinalAoOrientador(ArquivoArmazenado arquivo, String observacoes, LocalDateTime momento) {
        garantirEmAndamento();
        VersaoFinal versao = versaoFinal != null ? versaoFinal : new VersaoFinal(this);
        boolean substituicao = versao.getSituacao() == SituacaoVersaoFinal.ENVIADA_AO_ORIENTADOR;
        versao.registrarEnvioDoAluno(arquivo, observacoes, momento); // valida antes de ligar ao TCC
        versaoFinal = versao;
        registrarEvento(TipoEvento.VERSAO_FINAL_ENVIADA,
                (substituicao ? "Versão final substituída" : "Versão final enviada")
                        + " ao orientador " + orientador.getNome() + " (" + arquivo.getNomeOriginal() + ")",
                aluno, momento);
        return versaoFinal;
    }

    /** US14 — o orientador encaminha a versão final para a banca, com cópia para ele mesmo. */
    public void encaminharVersaoFinalParaBanca(Collection<ProfessorAvaliador> avaliadores, String observacoes,
                                               LocalDateTime momento) {
        garantirEmAndamento();
        if (versaoFinal == null) {
            throw new RegraNegocioException("O aluno ainda não enviou a versão final do TCC.");
        }
        versaoFinal.encaminharParaBanca(avaliadores, observacoes, momento);
        String nomes = avaliadores.stream().map(Usuario::getNome).collect(Collectors.joining(", "));
        registrarEvento(TipoEvento.VERSAO_FINAL_ENCAMINHADA,
                "Versão final encaminhada à banca avaliadora: " + nomes + " (cópia para o orientador)",
                orientador, momento);
    }

    /** Pacote: Entrega também registra eventos no histórico do TCC ao qual pertence. */
    void registrarEvento(TipoEvento tipo, String descricao, Usuario autor, LocalDateTime momento) {
        historico.add(new RegistroHistorico(this, tipo, descricao, autor.getNome(), momento));
    }

    private void garantirEmAndamento() {
        if (situacao != SituacaoTcc.EM_ANDAMENTO) {
            throw new RegraNegocioException("Este TCC não está em andamento.");
        }
    }

    // ------------------------------------------------------------------ consultas

    public boolean pertenceAoAluno(Long alunoId) {
        return aluno.mesmoUsuario(alunoId);
    }

    public boolean orientadoPor(Long professorId) {
        return orientador.mesmoUsuario(professorId);
    }

    public boolean avaliadoPor(Long avaliadorId) {
        return versaoFinal != null && versaoFinal.temAvaliador(avaliadorId);
    }

    public SituacaoVersaoFinal getSituacaoVersaoFinal() {
        return versaoFinal == null ? SituacaoVersaoFinal.AGUARDANDO_ENVIO : versaoFinal.getSituacao();
    }

    // ------------------------------------------------------------------ getters

    public Long getId() {
        return id;
    }

    public String getTema() {
        return tema;
    }

    public LocalDate getDataInicio() {
        return dataInicio;
    }

    public SituacaoTcc getSituacao() {
        return situacao;
    }

    public Aluno getAluno() {
        return aluno;
    }

    public ProfessorOrientador getOrientador() {
        return orientador;
    }

    public List<Entrega> getEntregas() {
        return Collections.unmodifiableList(entregas);
    }

    public VersaoFinal getVersaoFinal() {
        return versaoFinal;
    }

    public List<RegistroHistorico> getHistorico() {
        return Collections.unmodifiableList(historico);
    }
}
