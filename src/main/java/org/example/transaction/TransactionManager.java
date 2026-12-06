package org.example.transaction;

public interface TransactionManager {

    void execute(Runnable action);
}