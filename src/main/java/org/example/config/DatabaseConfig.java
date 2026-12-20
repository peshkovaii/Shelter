package org.example.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

public final class DatabaseConfig {

    private DatabaseConfig() {
    }

    public static HikariDataSource createDataSource() {
        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(getEnv("DB_URL"));
        config.setUsername(getEnv("DB_USERNAME"));
        config.setPassword(getEnv("DB_PASSWORD"));

        config.setMaximumPoolSize(
                Integer.parseInt(getEnv("DB_MAX_POOL_SIZE"))
        );

        return new HikariDataSource(config);
    }

    private static String getEnv(String name) {
        String value = System.getenv(name);

        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Не задана переменная окружения: " + name
            );
        }

        return value;
    }
}