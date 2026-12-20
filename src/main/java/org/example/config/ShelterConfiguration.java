package org.example.config;

import com.zaxxer.hikari.HikariDataSource;
import org.example.repository.jdbc.JdbcAdopterRepository;
import org.example.repository.jdbc.JdbcAdoptionRequestRepository;
import org.example.repository.jdbc.JdbcAnimalRepository;
import org.example.repository.jdbc.JdbcExecutor;
import org.example.service.ShelterService;
import org.example.transaction.JdbcTransactionManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ShelterConfiguration {

    @Bean(destroyMethod = "close")
    public HikariDataSource dataSource() {
        HikariDataSource dataSource = DatabaseConfig.createDataSource();
        try {
            DatabaseMigration.migrate(dataSource);
            return dataSource;
        } catch (RuntimeException e) {
            dataSource.close();
            throw e;
        }
    }

    @Bean
    public ShelterService shelterService(HikariDataSource dataSource) {
        JdbcTransactionManager manager = new JdbcTransactionManager(dataSource);
        JdbcExecutor executor = new JdbcExecutor(dataSource, manager);

        return new ShelterService(
                new JdbcAnimalRepository(executor),
                new JdbcAdopterRepository(executor),
                new JdbcAdoptionRequestRepository(executor),
                manager
        );
    }
}
