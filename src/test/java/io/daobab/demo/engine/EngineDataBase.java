package io.daobab.demo.engine;

import io.daobab.demo.dao.RentalGenerator;
import io.daobab.demo.dao.SakilaTables;
import io.daobab.demo.dao.table.Rental;
import io.daobab.model.Entity;
import io.daobab.target.database.DataBaseIdGeneratorSupplier;
import io.daobab.target.database.DataBaseTarget;
import io.daobab.target.database.connection.SqlProducer;

import javax.sql.DataSource;
import java.util.List;

/**
 * The Sakila tables on any database: the entities of {@link io.daobab.demo.dao.SakilaDataBase}, with the connection
 * given from outside. Daobab reads the engine from the connection and writes its SQL for it.
 */
class EngineDataBase extends DataBaseTarget implements SakilaTables, SqlProducer {

    private final DataSource dataSource;
    private final RentalGenerator rentalGenerator = new RentalGenerator();

    EngineDataBase(DataSource dataSource) {
        this.dataSource = dataSource;
        setShowSql(true);
    }

    @Override
    protected DataSource initDataSource() {
        return dataSource;
    }

    @Override
    public List<Entity> initTables() {
        return List.of(
                tabActor,
                tabCategory,
                tabCustomer,
                tabFilm,
                tabFilmActor,
                tabFilmCategory,
                tabLanguage,
                tabRental
        );
    }

    @Override
    public <E extends Entity> DataBaseIdGeneratorSupplier<?> getPrimaryKeyGenerator(E entity) {
        return entity instanceof Rental ? rentalGenerator : null;
    }
}
