package io.daobab.demo.engine;

import io.daobab.dict.DictDatabaseType;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The examples on PostgreSQL. Paging is written as {@code limit ... offset ...}.
 */
@Testcontainers(disabledWithoutDocker = true)
class PostgreSqlIT extends DatabaseEngineIT implements SequenceKeyContract {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine")
            .withInitScript("engine/postgresql.sql");

    @Override
    protected JdbcConnection connection() {
        return JdbcConnection.of(POSTGRES);
    }

    @Override
    protected String productName() {
        return DictDatabaseType.PostgreSQL;
    }

    @Test
    void pagingIsALimitAndAnOffset() {
        var query = db.select(tabFilm.colTitle()).orderAscBy(tabFilm.colTitle()).limitBy(10, 5);

        assertTrue(oneLine(query.toSqlQuery()).endsWith("limit 5 offset 10"), query.toSqlQuery());
    }
}
