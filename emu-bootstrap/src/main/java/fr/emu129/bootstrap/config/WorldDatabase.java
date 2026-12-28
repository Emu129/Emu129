package fr.emu129.bootstrap.config;

import javax.sql.DataSource;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.zaxxer.hikari.HikariDataSource;

/** La base monde et ses outils d'accès. */
public record WorldDatabase(HikariDataSource dataSource, JdbcTemplate jdbc, TransactionTemplate transaction) {

    WorldDatabase(HikariDataSource dataSource) {
        this(dataSource, new JdbcTemplate(dataSource), transactionOn(dataSource));
    }

    private static TransactionTemplate transactionOn(DataSource dataSource) {
        return new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    void close() {
        dataSource.close();
    }
}
