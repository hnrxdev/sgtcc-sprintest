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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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

    /** Sprint 7 — convites da banca (US16 a US18). */
    @OneToMany(mappedBy = "tcc", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dataConvite ASC, id ASC")
    private List<ConviteBanca> convites = new ArrayList<>();

    /** Sprint 7 — avaliações dos membros da banca (US19 e US20). */
    @OneToMany(mappedBy = "tcc", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<AvaliacaoBanca> avaliacoes = new ArrayList<>();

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
     *   <li>EM_ANDAMENTO → CONCLUIDO: só depois que a versão final foi encaminhada à banca
     *       e todos os membros da banca encerraram a avaliação (Sprint 7);</li>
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
                if (!isAvaliacaoDaBancaConcluida()) {
                    throw new RegraNegocioException("Só é possível concluir o TCC depois que você e todos os "
                            + "avaliadores da banca encerrarem a avaliação.");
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

    /**
     * US14 — o orientador encaminha a versão final para a banca, com cópia para ele mesmo.
     * Sprint 7: a banca é formada pelos convites aceitos (US16 a US18). Quem aceitar
     * depois do encaminhamento também recebe a versão final (ver responderConvite).
     */
    public void encaminharVersaoFinalParaBanca(String observacoes, LocalDateTime momento) {
        garantirEmAndamento();
        if (versaoFinal == null) {
            throw new RegraNegocioException("O aluno ainda não enviou a versão final do TCC.");
        }
        List<ProfessorAvaliador> banca = getMembrosBanca();
        versaoFinal.encaminharParaBanca(banca, observacoes, momento);
        registrarEvento(TipoEvento.VERSAO_FINAL_ENCAMINHADA,
                "Versão final encaminhada à banca avaliadora: " + nomes(banca) + " (cópia para o orientador)",
                orientador, momento);
    }

    // ------------------------------------------------------------------ Sprint 7: banca

    /**
     * US16 (orientador) e US18 (avaliador que aceitou): convida professores avaliadores para a banca.
     * Valida todos os convidados antes de alterar qualquer convite.
     */
    public void convidarParaBanca(Collection<ProfessorAvaliador> convidados, Usuario quemConvida,
                                  LocalDateTime momento) {
        garantirEmAndamento();
        if (!podeConvidarParaBanca(quemConvida.getId())) {
            throw new RegraNegocioException(
                    "Somente o orientador e os avaliadores que aceitaram participar podem convidar para a banca.");
        }
        if (convidados == null || convidados.isEmpty()) {
            throw new RegraNegocioException("Selecione ao menos um professor avaliador para convidar.");
        }
        for (ProfessorAvaliador convidado : convidados) {
            Optional<ConviteBanca> existente = conviteDe(convidado.getId());
            if (membroDaBanca(convidado.getId())
                    || existente.isPresent() && existente.get().getSituacao().ativo()) {
                throw new RegraNegocioException(convidado.getNome() + " já foi convidado(a) para esta banca.");
            }
        }
        for (ProfessorAvaliador convidado : convidados) {
            Optional<ConviteBanca> existente = conviteDe(convidado.getId());
            if (existente.isPresent()) {
                existente.get().reenviar(quemConvida, momento);
            } else {
                convites.add(new ConviteBanca(this, convidado, quemConvida, momento));
            }
        }
        registrarEvento(TipoEvento.BANCA_CONVITE_ENVIADO,
                quemConvida.getNome() + " convidou " + nomes(convidados) + " para compor a banca", quemConvida, momento);
    }

    /** US17 — o avaliador aceita ou recusa o convite pendente. */
    public ConviteBanca responderConvite(ProfessorAvaliador avaliador, boolean aceitar, LocalDateTime momento) {
        garantirEmAndamento();
        ConviteBanca convite = conviteDe(avaliador.getId())
                .filter(ConviteBanca::isPendente)
                .orElseThrow(() -> new RegraNegocioException("Não há convite pendente para você nesta banca."));
        if (aceitar) {
            convite.aceitar(momento);
            if (getSituacaoVersaoFinal() == SituacaoVersaoFinal.ENCAMINHADA_BANCA) {
                versaoFinal.incluirAvaliador(avaliador); // a banca já recebeu o trabalho: ele também recebe
            }
            registrarEvento(TipoEvento.BANCA_CONVITE_ACEITO,
                    avaliador.getNome() + " aceitou participar da banca", avaliador, momento);
        } else {
            convite.recusar(momento);
            registrarEvento(TipoEvento.BANCA_CONVITE_RECUSADO,
                    avaliador.getNome() + " recusou o convite para a banca", avaliador, momento);
        }
        return convite;
    }

    /** US16 — o orientador cancela um convite que ainda não foi respondido. */
    public ConviteBanca cancelarConvite(Long avaliadorId, LocalDateTime momento) {
        garantirEmAndamento();
        ConviteBanca convite = conviteDe(avaliadorId)
                .orElseThrow(() -> new RegraNegocioException("Convite não encontrado nesta banca."));
        convite.cancelar(momento);
        registrarEvento(TipoEvento.BANCA_CONVITE_CANCELADO,
                "Convite de " + convite.getAvaliador().getNome() + " para a banca cancelado", orientador, momento);
        return convite;
    }

    /** US19 — o membro da banca registra (ou corrige) a nota e a mensagem da sua avaliação. */
    public AvaliacaoBanca registrarAvaliacao(Usuario membro, BigDecimal nota, String mensagem, LocalDateTime momento) {
        garantirPodeAvaliar(membro.getId());
        AvaliacaoBanca avaliacao = avaliacaoDe(membro.getId()).orElse(null);
        if (avaliacao == null) {
            AvaliacaoBanca nova = new AvaliacaoBanca(this, membro);
            nova.registrar(nota, mensagem, momento); // valida antes de ligar ao TCC
            avaliacoes.add(nova);
            return nova;
        }
        avaliacao.registrar(nota, mensagem, momento);
        return avaliacao;
    }

    /** US20 — o membro encerra a avaliação; depois disso ela não muda mais. */
    public AvaliacaoBanca encerrarAvaliacao(Usuario membro, LocalDateTime momento) {
        garantirPodeAvaliar(membro.getId());
        AvaliacaoBanca avaliacao = avaliacaoDe(membro.getId())
                .orElseThrow(() -> new RegraNegocioException(
                        "Registre a nota e a mensagem antes de encerrar a sua avaliação."));
        avaliacao.encerrar(momento);
        registrarEvento(TipoEvento.AVALIACAO_ENCERRADA,
                membro.getNome() + " encerrou a avaliação da banca com nota " + formatarNota(avaliacao.getNota()),
                membro, momento);
        return avaliacao;
    }

    private void garantirPodeAvaliar(Long usuarioId) {
        garantirEmAndamento();
        if (!podeAvaliar(usuarioId)) {
            throw new RegraNegocioException(
                    "Somente o orientador e os avaliadores que aceitaram participar da banca podem avaliar o TCC.");
        }
        if (getSituacaoVersaoFinal() != SituacaoVersaoFinal.ENCAMINHADA_BANCA) {
            throw new RegraNegocioException(
                    "A avaliação só pode ser registrada depois que a versão final for encaminhada à banca.");
        }
    }

    public static String formatarNota(BigDecimal nota) {
        return nota.setScale(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    private static String nomes(Collection<? extends Usuario> usuarios) {
        return usuarios.stream().map(Usuario::getNome).collect(Collectors.joining(", "));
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

    /**
     * Sprint 7 — avaliador que aceitou o convite. Os avaliadores escolhidos direto no
     * encaminhamento, antes da Sprint 7 (sem convite), também contam como membros.
     */
    public boolean membroDaBanca(Long avaliadorId) {
        return conviteDe(avaliadorId).map(ConviteBanca::isAceito).orElse(false) || avaliadoPor(avaliadorId);
    }

    /** US16 e US18 — quem pode convidar: o orientador e os avaliadores que aceitaram. */
    public boolean podeConvidarParaBanca(Long usuarioId) {
        return orientadoPor(usuarioId) || membroDaBanca(usuarioId);
    }

    /** US19 — quem avalia: o orientador e os avaliadores da banca. */
    public boolean podeAvaliar(Long usuarioId) {
        return orientadoPor(usuarioId) || membroDaBanca(usuarioId);
    }

    /** Avaliadores que compõem a banca (convites aceitos, mais os encaminhados antes da Sprint 7). */
    public List<ProfessorAvaliador> getMembrosBanca() {
        Stream<ProfessorAvaliador> aceitos = convites.stream().filter(ConviteBanca::isAceito)
                .map(ConviteBanca::getAvaliador);
        Stream<ProfessorAvaliador> encaminhados = versaoFinal == null ? Stream.empty()
                : versaoFinal.getAvaliadores().stream();
        List<ProfessorAvaliador> membros = new ArrayList<>();
        Stream.concat(aceitos, encaminhados).forEach(avaliador -> {
            if (membros.stream().noneMatch(m -> m.mesmoUsuario(avaliador.getId()))) {
                membros.add(avaliador);
            }
        });
        return membros;
    }

    public Optional<ConviteBanca> conviteDe(Long avaliadorId) {
        return convites.stream().filter(c -> c.doAvaliador(avaliadorId)).findFirst();
    }

    public Optional<AvaliacaoBanca> avaliacaoDe(Long usuarioId) {
        return avaliacoes.stream().filter(a -> a.doMembro(usuarioId)).findFirst();
    }

    /** US20 — o orientador e todos os avaliadores da banca encerraram a avaliação. */
    public boolean isAvaliacaoDaBancaConcluida() {
        if (getSituacaoVersaoFinal() != SituacaoVersaoFinal.ENCAMINHADA_BANCA || getMembrosBanca().isEmpty()) {
            return false;
        }
        return encerrou(orientador.getId())
                && getMembrosBanca().stream().allMatch(membro -> encerrou(membro.getId()));
    }

    /** Média das notas da banca; só existe depois que todos encerraram. */
    public Optional<BigDecimal> getMediaDaBanca() {
        if (!isAvaliacaoDaBancaConcluida()) {
            return Optional.empty();
        }
        List<BigDecimal> notas = new ArrayList<>();
        notas.add(avaliacaoDe(orientador.getId()).orElseThrow().getNota());
        getMembrosBanca().forEach(membro -> notas.add(avaliacaoDe(membro.getId()).orElseThrow().getNota()));
        BigDecimal soma = notas.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return Optional.of(soma.divide(BigDecimal.valueOf(notas.size()), 2, RoundingMode.HALF_UP));
    }

    private boolean encerrou(Long usuarioId) {
        return avaliacaoDe(usuarioId).map(AvaliacaoBanca::isEncerrada).orElse(false);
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

    public List<ConviteBanca> getConvites() {
        return Collections.unmodifiableList(convites);
    }

    public List<AvaliacaoBanca> getAvaliacoes() {
        return Collections.unmodifiableList(avaliacoes);
    }
}
