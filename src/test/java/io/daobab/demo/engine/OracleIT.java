package io.daobab.demo.engine;

import io.daobab.dict.DictDatabaseType;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.oracle.OracleContainer;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The examples on Oracle. The first page is a {@code fetch first n rows only}, the next ones an
 * {@code offset ... rows fetch next ... rows only}, and the next value of a sequence is read {@code from dual}.
 */
@Testcontainers(disabledWithoutDocker = true)
class OracleIT extends DatabaseEngineIT implements SequenceKeyContract {

    @Container
    static final OracleContainer ORACLE = new OracleContainer("gvenzl/oracle-free:23-slim-faststart")
            .withInitScript("engine/oracle.sql");

    @Override
    protected JdbcConnection connection() {
        return JdbcConnection.of(ORACLE);
    }

    @Override
    protected String productName() {
        return DictDatabaseType.ORACLE;
    }

    @Test
    void theFirstPageIsAFetchFirst() {
        var query = db.select(tabFilm.colTitle()).orderAscBy(tabFilm.colTitle()).limitBy(5);

        assertTrue(oneLine(query.toSqlQuery()).endsWith("fetch first 5 rows only"), query.toSqlQuery());
    }

    @Test
    void theNextPagesAreAnOffsetAndAFetch() {
        var query = db.select(tabFilm.colTitle()).orderAscBy(tabFilm.colTitle()).limitBy(10, 5);

        assertTrue(oneLine(query.toSqlQuery()).endsWith("offset 10 rows fetch next 5 rows only"), query.toSqlQuery());
    }
}
