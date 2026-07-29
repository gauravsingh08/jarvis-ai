package com.gaurav.jarvis.config;

import com.pgvector.PGvector;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DelegatingDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Secondary datasource for PostgreSQL + pgvector.
 * MySQL remains the primary Spring Data JPA datasource for chat history —
 * vectors never pollute the conversational schema (and vice versa).
 */
@Configuration
@EnableConfigurationProperties(VectorProperties.class)
@ConditionalOnProperty(prefix = "jarvis.vector", name = "enabled", havingValue = "true", matchIfMissing = true)
public class VectorDataSourceConfig {

    @Bean(name = "vectorDataSource")
    public DataSource vectorDataSource(VectorProperties properties) {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(properties.getDatasource().getUrl());
        dataSource.setUsername(properties.getDatasource().getUsername());
        dataSource.setPassword(properties.getDatasource().getPassword());
        dataSource.setDriverClassName("org.postgresql.Driver");
        dataSource.setMaximumPoolSize(5);
        dataSource.setPoolName("jarvis-vector-pool");
        // Register PGvector on every borrowed connection so JDBC maps the vector type.
        return new DelegatingDataSource(dataSource) {
            @Override
            public Connection getConnection() throws SQLException {
                Connection connection = super.getConnection();
                PGvector.registerTypes(connection);
                return connection;
            }

            @Override
            public Connection getConnection(String username, String password) throws SQLException {
                Connection connection = super.getConnection(username, password);
                PGvector.registerTypes(connection);
                return connection;
            }
        };
    }

    @Bean(name = "vectorJdbcTemplate")
    public JdbcTemplate vectorJdbcTemplate(@Qualifier("vectorDataSource") DataSource vectorDataSource) {
        return new JdbcTemplate(vectorDataSource);
    }
}
