package io.daobab.demo.engine;

import io.daobab.dict.DictDatabaseType;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mssqlserver.MSSQLServerContainer;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The examples on Microsoft SQL Server. The first page is a {@code top(n)}, the next ones an
 * {@code offset ... rows fetch next ... rows only}.
 */
@Testcontainers(disabledWithoutDocker = true)
class SqlServerIT extends DatabaseEngineIT implements SequenceKeyContract {

    @Container
    static final MSSQLServerContainer SQL_SERVER = new MSSQLServerContainer("mcr.microsoft.com/mssql/server:2022-latest")
            .acceptLicense()
            .withInitScript("engine/sqlserver.sql");

    @Override
    protected JdbcConnection connection() {
        return JdbcConnection.of(SQL_SERVER);
    }

    @Override
    protected String productName() {
        return DictDatabaseType.MicrosoftSQL;
    }

    @Test
    void theFirstPageIsATop() {
        var query = db.select(tabFilm.colTitle()).orderAscBy(tabFilm.colTitle()).limitBy(5);

        assertTrue(oneLine(query.toSqlQuery()).startsWith("select top(5) "), query.toSqlQuery());
    }

    @Test
    void theNextPagesAreAnOffsetAndAFetch() {
        var query = db.select(tabFilm.colTitle()).orderAscBy(tabFilm.colTitle()).limitBy(10, 5);

        assertTrue(oneLine(query.toSqlQuery()).endsWith("offset 10 rows fetch next 5 rows only"), query.toSqlQuery());
    }
}
