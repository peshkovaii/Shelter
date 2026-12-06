package org.example.repository.jdbc;

import org.example.core.AdoptionRequest;
import org.example.core.enums.RequestStatus;
import org.example.repository.AdoptionRequestRepository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAdoptionRequestRepository
        implements AdoptionRequestRepository {

    private static final String INSERT_SQL = """
            INSERT INTO adoption_requests
            (animal_id, adopter_id, created_date, status)
            VALUES (?, ?, ?, ?)
            RETURNING id
            """;

    private static final String UPDATE_SQL = """
            UPDATE adoption_requests
            SET animal_id = ?, adopter_id = ?,
                created_date = ?, status = ?
            WHERE id = ?
            """;

    private static final String FIND_BY_ID_SQL = """
            SELECT id, animal_id, adopter_id, created_date, status
            FROM adoption_requests
            WHERE id = ?
            """;

    private static final String FIND_ALL_SQL = """
            SELECT id, animal_id, adopter_id, created_date, status
            FROM adoption_requests
            ORDER BY id
            """;

    private static final String DELETE_SQL =
            "DELETE FROM adoption_requests WHERE id = ?";

    private final JdbcExecutor executor;

    public JdbcAdoptionRequestRepository(JdbcExecutor executor) {
        this.executor = executor;
    }

    @Override
    public AdoptionRequest save(AdoptionRequest request) {
        return request.getId() == null
                ? insert(request)
                : update(request);
    }

    private AdoptionRequest insert(AdoptionRequest request) {
        return executor.execute(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(INSERT_SQL)) {

                setParameters(statement, request);

                try (ResultSet rs = statement.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalStateException(
                                "Не получен ID заявки"
                        );
                    }

                    request.setId(rs.getLong("id"));
                    return request;
                }
            }
        });
    }

    private AdoptionRequest update(AdoptionRequest request) {
        return executor.execute(connection -> {
            try (PreparedStatement statement =
                         connection.prepareStatement(UPDATE_SQL)) {

                setParameters(statement, request);
                statement.setLong(5, request.getId());

                if (statement.executeUpdate() == 0) {
                    throw new IllegalArgumentException(
                            "Заявка не найдена"
                    );
                }

                return request;
            }
        });
    }

    private void setParameters(
            PreparedStatement statement,
            AdoptionRequest request
    ) throws SQLException {
        statement.setLong(1, request.getAnimalId());
        statement.setLong(2, request.getAdopterId());
        statement.setObject(3, request.getCreatData());
        statement.setString(4, request.getStatus().name());
    }

    @Override
    public Optional<AdoptionRequest> findById(Long id) {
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
    public List<AdoptionRequest> findAll() {
        return executor.execute(connection -> {
            List<AdoptionRequest> requests = new ArrayList<>();

            try (PreparedStatement statement =
                         connection.prepareStatement(FIND_ALL_SQL);
                 ResultSet rs = statement.executeQuery()) {

                while (rs.next()) {
                    requests.add(mapRow(rs));
                }
            }

            return requests;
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

    private AdoptionRequest mapRow(ResultSet rs)
            throws SQLException {

        AdoptionRequest request = new AdoptionRequest();

        request.setId(rs.getLong("id"));
        request.setAnimalId(rs.getLong("animal_id"));
        request.setAdopterId(rs.getLong("adopter_id"));
        request.setCreatData(
                rs.getObject("created_date", LocalDate.class)
        );
        request.setStatus(
                RequestStatus.valueOf(rs.getString("status"))
        );

        return request;
    }
}