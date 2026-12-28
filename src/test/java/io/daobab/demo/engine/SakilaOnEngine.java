package io.daobab.demo.engine;

import io.daobab.demo.dao.SakilaTables;

/**
 * A test of the Sakila tables on one database engine.
 */
interface SakilaOnEngine extends SakilaTables {

    EngineDataBase db();

    /** The SQL Daobab writes for a query, on one line. */
    default String oneLine(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }
}
