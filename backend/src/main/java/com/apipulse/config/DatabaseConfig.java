package com.apipulse.config;

import java.net.URI;
import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

@Configuration
public class DatabaseConfig {

    @Bean
    DataSource dataSource(Environment environment,
                          @Value("${spring.datasource.url}") String configuredUrl,
                          @Value("${spring.datasource.username}") String configuredUsername,
                          @Value("${spring.datasource.password}") String configuredPassword) {
        String providerUrl = environment.getProperty("DATABASE_URL");
        if (providerUrl != null && (providerUrl.startsWith("postgres://")
                || providerUrl.startsWith("postgresql://"))) {
            ConnectionSettings settings = parsePostgresUrl(providerUrl);
            return DataSourceBuilder.create()
                    .driverClassName("org.postgresql.Driver")
                    .url(settings.jdbcUrl())
                    .username(settings.username())
                    .password(settings.password())
                    .build();
        }

        return DataSourceBuilder.create()
                .driverClassName("org.postgresql.Driver")
                .url(configuredUrl)
                .username(configuredUsername)
                .password(configuredPassword)
                .build();
    }

    static ConnectionSettings parsePostgresUrl(String value) {
        URI uri = URI.create(value);
        if (!"postgres".equals(uri.getScheme()) && !"postgresql".equals(uri.getScheme())) {
            throw new IllegalArgumentException("DATABASE_URL must use postgres:// or postgresql://");
        }
        if (!StringUtils.hasText(uri.getHost()) || !StringUtils.hasText(uri.getPath())
                || uri.getPath().equals("/") || !StringUtils.hasText(uri.getUserInfo())) {
            throw new IllegalArgumentException("DATABASE_URL is missing host, database, or credentials");
        }

        String[] credentials = uri.getUserInfo().split(":", 2);
        if (credentials.length != 2 || !StringUtils.hasText(credentials[0])) {
            throw new IllegalArgumentException("DATABASE_URL must contain username and password");
        }

        String host = uri.getHost().contains(":") ? "[" + uri.getHost() + "]" : uri.getHost();
        int port = uri.getPort() > 0 ? uri.getPort() : 5432;
        String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
        String jdbcUrl = "jdbc:postgresql://" + host + ":" + port + uri.getRawPath() + query;
        return new ConnectionSettings(jdbcUrl, credentials[0], credentials[1]);
    }

    record ConnectionSettings(String jdbcUrl, String username, String password) {}
}
