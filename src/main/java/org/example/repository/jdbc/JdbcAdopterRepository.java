package org.example.repository.jdbc;

import org.example.core.Adopter;
import org.example.repository.AdopterRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAdopterRepository implements AdopterRepository {

    private static final String INSERT_SQL = """
            INSERT INTO adopters (full_name, phone, mail)
            VALUES (?, ?, ?)
            RETURNING id
            """;

    private static final String UPDATE_SQL = """
            UPDATE adopters
            SET full_name = ?, phone = ?, mail = ?
            WHERE id = ?
            """;

    private static final String FIND_BY_ID_SQL = """
            SELECT id, full_name, phone, mail
            FROM adopters
            WHERE id = ?
            """;

    private static final String FIND_ALL_SQL = """
            SELECT id, full_name, phone, mail
            FROM adopters
            ORDER BY id
            """;

    private static final String DELETE_SQL =
            "DELETE FROM adopters WHERE id = ?";

    private final JdbcExecutor executor;

    public JdbcAdopterRepository(JdbcExecutor executor) {
        this.executor = executor;
    }

    @Override
    public Adopter save(Adopter adopter) {
        return adopter.getId() == null
                ? insert(adopter)
                : update(adopter);
    }

    private Adopter insert(Adopter adopter) {
        return executor.execute(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(INSERT_SQL)) {

                setParameters(statement, adopter);

                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalStateException(
                                "Не получен ID усыновителя"
                        );
                    }

                    adopter.setId(rs.getLong("id"));
                    return adopter;
                }
            }
        });
    }

    private Adopter update(Adopter adopter) {
        return executor.execute(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(UPDATE_SQL)) {

                setParameters(statement, adopter);
                statement.setLong(4, adopter.getId());

                if (statement.executeUpdate() == 0) {
                    throw new IllegalArgumentException(
                            "Усыновитель не найден"
                    );
                }

                return adopter;
            }
        });
    }

    private void setParameters(
            PreparedStatement statement,
            Adopter adopter
    ) throws SQLException {
        statement.setString(1, adopter.getFullName());
        statement.setString(2, adopter.getPhone());
        statement.setString(3, adopter.getMail());
    }

    @Override
    public Optional<Adopter> findById(Long id) {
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
    public List<Adopter> findAll() {
        return executor.execute(connection -> {
            List<Adopter> adopters = new ArrayList<>();

            try (PreparedStatement statement =
                         connection.prepareStatement(FIND_ALL_SQL);
                 ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {
                    adopters.add(mapRow(rs));
                }
            }

            return adopters;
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

    private Adopter mapRow(ResultSet rs) throws SQLException {
        Adopter adopter = new Adopter();

        adopter.setId(rs.getLong("id"));
        adopter.setFullName(rs.getString("full_name"));
        adopter.setPhone(rs.getString("phone"));
        adopter.setMail(rs.getString("mail"));

        return adopter;
    }
}