package org.example.integration;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.example.config.DatabaseMigration;
import org.example.core.Adopter;
import org.example.core.AdoptionRequest;
import org.example.core.Animal;
import org.example.core.enums.AnimalStatus;
import org.example.core.enums.RequestStatus;
import org.example.core.enums.Species;
import org.example.repository.jdbc.JdbcAdopterRepository;
import org.example.repository.jdbc.JdbcAdoptionRequestRepository;
import org.example.repository.jdbc.JdbcAnimalRepository;
import org.example.repository.jdbc.JdbcExecutor;
import org.example.service.ShelterService;
import org.example.transaction.JdbcTransactionManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class JdbcIntegrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16");

    private static HikariDataSource dataSource;

    private JdbcAnimalRepository animalRepository;
    private JdbcAdopterRepository adopterRepository;
    private JdbcAdoptionRequestRepository requestRepository;
    private JdbcTransactionManager transactionManager;
    private ShelterService service;

    @BeforeAll
    static void initializeDatabase() {
        HikariConfig config = new HikariConfig();

        config.setJdbcUrl(POSTGRES.getJdbcUrl());
        config.setUsername(POSTGRES.getUsername());
        config.setPassword(POSTGRES.getPassword());

        dataSource = new HikariDataSource(config);

        DatabaseMigration.migrate(dataSource);
    }

    @BeforeEach
    void setUp() throws SQLException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {

            statement.executeUpdate("""
                    TRUNCATE TABLE adoption_requests, animals, adopters
                    RESTART IDENTITY
                    """);
        }

        transactionManager = new JdbcTransactionManager(dataSource);

        JdbcExecutor executor =
                new JdbcExecutor(dataSource, transactionManager);

        animalRepository = new JdbcAnimalRepository(executor);
        adopterRepository = new JdbcAdopterRepository(executor);
        requestRepository =
                new JdbcAdoptionRequestRepository(executor);

        service = new ShelterService(
                animalRepository,
                adopterRepository,
                requestRepository,
                transactionManager
        );
    }

    @AfterAll
    static void closeDatabase() {
        if (dataSource != null) {
            dataSource.close();
        }
    }

    @Test
    void shouldSaveAndFindAnimal() {
        Animal animal = new Animal(
                "Barsik", Species.CAT, "Siberian", 3
        );

        animalRepository.save(animal);

        assertNotNull(animal.getId());

        Animal saved = animalRepository
                .findById(animal.getId())
                .orElseThrow();

        assertEquals("Barsik", saved.getName());
        assertEquals(Species.CAT, saved.getSpecies());
        assertEquals("Siberian", saved.getBreed());
        assertEquals(3, saved.getAge());
    }

    @Test
    void shouldUpdateAnimal() {
        Animal animal = animalRepository.save(
                new Animal("Rex", Species.DOG, "Shepherd", 3)
        );

        animal.setStatus(AnimalStatus.ADOPTED);
        animalRepository.save(animal);

        Animal updated = animalRepository
                .findById(animal.getId())
                .orElseThrow();

        assertEquals(AnimalStatus.ADOPTED, updated.getStatus());
    }

    @Test
    void shouldDeleteAnimal() {
        Animal animal = animalRepository.save(
                new Animal("Rex", Species.DOG, "Shepherd", 3)
        );

        animalRepository.deleteById(animal.getId());

        assertFalse(
                animalRepository.findById(animal.getId()).isPresent()
        );
    }

    @Test
    void shouldSaveAndFindAdopter() {
        Adopter adopter = adopterRepository.save(
                new Adopter(
                        "Ivan Petrov",
                        "+79001234567",
                        "ivan@example.com"
                )
        );

        assertNotNull(adopter.getId());

        Adopter saved = adopterRepository
                .findById(adopter.getId())
                .orElseThrow();

        assertEquals("Ivan Petrov", saved.getFullName());
        assertEquals("ivan@example.com", saved.getMail());
    }

    @Test
    void shouldApproveRequestAndRejectOtherRequests() {
        Animal animal = service.addAnimal(
                new Animal("Rex", Species.DOG, "Shepherd", 3)
        );

        Adopter firstAdopter = service.addAdopter(
                new Adopter(
                        "Ivan Petrov",
                        "+79001234567",
                        "ivan@example.com"
                )
        );

        Adopter secondAdopter = service.addAdopter(
                new Adopter(
                        "Petr Ivanov",
                        "+79007654321",
                        "petr@example.com"
                )
        );

        AdoptionRequest firstRequest = service.createRequest(
                animal.getId(),
                firstAdopter.getId()
        );

        AdoptionRequest secondRequest = service.createRequest(
                animal.getId(),
                secondAdopter.getId()
        );

        service.approveRequest(firstRequest.getId());

        assertEquals(
                AnimalStatus.ADOPTED,
                animalRepository.findById(animal.getId())
                        .orElseThrow().getStatus()
        );

        assertEquals(
                RequestStatus.APPROVED,
                requestRepository.findById(firstRequest.getId())
                        .orElseThrow().getStatus()
        );

        assertEquals(
                RequestStatus.REJECTED,
                requestRepository.findById(secondRequest.getId())
                        .orElseThrow().getStatus()
        );
    }

    @Test
    void shouldRollbackTransactionOnFailure() {
        Animal animal = animalRepository.save(
                new Animal("Rex", Species.DOG, "Shepherd", 3)
        );

        assertThrows(IllegalStateException.class, () ->
                transactionManager.execute(() -> {
                    animal.setStatus(AnimalStatus.ADOPTED);
                    animalRepository.save(animal);

                    adopterRepository.save(
                            new Adopter(
                                    "Ivan Petrov",
                                    "+79001234567",
                                    "ivan@example.com"
                            )
                    );

                    throw new IllegalStateException(
                            "Искусственная ошибка"
                    );
                })
        );

        Animal saved = animalRepository
                .findById(animal.getId())
                .orElseThrow();

        assertEquals(AnimalStatus.IN_SHELTER, saved.getStatus());
        assertTrue(adopterRepository.findAll().isEmpty());
    }
}