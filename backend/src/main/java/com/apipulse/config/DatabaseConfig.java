package com.apipulse.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.util.StringUtils;

@Configuration
public class DatabaseConfig {

    @Bean
    DataSource dataSource(
            Environment environment,
            @Value("${spring.datasource.url}") String configuredUrl,
            @Value("${spring.datasource.username}") String configuredUsername,
            @Value("${spring.datasource.password}") String configuredPassword,
            @Value("${spring.datasource.hikari.maximum-pool-size:3}") int maximumPoolSize,
            @Value("${spring.datasource.hikari.minimum-idle:0}") int minimumIdle,
            @Value("${spring.datasource.hikari.connection-timeout:10000}") long connectionTimeout,
            @Value("${spring.datasource.hikari.validation-timeout:5000}") long validationTimeout) {

        String providerUrl = environment.getProperty("DATABASE_URL");
        String jdbcUrl = configuredUrl;
        String username = configuredUsername;
        String password = configuredPassword;

        if (providerUrl != null && (providerUrl.startsWith("postgres://")
                || providerUrl.startsWith("postgresql://"))) {
            ConnectionSettings settings = parsePostgresUrl(providerUrl);
            jdbcUrl = settings.jdbcUrl();
            username = settings.username();
            password = settings.password();
        }

        HikariConfig config = new HikariConfig();
        config.setPoolName("ApiPulsePool");
        config.setDriverClassName("org.postgresql.Driver");
        config.setJdbcUrl(jdbcUrl);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(Math.max(1, maximumPoolSize));
        config.setMinimumIdle(Math.max(0, Math.min(minimumIdle, maximumPoolSize)));
        config.setConnectionTimeout(connectionTimeout);
        config.setValidationTimeout(validationTimeout);

        // Keep liveness startup independent from a temporarily unavailable database.
        // The first real database operation will establish a connection and still fail
        // normally if the database cannot be reached.
        config.setInitializationFailTimeout(-1);

        return new HikariDataSource(config);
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
        return new ConnectionSettings(
                jdbcUrl,
                URLDecoder.decode(credentials[0].replace("+", "%2B"), StandardCharsets.UTF_8),
                URLDecoder.decode(credentials[1].replace("+", "%2B"), StandardCharsets.UTF_8));
    }

    record ConnectionSettings(String jdbcUrl, String username, String password) {}
}
