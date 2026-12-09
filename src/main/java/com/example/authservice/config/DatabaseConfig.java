package com.example.authservice.config;

import com.zaxxer.hikari.HikariDataSource;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.io.IOException;

/**
 * Uses the PostgreSQL database given in DB_URL. When it is not set, an embedded
 * PostgreSQL server is started so the application runs without any local setup.
 */
@Slf4j
@Configuration
public class DatabaseConfig {

    private EmbeddedPostgres embeddedPostgres;

    @Bean
    public DataSource dataSource(@Value("${app.datasource.url}") String url,
                                 @Value("${app.datasource.username}") String username,
                                 @Value("${app.datasource.password}") String password) throws IOException {
        HikariDataSource dataSource = new HikariDataSource();

        if (StringUtils.hasText(url)) {
            log.info("Connecting to PostgreSQL at {}", url);
            dataSource.setJdbcUrl(url);
            dataSource.setUsername(username);
            dataSource.setPassword(password);
        } else {
            embeddedPostgres = EmbeddedPostgres.builder().start();
            log.info("DB_URL not set - started embedded PostgreSQL on port {}", embeddedPostgres.getPort());
            dataSource.setJdbcUrl(embeddedPostgres.getJdbcUrl("postgres", "postgres"));
            dataSource.setUsername("postgres");
        }
        return dataSource;
    }

    @PreDestroy
    public void stopEmbeddedPostgres() throws IOException {
        if (embeddedPostgres != null) {
            embeddedPostgres.close();
        }
    }
}
