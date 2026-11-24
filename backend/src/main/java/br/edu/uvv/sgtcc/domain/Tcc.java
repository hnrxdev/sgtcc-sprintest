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
                "TCC cadastrado com o tema \"" + tema + "\"", orientador, dataInicio.atStartOfDay());
    }

    /**
     * Sprint 5 — US01: o orientador cadastra o TCC de um aluno.
     * Método fábrica: valida os dados antes de criar o objeto.
     * (A regra "um TCC em andamento por aluno" depende do banco e fica no serviço.)
     */
    public static Tcc cadastrar(String tema, LocalDate dataInicio, Aluno aluno, ProfessorOrientador orientador,
                                LocalDate hoje) {
        String temaValido = validarTema(tema);
        if (dataInicio == null) {
            throw new RegraNegocioException("Informe a data de início do TCC.");
        }
        if (dataInicio.isAfter(hoje)) {
            throw new RegraNegocioException("A data de início não pode estar no futuro.");
        }
        return new Tcc(temaValido, dataInicio, aluno, orientador);
    }

    // ------------------------------------------------------------------ comportamento

    /** Sprint 6 — transfere o TCC e registra o motivo no histórico. */
    public void transferirOrientacao(ProfessorOrientador novoOrientador, String motivo, LocalDateTime momento) {
        if (novoOrientador == null || novoOrientador == orientador || orientadoPor(novoOrientador.getId())) {
            throw new RegraNegocioException("Escolha outro professor orientador.");
        }
        if (motivo == null || motivo.isBlank() || motivo.length() > 1000) {
            throw new RegraNegocioException("Informe o motivo da troca com até 1000 caracteres.");
        }
        registrarEvento(TipoEvento.ORIENTACAO_TRANSFERIDA,
                "Orientação transferida de " + orientador.getNome() + " para " + novoOrientador.getNome()
                        + ". Motivo: " + motivo.strip(), orientador, momento);
        orientador = novoOrientador;
    }

    /** Sprint 5 — US01: o orientador corrige ou muda o tema do TCC (só enquanto está em andamento). */
    public void alterarTema(String novoTema, LocalDateTime momento) {
        garantirEmAndamento();
        String temaValido = validarTema(novoTema);
        if (temaValido.equals(tema)) {
            return;
        }
        registrarEvento(TipoEvento.TEMA_ALTERADO,
                "Tema alterado de \"" + tema + "\" para \"" + temaValido + "\"", orientador, momento);
        this.tema = temaValido;
    }

    /**
     * Sprint 5 — US01: o orientador muda a situação do TCC.
     * <ul>
     *   <li>EM_ANDAMENTO → CONCLUIDO: só depois que a versão final foi encaminhada à banca;</li>
     *   <li>EM_ANDAMENTO → REPROVADO: exige o motivo;</li>
     *   <li>CONCLUIDO/REPROVADO → EM_ANDAMENTO (reabrir): exige o motivo.</li>
     * </ul>
     */
    public void alterarSituacao(SituacaoTcc nova, String motivo, LocalDateTime momento) {
        if (nova == null) {
            throw new RegraNegocioException("Informe a nova situação do TCC.");
        }
        if (nova == situacao) {
            return;
        }
        String motivoLimpo = motivo == null || motivo.isBlank() ? null : motivo.trim();
        switch (nova) {
            case CONCLUIDO -> {
                garantirEmAndamento();
                if (getSituacaoVersaoFinal() != SituacaoVersaoFinal.ENCAMINHADA_BANCA) {
                    throw new RegraNegocioException(
                            "Só é possível concluir o TCC depois que a versão final for encaminhada à banca.");
                }
                registrarEvento(TipoEvento.TCC_CONCLUIDO,
                        "TCC concluído" + (motivoLimpo != null ? ": " + motivoLimpo : ""), orientador, momento);
            }
            case REPROVADO -> {
                garantirEmAndamento();
                exigirMotivo(motivoLimpo, "reprovar");
                registrarEvento(TipoEvento.TCC_REPROVADO, "TCC reprovado: " + motivoLimpo, orientador, momento);
            }
            case EM_ANDAMENTO -> {
                exigirMotivo(motivoLimpo, "reabrir");
                registrarEvento(TipoEvento.TCC_REABERTO, "TCC reaberto: " + motivoLimpo, orientador, momento);
            }
        }
        this.situacao = nova;
    }

    private static void exigirMotivo(String motivo, String acao) {
        if (motivo == null) {
            throw new RegraNegocioException("Informe o motivo para " + acao + " o TCC.");
        }
    }

    private static String validarTema(String tema) {
        if (tema == null || tema.isBlank()) {
            throw new RegraNegocioException("Informe o tema do TCC.");
        }
        String limpo = tema.trim();
        if (limpo.length() > 300) {
            throw new RegraNegocioException("O tema deve ter no máximo 300 caracteres.");
        }
        return limpo;
    }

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

    /** Pacote: Entrega usa para bloquear envios e revisões de TCC concluído ou reprovado. */
    void garantirEmAndamento() {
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

    public boolean isEmAndamento() {
        return situacao == SituacaoTcc.EM_ANDAMENTO;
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
