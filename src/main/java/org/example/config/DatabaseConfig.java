package org.example.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public final class DatabaseConfig {

    private static final int MAX_POOL_SIZE = 5;

    private DatabaseConfig() {
    }

    public static HikariDataSource createDataSource() {
        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(getEnv("DB_URL", "jdbc:postgresql://localhost:5433/shelter"));

        config.setUsername(getEnv("DB_USERNAME", "shelter_user"));

        config.setPassword(getEnv("DB_PASSWORD", "shelter_password"));

        config.setMaximumPoolSize(MAX_POOL_SIZE);

        return new HikariDataSource(config);
    }

    private static String getEnv(String name, String defaultValue) {
        String value = System.getenv(name);

        return value == null || value.isBlank() ? defaultValue : value;
    }
}