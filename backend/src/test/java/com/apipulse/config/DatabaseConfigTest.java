package com.apipulse.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DatabaseConfigTest {

    @Test
    void convertsProviderPostgresUrlToJdbcUrlAndCredentials() {
        DatabaseConfig.ConnectionSettings settings = DatabaseConfig.parsePostgresUrl(
                "postgres://apipulse:p%3Asecret@db.example:5432/apipulse?sslmode=require");

        assertEquals("jdbc:postgresql://db.example:5432/apipulse?sslmode=require", settings.jdbcUrl());
        assertEquals("apipulse", settings.username());
        assertEquals("p:secret", settings.password());
    }

    @Test
    void usesDefaultPostgresPortWhenProviderOmitsIt() {
        DatabaseConfig.ConnectionSettings settings = DatabaseConfig.parsePostgresUrl(
                "postgresql://apipulse:secret@db.example/apipulse");

        assertEquals("jdbc:postgresql://db.example:5432/apipulse", settings.jdbcUrl());
    }
}
