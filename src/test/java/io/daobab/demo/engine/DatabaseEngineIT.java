package io.daobab.demo.engine;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.daobab.demo.dao.Lang;
import io.daobab.demo.dao.table.Actor;
import io.daobab.demo.dao.table.Customer;
import io.daobab.demo.dao.table.Film;
import io.daobab.demo.dao.table.FilmActor;
import io.daobab.demo.dao.table.Language;
import io.daobab.demo.dao.table.Rental;
import io.daobab.statement.function.FunctionWhispererH2;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ---------------------------------------------------------
 * The same entities and queries on a real database engine
 * ---------------------------------------------------------
 * Every engine (a subclass, with a database of its own: in Docker, or H2 in memory) has to give the same answers: Daobab writes
 * the SQL for the engine it is connected to - its paging, its delete, its literals - while the query in Java stays
 * the same.
 * <p>
 * The rows come of {@link SakilaFixture}, inserted once per engine with plain JDBC: a query is not tested on rows
 * Daobab wrote itself. A test that changes rows works on rows of its own or inside a transaction it rolls back, so
 * the tests do not depend on their order.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class DatabaseEngineIT implements SakilaOnEngine, FunctionWhispererH2 {

    protected EngineDataBase db;
    private HikariDataSource dataSource;
    private PlainJdbcInsert jdbc;

    /** Where the database of the engine is: a started container, or H2 in memory. */
    protected abstract JdbcConnection connection();

    /** The product name the JDBC driver of the engine reports. Daobab picks its SQL dialect by it. */
    protected abstract String productName();

    @BeforeAll
    void connectAndInsertTheRows() {
        var connection = connection();
        var config = new HikariConfig();
        config.setJdbcUrl(connection.url());
        config.setUsername(connection.username());
        config.setPassword(connection.password());
        dataSource = new HikariDataSource(config);

        db = new EngineDataBase(dataSource);
        jdbc = new PlainJdbcInsert(db, dataSource);
        SakilaFixture.insertInto(jdbc);
    }

    @AfterAll
    void disconnect() {
        dataSource.close();
    }

    @Override
    public EngineDataBase db() {
        return db;
    }

    @Test
    void theEngineIsRecognised() {
        assertEquals(productName(), db.getDataBaseProductName());
    }

    @Test
    void anEntityComesBackWithEveryColumn() {
        Film expected = SakilaFixture.film(2);

        Film film = db.findOneByPk(tabFilm, 2);

        assertEquals(expected.getTitle(), film.getTitle());
        assertEquals(expected.getDescription(), film.getDescription());
        assertEquals(expected.getReleaseYear(), film.getReleaseYear());
        assertEquals(expected.getLanguageId(), film.getLanguageId());
        assertEquals(expected.getOriginalLanguageId(), film.getOriginalLanguageId());
        assertEquals(expected.getRentalDuration(), film.getRentalDuration());
        assertEquals(0, expected.getRentalRate().compareTo(film.getRentalRate()));
        assertEquals(expected.getLength(), film.getLength());
        assertEquals(0, expected.getReplacementCost().compareTo(film.getReplacementCost()));
        assertEquals(expected.getRating(), film.getRating());
        assertEquals(expected.getSpecialFeatures(), film.getSpecialFeatures());
        assertEquals(expected.getLastUpdate(), film.getLastUpdate());
    }

    @Test
    void aNullColumnStaysNull() {
        assertNull(db.findOneByPk(tabFilm, 1).getOriginalLanguageId());
        assertNull(db.findOneByPk(tabRental, BigDecimal.valueOf(3)).getReturnDate());
    }

    @Test
    void booleansAndEnums() {
        List<Integer> active = db.select(tabCustomer.colID())
                .whereEqual(tabCustomer.colActive(), true)
                .orderAscBy(tabCustomer.colID())
                .findMany();
        Lang language = db.select(tabLanguage.colName()).whereEqual(tabLanguage.colID(), 3).findOne();

        assertEquals(List.of(1, 2), active);
        assertEquals(Lang.Japanese, language);
        assertEquals(List.of(Lang.English, Lang.Italian, Lang.Japanese),
                db.select(tabLanguage.colName()).orderAscBy(tabLanguage.colName()).findMany());
    }

    @Test
    void whereAndOrder() {
        var titles = db.select(tabFilm.colTitle())
                .where(and()
                        .greater(tabFilm.colRentalRate(), new BigDecimal("2.00"))
                        .less(tabFilm.colLength(), 120)
                        .like(tabFilm.colTitle(), "A%"))
                .orderDescBy(tabFilm.colTitle())
                .findMany();

        assertEquals(List.of("AIRPORT POLLOCK", "AIRPLANE SIERRA", "AFFAIR PREJUDICE", "ADAPTATION HOLES", "ACE GOLDFINGER"), titles);
    }

    @Test
    void inAndBetween() {
        var titles = db.select(tabFilm.colTitle())
                .whereIn(tabFilm.colRating(), "G", "PG")
                .orderAscBy(tabFilm.colFilmId())
                .findMany();
        var rented = db.select(tabRental.colID())
                .whereBetween(tabRental.colRentalDate(), LocalDateTime.of(2005, 5, 24, 22, 54), LocalDateTime.of(2005, 5, 25, 0, 0))
                .orderAscBy(tabRental.colID())
                .findMany();

        assertEquals(List.of("ACADEMY DINOSAUR", "ACE GOLDFINGER", "AFFAIR PREJUDICE", "AFRICAN EGG", "AGENT TRUMAN"), titles);
        assertEquals(List.of(BigDecimal.valueOf(2), BigDecimal.valueOf(3)), rented.stream().map(BigDecimal::stripTrailingZeros).toList());
    }

    @Test
    void theFirstPage() {
        var page = db.select(tabFilm.colTitle())
                .orderAscBy(tabFilm.colTitle())
                .limitBy(3)
                .findMany();

        assertEquals(List.of("ACADEMY DINOSAUR", "ACE GOLDFINGER", "ADAPTATION HOLES"), page);
    }

    @Test
    void theNextPage() {
        //the rows 4-6: an offset of 3 and a limit of 3
        var page = db.select(tabFilm.colTitle())
                .orderAscBy(tabFilm.colTitle())
                .limitBy(3, 3)
                .findMany();

        assertEquals(List.of("AFFAIR PREJUDICE", "AFRICAN EGG", "AGENT TRUMAN"), page);
    }

    @Test
    void aJoin() {
        var englishTitles = db.select(tabFilm.colTitle())
                .join(tabLanguage, tabFilm.colLanguageId())
                .whereEqual(tabLanguage.colName(), Lang.English)
                .orderAscBy(tabFilm.colTitle())
                .findMany();
        var plates = db.select(tabFilm.colTitle(), tabLanguage.colName())
                .join(tabLanguage, tabFilm.colLanguageId())
                .whereNotEqual(tabLanguage.colName(), Lang.English)
                .orderAscBy(tabFilm.colTitle())
                .findMany();

        assertEquals(6, englishTitles.size());
        assertEquals(List.of("AFRICAN EGG", "AGENT TRUMAN"), plates.stream().map(p -> p.getValue(tabFilm.colTitle())).toList());
        assertEquals(List.of(Lang.Italian, Lang.Japanese), plates.stream().map(p -> p.getValue(tabLanguage.colName())).toList());
    }

    @Test
    void aJoinOverACompositeKeyTable() {
        var titlesOfDavis = db.select(tabFilm.colTitle())
                .join(tabFilmActor, tabFilm.colFilmId())
                .join(tabActor, tabFilmActor.colActorId())
                .whereEqual(tabActor.colLastName(), "DAVIS")
                .orderAscBy(tabFilm.colTitle())
                .findMany();

        assertEquals(List.of("AGENT TRUMAN", "AIRPLANE SIERRA", "AIRPORT POLLOCK"), titlesOfDavis);
    }

    @Test
    void aCompositeKey() {
        FilmActor key = new FilmActor().setActorId(4).setFilmId(7);

        FilmActor filmActor = db.select(tabFilmActor)
                .whereEqual(tabFilmActor.colCompositeId(), key)
                .findOne();

        assertEquals(SakilaFixture.LAST_UPDATE, filmActor.getLastUpdate());
    }

    @Test
    void aggregates() {
        Long films = db.select(count(tabFilm)).findOne();
        Long englishFilms = db.select(count(tabFilm)).whereEqual(tabFilm.colLanguageId(), 1).findOne();
        Integer longest = db.select(max(tabFilm.colLength())).findOne();

        assertEquals(8, films);
        assertEquals(6, englishFilms);
        assertEquals(169, longest);
    }

    @Test
    void entitiesInsertedByDaobab() {
        // given
        Film film = SakilaFixture.film(2).setFilmId(801).setTitle("INSERTED BY DAOBAB");
        Film other = SakilaFixture.film(3).setFilmId(802).setTitle("ALSO INSERTED");
        var transaction = db.beginTransaction();
        Film found;
        List<String> titles;
        try {
            // when
            film.insert(transaction);
            transaction.insertAll(List.of(other));
            found = transaction.findOneByPk(tabFilm, 801);
            titles = transaction.select(tabFilm.colTitle()).whereGreater(tabFilm.colFilmId(), 800).orderAscBy(tabFilm.colFilmId()).findMany();
        } finally {
            transaction.rollback();
        }

        // then
        assertEquals("INSERTED BY DAOBAB", found.getTitle());
        assertEquals(film.getReleaseYear(), found.getReleaseYear());
        assertEquals(0, film.getRentalRate().compareTo(found.getRentalRate()));
        assertEquals(film.getOriginalLanguageId(), found.getOriginalLanguageId());
        assertEquals(film.getLastUpdate(), found.getLastUpdate());
        assertEquals(List.of("INSERTED BY DAOBAB", "ALSO INSERTED"), titles);
    }

    @Test
    void anEntityInsertedUpdatedAndDeleted() {
        // given
        var inserted = new Actor().setActorId(901).setFirstName("GRACE").setLastName("MOSTEL").setLastUpdate(LocalDateTime.of(2020, 1, 1, 12, 0));

        // when
        inserted.insert(db);
        Actor afterInsert = db.findOneByPk(tabActor, 901);
        afterInsert.setFirstName("MATTHEW").setLastUpdate(LocalDateTime.of(2021, 6, 30, 8, 15, 1)).update(db);
        Actor afterUpdate = db.findOneByPk(tabActor, 901);
        afterUpdate.delete(db);

        // then
        assertEquals("GRACE", afterInsert.getFirstName());
        assertEquals("MATTHEW", afterUpdate.getFirstName());
        assertEquals(LocalDateTime.of(2021, 6, 30, 8, 15, 1), afterUpdate.getLastUpdate());
        assertNull(db.findOneByPk(tabActor, 901));
    }

    @Test
    void anUpdateAndADeleteOfTheRowsOfAWhere() {
        // given
        jdbc.insert(List.of(
                new Actor().setActorId(911).setFirstName("UMA").setLastName("WOOD").setLastUpdate(SakilaFixture.LAST_UPDATE),
                new Actor().setActorId(912).setFirstName("UMA").setLastName("WOOD").setLastUpdate(SakilaFixture.LAST_UPDATE),
                new Actor().setActorId(913).setFirstName("ZERO").setLastName("CAGE").setLastUpdate(SakilaFixture.LAST_UPDATE)));

        // when
        int updated = db.update(tabActor.colFirstName(), "THORA")
                .where(and().greater(tabActor.colID(), 910).equal(tabActor.colLastName(), "WOOD"))
                .execute();
        var renamed = db.select(tabActor.colFirstName()).whereGreater(tabActor.colID(), 910).orderAscBy(tabActor.colID()).findMany();
        int deleted = db.delete(tabActor).whereGreater(tabActor.colID(), 910).execute();

        // then
        assertEquals(2, updated);
        assertEquals(List.of("THORA", "THORA", "ZERO"), renamed);
        assertEquals(3, deleted);
        assertTrue(db.select(tabActor).whereGreater(tabActor.colID(), 910).findMany().isEmpty());
    }

    @Test
    void aKeyGivenByAGenerator() {
        // given
        //the key of RENTAL comes of a generator (see RentalGenerator): the greatest key plus one
        var transaction = db.beginTransaction();

        Rental rental;
        LocalDateTime foundDate;
        try {
            // when
            rental = new Rental()
                    .setRentalDate(LocalDateTime.of(2026, 12, 13, 10, 0))
                    .setInventoryId(BigDecimal.valueOf(500))
                    .setCustomerId(2)
                    .setStaffId(1)
                    .setLastUpdate(LocalDateTime.of(2026, 12, 13, 10, 0))
                    .insert(transaction);
            foundDate = transaction.select(tabRental.colRentalDate()).whereEqual(tabRental.colID(), BigDecimal.valueOf(4)).findOne();
        } finally {
            transaction.rollback();
        }

        // then
        assertNotNull(rental.getRentalId(), "the inserted entity carries its generated key");
        assertEquals(0, BigDecimal.valueOf(4).compareTo(rental.getRentalId()));
        assertEquals(LocalDateTime.of(2026, 12, 13, 10, 0), foundDate);
        assertNull(db.findOneByPk(tabRental, BigDecimal.valueOf(4)));
    }

    @Test
    void aTransactionCommittedOrRolledBack() {
        // given
        var rolledBack = db.beginTransaction();
        boolean seenInItsTransaction;
        try {
            new Actor().setActorId(921).setFirstName("ROLLED").setLastName("BACK").setLastUpdate(SakilaFixture.LAST_UPDATE).insert(rolledBack);
            seenInItsTransaction = rolledBack.findOneByPk(tabActor, 921) != null;
        } finally {
            // when
            rolledBack.rollback();
        }
        var committed = db.beginTransaction();
        new Actor().setActorId(922).setFirstName("COMMITTED").setLastName("ONE").setLastUpdate(SakilaFixture.LAST_UPDATE).insert(committed);
        committed.commit();

        // then
        assertTrue(seenInItsTransaction);
        assertNull(db.findOneByPk(tabActor, 921));
        assertEquals("COMMITTED", db.findOneByPk(tabActor, 922).getFirstName());
        db.delete(tabActor).whereEqual(tabActor.colID(), 922).execute();
    }

    @Test
    void textsWithQuotesAndBackslashes() {
        // given
        String tricky = "O'Neil \\ \"the\" 100% _one_";
        String polish = "Łódź";
        var transaction = db.beginTransaction();

        Actor byText;
        try {
            // when
            new Actor().setActorId(931).setFirstName(tricky).setLastName(polish).setLastUpdate(SakilaFixture.LAST_UPDATE).insert(transaction);
            byText = transaction.select(tabActor).whereEqual(tabActor.colFirstName(), tricky).findOne();
        } finally {
            transaction.rollback();
        }

        // then
        assertNotNull(byText);
        assertEquals(tricky, byText.getFirstName());
        assertEquals(polish, byText.getLastName());
    }

    @Test
    void wholeEntitiesOfAQuery() {
        List<Customer> customers = db.select(tabCustomer).orderAscBy(tabCustomer.colID()).findMany();
        List<Language> languages = db.findAll(tabLanguage);

        assertEquals(SakilaFixture.customers().stream().map(Customer::getEmail).toList(), customers.stream().map(Customer::getEmail).toList());
        assertEquals(List.of(true, true, false), customers.stream().map(Customer::getActive).toList());
        assertEquals(3, languages.size());
    }

}
