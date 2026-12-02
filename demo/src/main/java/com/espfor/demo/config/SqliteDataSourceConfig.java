package com.espfor.demo.config;

import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.sql.DataSource;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class SqliteDataSourceConfig {

    private static final String SQLITE_PREFIX = "jdbc:sqlite:";

    @Bean
    @Primary
    @ConfigurationProperties("spring.datasource.hikari")
    public DataSource dataSource(DataSourceProperties properties) {
        ensureSqliteParentDirectoryExists(properties.getUrl());
        return properties.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }

    private void ensureSqliteParentDirectoryExists(String jdbcUrl) {
        if (jdbcUrl == null || !jdbcUrl.startsWith(SQLITE_PREFIX)) {
            return;
        }
        String filePart = jdbcUrl.substring(SQLITE_PREFIX.length());
        int queryIdx = filePart.indexOf('?');
        if (queryIdx >= 0) {
            filePart = filePart.substring(0, queryIdx);
        }
        if (filePart.isBlank() || filePart.startsWith(":memory:") || filePart.startsWith("file:")) {
            return;
        }
        Path dbPath = Paths.get(filePart).toAbsolutePath().normalize();
        Path parent = dbPath.getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException ex) {
                throw new IllegalStateException("Nao foi possivel criar diretorio para o banco SQLite: " + parent, ex);
            }
        }
    }
}
