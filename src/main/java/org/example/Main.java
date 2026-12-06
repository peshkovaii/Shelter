package org.example;

import com.zaxxer.hikari.HikariDataSource;
import org.example.config.DatabaseConfig;
import org.example.config.DatabaseMigration;
import org.example.factory.ConsoleUIFactory;
import org.example.repository.AdopterRepository;
import org.example.repository.AdoptionRequestRepository;
import org.example.repository.AnimalRepository;
import org.example.repository.jdbc.JdbcAdopterRepository;
import org.example.repository.jdbc.JdbcAdoptionRequestRepository;
import org.example.repository.jdbc.JdbcAnimalRepository;
import org.example.repository.jdbc.JdbcExecutor;
import org.example.service.ShelterService;
import org.example.transaction.JdbcTransactionManager;

public class Main {

    public static void main(String[] args) {
        try (HikariDataSource dataSource =
                     DatabaseConfig.createDataSource()) {

            DatabaseMigration.migrate(dataSource);

            JdbcTransactionManager transactionManager =
                    new JdbcTransactionManager(dataSource);

            JdbcExecutor executor =
                    new JdbcExecutor(dataSource, transactionManager);

            AnimalRepository animalRepository =
                    new JdbcAnimalRepository(executor);

            AdopterRepository adopterRepository =
                    new JdbcAdopterRepository(executor);

            AdoptionRequestRepository requestRepository =
                    new JdbcAdoptionRequestRepository(executor);

            ShelterService service = new ShelterService(
                    animalRepository,
                    adopterRepository,
                    requestRepository,
                    transactionManager
            );

            ConsoleUIFactory.create(service).run();
        }
    }
}