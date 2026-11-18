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
 * não é atualizada quando acrescentamos valores novos (como os eventos da Sprint 5),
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
        try {
            jdbc.execute("ALTER TABLE historico DROP CONSTRAINT IF EXISTS historico_tipo_evento_check");
        } catch (Exception e) {
            LOG.warn("Não foi possível ajustar a restrição da tabela historico: {}", e.getMessage());
        }
    }
}
