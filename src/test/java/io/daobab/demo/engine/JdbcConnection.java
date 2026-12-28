package io.daobab.demo.engine;

import org.testcontainers.containers.JdbcDatabaseContainer;

/**
 * Where a database is and who logs into it.
 */
record JdbcConnection(String url, String username, String password) {

    static JdbcConnection of(JdbcDatabaseContainer<?> container) {
        return new JdbcConnection(container.getJdbcUrl(), container.getUsername(), container.getPassword());
    }
}
