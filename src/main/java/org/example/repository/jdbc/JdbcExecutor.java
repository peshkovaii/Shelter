package org.example.repository.jdbc;

import org.example.transaction.JdbcTransactionManager;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public class JdbcExecutor {

    private final DataSource dataSource;
    private final JdbcTransactionManager transactionManager;

    public JdbcExecutor(
            DataSource dataSource,
            JdbcTransactionManager transactionManager
    ) {
        this.dataSource = dataSource;
        this.transactionManager = transactionManager;
    }

    public <T> T execute(SqlOperation<T> operation) {
        Connection currentConnection =
                transactionManager.getCurrentConnection();

        try {
            if (currentConnection != null) {
                return operation.execute(currentConnection);
            }

            try (Connection connection = dataSource.getConnection()) {
                return operation.execute(connection);
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Ошибка выполнения SQL-запроса", e
            );
        }
    }

    @FunctionalInterface
    public interface SqlOperation<T> {
        T execute(Connection connection) throws SQLException;
    }
}