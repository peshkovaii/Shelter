package org.example.repository.jdbc;

import org.example.core.Animal;
import org.example.core.enums.AnimalStatus;
import org.example.core.enums.Species;
import org.example.repository.AnimalRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAnimalRepository implements AnimalRepository {

    private static final String INSERT_SQL = """
            INSERT INTO animals
            (name, species, breed, age, status, arrival_date)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id
            """;

    private static final String UPDATE_SQL = """
            UPDATE animals
            SET name = ?, species = ?, breed = ?,
                age = ?, status = ?, arrival_date = ?
            WHERE id = ?
            """;

    private static final String FIND_BY_ID_SQL = """
            SELECT id, name, species, breed, age, status, arrival_date
            FROM animals
            WHERE id = ?
            """;

    private static final String FIND_ALL_SQL = """
            SELECT id, name, species, breed, age, status, arrival_date
            FROM animals
            ORDER BY id
            """;

    private static final String DELETE_SQL =
            "DELETE FROM animals WHERE id = ?";

    private final JdbcExecutor executor;

    public JdbcAnimalRepository(JdbcExecutor executor) {
        this.executor = executor;
    }

    @Override
    public Animal save(Animal animal) {
        return animal.getId() == null
                ? insert(animal)
                : update(animal);
    }

    private Animal insert(Animal animal) {
        return executor.execute(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(INSERT_SQL)) {

                setParameters(statement, animal);

                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalStateException(
                                "Не получен ID животного"
                        );
                    }

                    animal.setId(rs.getLong("id"));
                    return animal;
                }
            }
        });
    }

    private Animal update(Animal animal) {
        return executor.execute(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(UPDATE_SQL)) {

                setParameters(statement, animal);
                statement.setLong(7, animal.getId());

                if (statement.executeUpdate() == 0) {
                    throw new IllegalArgumentException(
                            "Животное не найдено"
                    );
                }

                return animal;
            }
        });
    }

    private void setParameters(
            PreparedStatement statement,
            Animal animal
    ) throws SQLException {
        statement.setString(1, animal.getName());
        statement.setString(2, animal.getSpecies().name());
        statement.setString(3, animal.getBreed());
        statement.setInt(4, animal.getAge());
        statement.setString(5, animal.getStatus().name());
        statement.setObject(6, animal.getArrivalDate());
    }

    @Override
    public Optional<Animal> findById(Long id) {
        return executor.execute(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(FIND_BY_ID_SQL)) {

                statement.setLong(1, id);

                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next()
                            ? Optional.of(mapRow(rs))
                            : Optional.empty();
                }
            }
        });
    }

    @Override
    public List<Animal> findAll() {
        return executor.execute(connection -> {
            List<Animal> animals = new ArrayList<>();

            try (PreparedStatement statement =
                         connection.prepareStatement(FIND_ALL_SQL);
                 ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {
                    animals.add(mapRow(rs));
                }
            }

            return animals;
        });
    }

    @Override
    public void deleteById(Long id) {
        executor.execute(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(DELETE_SQL)) {

                statement.setLong(1, id);
                statement.executeUpdate();
            }

            return null;
        });
    }

    private Animal mapRow(ResultSet rs) throws SQLException {
        Animal animal = new Animal();

        animal.setId(rs.getLong("id"));
        animal.setName(rs.getString("name"));
        animal.setSpecies(
                Species.valueOf(rs.getString("species"))
        );
        animal.setBreed(rs.getString("breed"));
        animal.setAge(rs.getInt("age"));
        animal.setStatus(
                AnimalStatus.valueOf(rs.getString("status"))
        );
        animal.setArrivalDate(
                rs.getObject("arrival_date", LocalDate.class)
        );

        return animal;
    }
}