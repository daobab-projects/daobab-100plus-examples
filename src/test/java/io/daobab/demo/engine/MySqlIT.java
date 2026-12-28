package io.daobab.demo.engine;

import io.daobab.dict.DictDatabaseType;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The examples on MySQL. Paging is written as {@code limit offset,limit}, a delete of one table names no alias,
 * and a backslash in a text literal is doubled.
 */
@Testcontainers(disabledWithoutDocker = true)
class MySqlIT extends DatabaseEngineIT {

    @Container
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4")
            .withInitScript("engine/mysql.sql");

    @Override
    protected JdbcConnection connection() {
        return JdbcConnection.of(MYSQL);
    }

    @Override
    protected String productName() {
        return DictDatabaseType.MYSQL;
    }

    @Test
    void pagingIsAnOffsetAndALimit() {
        var query = db.select(tabFilm.colTitle()).orderAscBy(tabFilm.colTitle()).limitBy(10, 5);

        assertTrue(oneLine(query.toSqlQuery()).endsWith("limit 10,5"), query.toSqlQuery());
    }

    @Test
    void aDeleteOfOneTableNamesNoAlias() {
        var delete = db.delete(tabActor).whereEqual(tabActor.colID(), 1);

        assertEquals("delete from ACTOR where ACTOR_ID = ?", oneLine(db.toDeleteSqlQuery(delete)));
    }

    @Test
    void aBackslashOfATextLiteralIsDoubled() {
        assertEquals("'C:\\\\temp\\\\O''Neil'", db.toSqlStringLiteral("C:\\temp\\O'Neil"));
    }
}
