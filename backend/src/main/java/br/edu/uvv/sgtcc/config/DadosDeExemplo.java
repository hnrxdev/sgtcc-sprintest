package br.edu.uvv.sgtcc.config;

import br.edu.uvv.sgtcc.domain.Aluno;
import br.edu.uvv.sgtcc.domain.ArquivoArmazenado;
import br.edu.uvv.sgtcc.domain.Entrega;
import br.edu.uvv.sgtcc.domain.Notificacao;
import br.edu.uvv.sgtcc.domain.ProfessorAvaliador;
import br.edu.uvv.sgtcc.domain.ProfessorOrientador;
import br.edu.uvv.sgtcc.domain.ResultadoRevisao;
import br.edu.uvv.sgtcc.domain.Tcc;
import br.edu.uvv.sgtcc.domain.Usuario;
import br.edu.uvv.sgtcc.repository.NotificacaoRepository;
import br.edu.uvv.sgtcc.repository.TccRepository;
import br.edu.uvv.sgtcc.repository.UsuarioRepository;
import br.edu.uvv.sgtcc.service.ArmazenamentoArquivoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Popula o banco H2 com usuários, TCCs e entregas em vários estados, para
 * demonstrar as user stories da Sprint 3. Todos os usuários usam a senha 123456.
 * As datas são relativas ao dia de hoje, para a demonstração sempre fazer sentido.
 */
