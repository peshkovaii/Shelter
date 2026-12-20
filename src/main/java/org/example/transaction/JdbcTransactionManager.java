package org.example.transaction;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public class JdbcTransactionManager implements TransactionManager {

    private final DataSource dataSource;
    // Соединение активной транзакции принадлежит потоку HTTP-запроса.
    private final ThreadLocal<Connection> currentConnection =
            new ThreadLocal<>();

    public JdbcTransactionManager(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public Connection getCurrentConnection() {
        return currentConnection.get();
    }

    @Override
    public void execute(Runnable action) {
        if (currentConnection.get() != null) {
            action.run();
            return;
        }

        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            currentConnection.set(connection);

            try {
                action.run();
                connection.commit();
            } catch (RuntimeException | SQLException | Error e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }

                throw e;
            } finally {
                currentConnection.remove();
            }

        } catch (SQLException e) {
            throw new IllegalStateException(
                    "Ошибка выполнения транзакции", e
            );
        }
    }
}