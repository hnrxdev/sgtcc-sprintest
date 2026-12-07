package br.edu.uvv.sgtcc.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * O Hibernate cria as colunas de enum com uma restrição CHECK listando os valores
 * que o enum tinha quando a tabela foi criada. Com ddl-auto=update essa restrição
 * não é atualizada quando acrescentamos valores novos (como os eventos da Sprint 5 ou a troca de CANCELADO por REPROVADO),
 * e o banco passaria a recusar esses eventos. Remover a restrição resolve isso sem
 * precisar apagar o banco. Se ela não existir, nada acontece.
 */
@Component
public class AjusteEsquemaBanco implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(AjusteEsquemaBanco.class);

    private final JdbcTemplate jdbc;

    public AjusteEsquemaBanco(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        executar("ALTER TABLE historico DROP CONSTRAINT IF EXISTS historico_tipo_evento_check");
        // Sprint 7: as notificações também usam os tipos de evento novos (convites e avaliação da banca).
        executar("ALTER TABLE notificacao DROP CONSTRAINT IF EXISTS notificacao_tipo_evento_check");
        // A primeira versão da Sprint 7 gravava a nota de cada avaliador no histórico, que o aluno lê.
        executar("UPDATE historico SET descricao = regexp_replace(descricao, ' com nota [0-9]+,[0-9]+$', '') "
                + "WHERE tipo_evento = 'AVALIACAO_ENCERRADA'");
        // A situação CANCELADO passou a se chamar REPROVADO: a restrição antiga recusaria o valor novo.
        executar("ALTER TABLE tcc DROP CONSTRAINT IF EXISTS tcc_situacao_check");
        // Bancos criados antes da troca ainda guardam os nomes antigos; sem isso o Hibernate não lê essas linhas.
        executar("UPDATE tcc SET situacao = 'REPROVADO' WHERE situacao = 'CANCELADO'");
        executar("UPDATE historico SET tipo_evento = 'TCC_REPROVADO' WHERE tipo_evento = 'TCC_CANCELADO'");
    }

    private void executar(String sql) {
        try {
            jdbc.execute(sql);
        } catch (Exception e) {
            LOG.warn("Não foi possível ajustar o esquema do banco ({}): {}", sql, e.getMessage());
        }
    }
}