@Component
@ConditionalOnProperty(name = "sgtcc.dados-exemplo", havingValue = "true")
public class DadosDeExemplo implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DadosDeExemplo.class);
    private static final String SENHA_PADRAO = "123456";

    private final UsuarioRepository usuarioRepository;
    private final TccRepository tccRepository;
    private final NotificacaoRepository notificacaoRepository;
    private final ArmazenamentoArquivoService armazenamento;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    private LocalDate hoje;

    public DadosDeExemplo(UsuarioRepository usuarioRepository, TccRepository tccRepository,
                          NotificacaoRepository notificacaoRepository, ArmazenamentoArquivoService armazenamento,
                          PasswordEncoder passwordEncoder, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.tccRepository = tccRepository;
        this.notificacaoRepository = notificacaoRepository;
        this.armazenamento = armazenamento;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return;
        }
        hoje = LocalDate.now(clock);
        String senha = passwordEncoder.encode(SENHA_PADRAO);

        // ---------------------------------------------------------------- professores
        ProfessorOrientador jorge = salvar(new ProfessorOrientador(
                "Jorge Augusto Moreira Croscob", "jorge.croscob@uvv.br", "prof001", senha));
        ProfessorOrientador marina = salvar(new ProfessorOrientador(
                "Marina Lopes Andrade", "marina.andrade@uvv.br", "prof002", senha));
        ProfessorAvaliador ricardo = salvar(new ProfessorAvaliador(
                "Dr. Ricardo Martins", "ricardo.martins@uvv.br", "aval001", senha, "UVV"));
        ProfessorAvaliador julia = salvar(new ProfessorAvaliador(
                "Profa. Dra. Julia Mendes", "julia.mendes@uvv.br", "aval002", senha, "UVV"));
        ProfessorAvaliador claudia = salvar(new ProfessorAvaliador(
                "Profa. Dra. Claudia Nunes", "claudia.nunes@ufes.br", "aval003", senha, "UFES (avaliadora externa)"));

        // ---------------------------------------------------------------- alunos
        Aluno feliphe = salvar(aluno("Feliphe Dal Col S", "feliphe.dalcol", "202310001", senha, LocalDate.of(2003, 5, 14)));
        Aluno ana = salvar(aluno("Ana Beatriz Souza", "ana.souza", "202310002", senha, LocalDate.of(2002, 11, 3)));
        Aluno lucas = salvar(aluno("Lucas Pereira Ramos", "lucas.ramos", "202310003", senha, LocalDate.of(2003, 1, 22)));
        Aluno rafael = salvar(aluno("Rafael Costa Lima", "rafael.lima", "202310004", senha, LocalDate.of(2002, 8, 9)));
        Aluno camila = salvar(aluno("Camila Rocha Teixeira", "camila.teixeira", "202310005", senha, LocalDate.of(2003, 3, 30)));

        // ---------------------------------------------------------------- TCC 1: entregas em todos os estados
        Tcc tccFeliphe = new Tcc("Desenvolvimento de Sistema Web para Gerenciamento de TCC",
                hoje.minusDays(75), feliphe, jorge);
        Entrega proposta = tccFeliphe.solicitarEntrega("Entrega 01 - Proposta",
                "Tema, problema, objetivos e justificativa do trabalho", hoje.minusDays(60), dia(-74, 10));
        proposta.enviarParaRevisao(pdf("proposta_tcc.pdf", "Proposta de TCC"), "Segue a proposta inicial.", dia(-62, 20));
        proposta.registrarRevisao(ResultadoRevisao.APROVADO, "Excelente introdução. Siga para os requisitos.",
                null, dia(-58, 10));

        Entrega requisitos = tccFeliphe.solicitarEntrega("Entrega 02 - Introdução e Requisitos",
                "Capítulo 1 e especificação das user stories", hoje.minusDays(40), dia(-57, 9));
        requisitos.enviarParaRevisao(pdf("requisitos_v1.pdf", "Introdução e Requisitos (v1)"), null, dia(-42, 22));
        requisitos.registrarRevisao(ResultadoRevisao.CORRECAO_NECESSARIA, "Bom trabalho, mas o DER precisa de ajustes.",
                "Ajustar os relacionamentos 1:N no Diagrama Entidade-Relacionamento e atualizar a especificação da US08.",
                dia(-39, 14));
        requisitos.enviarParaRevisao(pdf("requisitos_v2.pdf", "Introdução e Requisitos (v2)"),
                "Relacionamentos corrigidos e US08 atualizada.", dia(-35, 19));
        requisitos.registrarRevisao(ResultadoRevisao.APROVADO, "Correções atendidas. Entrega concluída.", null,
                dia(-33, 11));

        Entrega prototipo = tccFeliphe.solicitarEntrega("Entrega 03 - Protótipo de Telas",
                "", hoje.minusDays(20), dia(-32, 9));
        prototipo.enviarParaRevisao(pdf("prototipo_figma.pdf", "Protótipo de Telas"), null, dia(-22, 21));
        prototipo.registrarRevisao(ResultadoRevisao.CORRECAO_NECESSARIA, "Telas bem organizadas.",
                "Padronizar as cores dos status e incluir a tela de versão final e banca.", dia(-18, 16));

        Entrega diagramas = tccFeliphe.solicitarEntrega("Entrega 04 - Diagramas UML",
                "Diagrama de classes e DER revisados", hoje.minusDays(5), dia(-17, 9));
        diagramas.enviarParaRevisao(pdf("diagramas_uml.pdf", "Diagramas UML"),
                "Inclui o diagrama de classes e o DER atualizados.", dia(-6, 23));

        tccFeliphe.solicitarEntrega("Entrega 05 - Implementação (Sprint 3)",
                "Código-fonte e evidências das user stories da Sprint 3", hoje.plusDays(10), dia(-5, 9));

        // ---------------------------------------------------------------- TCC 2: versão final aguardando o orientador
        Tcc tccAna = new Tcc("Aplicativo para Monitoramento da Qualidade do Ar em Vila Velha",
                hoje.minusDays(90), ana, jorge);
        concluir(tccAna, "Entrega 01 - Proposta", -70);
        concluir(tccAna, "Entrega 02 - Fundamentação Teórica", -45);
        concluir(tccAna, "Entrega 03 - Desenvolvimento e Resultados", -15);
        tccAna.enviarVersaoFinalAoOrientador(pdf("monografia_final_ana_souza.pdf", "Monografia - Versão Final"),
                "Versão final com as correções da última revisão.", dia(-1, 18));
        // Sprint 7: Ricardo já aceitou o convite; o de Claudia aguarda resposta (US17)
        tccAna.convidarParaBanca(List.of(ricardo, claudia), jorge, dia(-1, 19));
        tccAna.responderConvite(ricardo, true, null, dia(-1, 20));

        // ---------------------------------------------------------------- TCC 3: já encaminhado à banca
        Tcc tccLucas = new Tcc("Chatbot com IA para Atendimento da Secretaria Acadêmica",
                hoje.minusDays(95), lucas, jorge);
        concluir(tccLucas, "Entrega 01 - Proposta", -75);
        concluir(tccLucas, "Entrega 02 - Protótipo do Chatbot", -40);
        concluir(tccLucas, "Entrega 03 - Avaliação com Usuários", -12);
        tccLucas.enviarVersaoFinalAoOrientador(pdf("monografia_final_lucas_ramos.pdf", "Monografia - Versão Final"),
                null, dia(-6, 15));
        tccLucas.convidarParaBanca(List.of(ricardo, julia), jorge, dia(-8, 10));
        tccLucas.responderConvite(ricardo, true, null, dia(-7, 9));
        tccLucas.responderConvite(julia, true, null, dia(-7, 15));
        tccLucas.encaminharVersaoFinalParaBanca("Segue a versão final para leitura antes da defesa.", dia(-4, 10));
        tccLucas.agendarApresentacao(dia(-1, 14), dia(-4, 11)); // já aconteceu: a avaliação está aberta (US19)

        // ---------------------------------------------------------------- TCC 4: início, com entrega atrasada
        Tcc tccRafael = new Tcc("Análise de Desempenho de Bancos de Dados NoSQL", hoje.minusDays(30), rafael, jorge);
        tccRafael.solicitarEntrega("Entrega 01 - Proposta", "Tema, problema e objetivos",
                hoje.minusDays(2), dia(-29, 9));
        tccRafael.solicitarEntrega("Entrega 02 - Revisão Bibliográfica", "Estado da arte sobre bancos NoSQL",
                hoje.plusDays(25), dia(-29, 9));

        // ---------------------------------------------------------------- TCC 5: outra orientadora
        Tcc tccCamila = new Tcc("Gamificação no Ensino de Programação", hoje.minusDays(40), camila, marina);
        Entrega propostaCamila = tccCamila.solicitarEntrega("Entrega 01 - Proposta", "Tema, problema e objetivos",
                hoje.plusDays(3), dia(-39, 9));
        propostaCamila.enviarParaRevisao(pdf("proposta_camila.pdf", "Proposta de TCC"), null, dia(-1, 20));

        tccRepository.saveAll(List.of(tccFeliphe, tccAna, tccLucas, tccRafael, tccCamila));

        // ---------------------------------------------------------------- notificações
        avisar(jorge, "Feliphe Dal Col S enviou a Entrega 04 - Diagramas UML (versão 1) para revisão.", tccFeliphe, -6);
        avisar(jorge, "Ana Beatriz Souza enviou a versão final do TCC \"" + tccAna.getTema()
                + "\" para sua análise e encaminhamento à banca.", tccAna, -1);
        avisar(feliphe, "Jorge Augusto Moreira Croscob solicitou correções na Entrega 03 - Protótipo de Telas.",
                tccFeliphe, -18);
        avisar(lucas, "Sua versão final foi encaminhada à banca avaliadora: Dr. Ricardo Martins, Profa. Dra. Julia Mendes.",
                tccLucas, -4);
        String trabalhoLucas = "\"" + tccLucas.getTema() + "\" (Lucas Pereira Ramos)";
        avisar(ricardo, "Você recebeu a versão final do TCC " + trabalhoLucas + " para avaliação.", tccLucas, -4);
        avisar(julia, "Você recebeu a versão final do TCC " + trabalhoLucas + " para avaliação.", tccLucas, -4);
        avisar(claudia, jorge.getNome() + " convidou você para compor a banca do TCC \"" + tccAna.getTema()
                + "\" (Ana Beatriz Souza). Responda ao convite em Bancas.", tccAna, -1);

        LOG.info("Dados de exemplo carregados. Logins (senha {}): aluno 202310001, professor prof001, avaliador aval001",
                SENHA_PADRAO);
    }

    // ---------------------------------------------------------------- auxiliares

    private <T extends Usuario> T salvar(T usuario) {
        return usuarioRepository.save(usuario);
    }

    private static Aluno aluno(String nome, String login, String matricula, String senha, LocalDate nascimento) {
        return new Aluno(nome, login + "@aluno.uvv.br", matricula, senha, "Ciência da Computação", null, nascimento);
    }

    /** Cria uma entrega já concluída (enviada e aprovada) com prazo em "hoje + diasPrazo". */
    private void concluir(Tcc tcc, String titulo, int diasPrazo) {
        Entrega entrega = tcc.solicitarEntrega(titulo, "Conforme o cronograma do semestre",
                hoje.plusDays(diasPrazo), dia(diasPrazo - 15, 9));
        String arquivo = titulo.toLowerCase().replaceAll("[^a-z0-9]+", "_") + ".pdf";
        entrega.enviarParaRevisao(pdf(arquivo, titulo), null, dia(diasPrazo - 2, 20));
        entrega.registrarRevisao(ResultadoRevisao.APROVADO, "Entrega aprovada.", null, dia(diasPrazo + 1, 10));
    }

    private ArquivoArmazenado pdf(String nomeArquivo, String titulo) {
        byte[] conteudo = PdfSimples.gerar(titulo, List.of(
                "SGTCC - arquivo de exemplo gerado automaticamente.",
                "Arquivo: " + nomeArquivo,
                "Substitua por um documento real ao testar o envio."));
        return armazenamento.salvar(nomeArquivo, conteudo);
    }

    private LocalDateTime dia(int diasAPartirDeHoje, int hora) {
        return hoje.plusDays(diasAPartirDeHoje).atTime(hora, 0);
    }

    private void avisar(Usuario destinatario, String mensagem, Tcc tcc, int dias) {
        notificacaoRepository.save(new Notificacao(destinatario, mensagem, tcc.getId(), dia(dias, 12)));
    }
}
