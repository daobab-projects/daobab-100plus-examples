package io.daobab.demo.engine;

import io.daobab.dict.DictDatabaseType;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.oracle.OracleContainer;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The examples on Oracle. Paging is written with {@code ROWNUM}, and the next value of a sequence is read
 * {@code from dual}.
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
    void pagingIsARowNumber() {
        var query = db.select(tabFilm.colTitle()).orderAscBy(tabFilm.colTitle()).limitBy(5);

        assertTrue(oneLine(query.toSqlQuery()).contains("ROWNUM <= 5"), query.toSqlQuery());
    }
}
