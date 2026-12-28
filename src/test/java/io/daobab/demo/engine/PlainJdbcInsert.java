package io.daobab.demo.engine;

import io.daobab.model.Entity;
import io.daobab.model.RelatedTo;
import io.daobab.model.TableColumn;
import io.daobab.target.database.DataBaseTarget;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Inserts entities with plain JDBC, not with Daobab: the rows a test reads must not depend on the inserts it tests.
 */
final class PlainJdbcInsert {

    private final DataBaseTarget db;
    private final DataSource dataSource;

    PlainJdbcInsert(DataBaseTarget db, DataSource dataSource) {
        this.db = db;
        this.dataSource = dataSource;
    }

    void insert(Collection<? extends Entity> entities) {
        for (Entity entity : entities) {
            insert(entity);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void insert(Entity entity) {
        List<TableColumn> columns = db.getColumnsForTable(entity);
        String sql = "INSERT INTO " + db.getEntityName(entity.entityClass())
                + " (" + columns.stream().map(c -> c.getColumn().getColumnName()).collect(Collectors.joining(", ")) + ")"
                + " VALUES (" + columns.stream().map(c -> "?").collect(Collectors.joining(", ")) + ")";
        try (var connection = dataSource.getConnection(); var statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < columns.size(); i++) {
                Object value = columns.get(i).getColumn().getValueOf((RelatedTo) entity);
                statement.setObject(i + 1, value instanceof Enum<?> e ? e.name() : value);
            }
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("The row was not inserted: " + sql, e);
        }
    }
}
