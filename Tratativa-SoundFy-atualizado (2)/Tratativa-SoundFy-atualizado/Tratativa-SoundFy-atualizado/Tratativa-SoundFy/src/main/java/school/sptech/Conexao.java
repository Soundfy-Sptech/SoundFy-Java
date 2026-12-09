package school.sptech;

import org.apache.commons.dbcp2.BasicDataSource;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.SQLException;

public class Conexao {

    private final BasicDataSource basicDataSource;
    private final JdbcTemplate jdbcTemplate;

    public Conexao(Ambiente ambiente) {
        String host = ambiente.get("DB_HOST");
        String porta = ambiente.get("DB_PORT");
        String banco = ambiente.get("DB_DATABASE");

        basicDataSource = new BasicDataSource();
        basicDataSource.setUrl("jdbc:mysql://" + host + ":" + porta + "/" + banco
                + "?useSSL=false&allowPublicKeyRetrieval=true&useAffectedRows=true");
        basicDataSource.setUsername(ambiente.get("DB_USER"));
        basicDataSource.setPassword(ambiente.get("DB_PASSWORD"));

        jdbcTemplate = new JdbcTemplate(basicDataSource);
    }

    public JdbcTemplate getJdbcTemplate() {
        return jdbcTemplate;
    }

}