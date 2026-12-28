package io.daobab.demo.engine;

import io.daobab.dict.DictDatabaseType;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The examples on H2, the database of the examples application, here in memory: the reference the other engines are
 * compared with. It needs no Docker.
 */
class H2IT extends DatabaseEngineIT implements SequenceKeyContract {

    private static final JdbcConnection H2 = new JdbcConnection("jdbc:h2:mem:sakila-engine;DB_CLOSE_DELAY=-1", "sa", "");

    static {
        createTheTables();
    }

    @Override
    protected JdbcConnection connection() {
        return H2;
    }

    @Override
    protected String productName() {
        return DictDatabaseType.H2;
    }

    @Test
    void pagingIsALimitAndAnOffset() {
        var query = db.select(tabFilm.colTitle()).orderAscBy(tabFilm.colTitle()).limitBy(10, 5);

        assertTrue(oneLine(query.toSqlQuery()).endsWith("limit 5 offset 10"), query.toSqlQuery());
    }

    private static void createTheTables() {
        try (var connection = DriverManager.getConnection(H2.url(), H2.username(), H2.password());
             var script = new InputStreamReader(H2IT.class.getResourceAsStream("/engine/h2.sql"), StandardCharsets.UTF_8)) {
            RunScript.execute(connection, script);
        } catch (SQLException | IOException e) {
            throw new IllegalStateException("The H2 schema script failed", e);
        }
    }
}
