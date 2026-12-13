package io.daobab.demo.target;

import io.daobab.demo.dao.Lang;
import io.daobab.demo.dao.SakilaDataBase;
import io.daobab.demo.dao.SakilaTables;
import io.daobab.demo.dao.table.Category;
import io.daobab.demo.dao.table.Film;
import io.daobab.statement.condition.Order;
import io.daobab.statement.function.FunctionWhispererBuffer;
import io.daobab.target.buffer.single.Entities;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ---------------------------------------------------------
 * The in-memory target (a buffer on the heap)
 * ---------------------------------------------------------
 * The result of a query - {@link Entities} - is not only a list: it is a target too. The same queries which go to
 * the database may be run against it, and they are answered in memory, without a single SQL statement.
 * <p>
 * Every test runs a query against the database and the same one against the buffer, and expects the same answer.
 * The insert, update and delete queries change the buffer only - never the database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InMemoryTargetTest implements SakilaTables, FunctionWhispererBuffer {

    @Autowired
    private SakilaDataBase db;

    @Test
    void aQueryResultIsATargetToo() {
        //one SQL: every film, in memory
        Entities<Film> films = db.findAll(tabFilm);

        //the same query, against the database and against the buffer
        var fromDb = db.select(tabFilm.colTitle())
                .whereGreater(tabFilm.colLength(), 150)
                .orderAscBy(tabFilm.colTitle())
                .findMany();
        var fromMemory = films.select(tabFilm.colTitle())
                .whereGreater(tabFilm.colLength(), 150)
                .orderAscBy(tabFilm.colTitle())
                .findMany();

        assertFalse(fromMemory.isEmpty());
        assertEquals(fromDb, fromMemory);
    }

    @Test
    void conditionsCombinedWithAndOr() {
        Entities<Film> films = db.findAll(tabFilm);

        //(length between 60 and 90 and rating 'PG') or (length over 180)
        var where = or(
                and().greaterOrEqual(tabFilm.colLength(), 60)
                        .lessOrEqual(tabFilm.colLength(), 90)
                        .equal(tabFilm.colRating(), "PG"),
                and().greater(tabFilm.colLength(), 180));

        var fromDb = db.select(tabFilm.colFilmId()).where(where).orderAscBy(tabFilm.colFilmId()).findMany();
        var fromMemory = films.select(tabFilm.colFilmId()).where(where).orderAscBy(tabFilm.colFilmId()).findMany();

        assertFalse(fromMemory.isEmpty());
        assertEquals(fromDb, fromMemory);
    }

    @Test
    void orderedAndPaged() {
        Entities<Film> films = db.findAll(tabFilm);

        //the third page of five: the longest films, the same length ordered by the title
        var fromDb = db.select(tabFilm)
                .orderDescBy(tabFilm.colLength())
                .orderAscBy(tabFilm.colTitle())
                .limitBy(10, 5)
                .findMany();
        var fromMemory = films.select(tabFilm)
                .orderDescBy(tabFilm.colLength())
                .orderAscBy(tabFilm.colTitle())
                .limitBy(10, 5)
                .findMany();
        //the same order as one Order, which may serve several queries
        var order = new Order().desc(tabFilm.colLength()).asc(tabFilm.colTitle());
        var withAnOrder = films.select(tabFilm.colFilmId()).orderBy(order).limitBy(10, 5).findMany();

        assertEquals(5, fromMemory.size());
        assertEquals(fromDb.stream().map(Film::getFilmId).toList(), fromMemory.stream().map(Film::getFilmId).toList());
        assertEquals(withAnOrder, fromMemory.stream().map(Film::getFilmId).toList());
    }

    @Test
    void countedInMemory() {
        Entities<Film> films = db.findAll(tabFilm);

        //count() of FunctionWhispererBuffer: the function a buffer understands
        Long longFilms = films.select(count(tabFilm)).whereGreater(tabFilm.colLength(), 150).findOne();

        assertEquals(db.select(tabFilm.colFilmId()).whereGreater(tabFilm.colLength(), 150).findMany().size(), longFilms);
    }

    @Test
    void findByThePrimaryKey() {
        Entities<Film> films = db.findAll(tabFilm);

        Film fromMemory = films.findOneByPk(tabFilm, 10);

        assertEquals(db.findOneByPk(tabFilm, 10).getTitle(), fromMemory.getTitle());
        assertNull(films.findOneByPk(tabFilm, 100_000));
    }

    @Test
    void someColumnsAsPlates() {
        Entities<Film> films = db.findAll(tabFilm);

        //a plate holds just the chosen columns
        var plates = films.select(tabFilm.colTitle(), tabFilm.colLength())
                .whereEqual(tabFilm.colFilmId(), 1)
                .findMany();

        assertEquals(1, plates.size());
        Film film = db.findOneByPk(tabFilm, 1);
        assertEquals(film.getTitle(), plates.getFirst().getValue(tabFilm.colTitle()));
        assertEquals(film.getLength(), plates.getFirst().getValue(tabFilm.colLength()));
    }

    @Test
    void aBufferInsideADatabaseQuery() {
        //a small dictionary kept in memory...
        var languages = db.findAll(tabLanguage);

        //...answers the inner select of a query which goes to the database
        var englishFilms = db.select(tabFilm.colFilmId())
                .whereIn(tabFilm.colLanguageId(), languages.select(tabLanguage.colID()).whereEqual(tabLanguage.colName(), Lang.English))
                .findMany();

        var english = db.select(tabLanguage).whereEqual(tabLanguage.colName(), Lang.English).findOne();
        assertEquals(db.select(tabFilm.colFilmId()).whereEqual(tabFilm.colLanguageId(), english.getLanguageId()).findMany(), englishFilms);
    }

    @Test
    void aBufferOfABuffer() {
        Entities<Film> films = db.findAll(tabFilm);

        //every result is a target again: narrow it step by step, the database is asked once
        Entities<Film> rated = films.select(tabFilm).whereEqual(tabFilm.colRating(), "R").findMany();
        Entities<Film> ratedAndLong = rated.select(tabFilm).whereGreater(tabFilm.colLength(), 150).findMany();

        assertTrue(ratedAndLong.size() < rated.size());
        assertTrue(ratedAndLong.stream().allMatch(f -> "R".equals(f.getRating()) && f.getLength() > 150));
        assertEquals(db.select(tabFilm.colFilmId())
                        .where(and().equal(tabFilm.colRating(), "R").greater(tabFilm.colLength(), 150)).findMany().size(),
                ratedAndLong.size());
    }

    @Test
    void indexesSpeedUpTheSameQueries() {
        Entities<Film> films = db.findAll(tabFilm);
        var before = films.select(tabFilm.colFilmId()).whereEqual(tabFilm.colRating(), "G").findMany();

        //indexes of the columns are built once and used by every next query
        films.calculateIndexes();

        assertEquals(before, films.select(tabFilm.colFilmId()).whereEqual(tabFilm.colRating(), "G").findMany());
    }

    @Test
    void aDeleteChangesTheBufferOnly() {
        //a copy: the buffer the query gave stays as it was
        Entities<Film> films = db.findAll(tabFilm).copy();
        int all = films.size();

        int deleted = films.delete(tabFilm).whereLess(tabFilm.colFilmId(), 11).execute();

        assertEquals(10, deleted);
        assertEquals(all - 10, films.size());
        assertNull(films.findOneByPk(tabFilm, 1));
        //the database still has the films
        assertEquals(all, db.findAll(tabFilm).size());
    }

    @Test
    void aBufferIsAList() {
        Entities<Film> films = db.select(tabFilm).whereLess(tabFilm.colFilmId(), 6).findMany().copy();

        //an entity added as to any list is found by the next query
        films.add(new Film().setFilmId(100_001).setTitle("NOT IN THE DATABASE").setLength(999));

        assertEquals("NOT IN THE DATABASE", films.select(tabFilm.colTitle()).whereGreater(tabFilm.colLength(), 900).findOne());
        //and the list works with the streams as well
        List<String> titles = films.stream().map(Film::getTitle).toList();
        assertEquals(6, titles.size());
    }

    @Test
    void anInsertQuery() {
        Entities<Category> categories = db.findAll(tabCategory).copy();
        Integer greatest = db.select(tabCategory.colCategoryId()).orderDescBy(tabCategory.colCategoryId()).findFirst().orElseThrow();

        //CATEGORY_ID comes of the sequence CATEGORY_SEQ: in the buffer it is the greatest key plus one
        Category inserted = categories.insert(new Category().setName("Western")).execute();
        categories.insertAll(List.of(new Category().setName("Musical"), new Category().setName("Noir")));

        assertEquals(greatest + 1, inserted.getCategoryId());
        assertEquals(List.of("Western", "Musical", "Noir"), categories.select(tabCategory.colName())
                .whereGreater(tabCategory.colCategoryId(), greatest)
                .findMany());
        assertTrue(db.select(tabCategory).whereEqual(tabCategory.colName(), "Western").findMany().isEmpty());
    }

    @Test
    void anUpdateQuery() {
        Entities<Film> films = db.findAll(tabFilm).copy();

        //one column of the entities of the WHERE...
        int updated = films.update(tabFilm.colRentalRate(), new BigDecimal("0.50"))
                .whereLess(tabFilm.colFilmId(), 11)
                .execute();
        //...or a whole entity, found by its primary key
        Film film = films.findOneByPk(tabFilm, 20);
        films.update(film.setTitle("RENAMED IN MEMORY")).execute();

        assertEquals(10, updated);
        assertEquals(10, films.select(tabFilm.colFilmId()).whereEqual(tabFilm.colRentalRate(), new BigDecimal("0.50")).findMany().size());
        assertEquals("RENAMED IN MEMORY", films.findOneByPk(tabFilm, 20).getTitle());
        //an entity is immutable: the one read before the update, and the database, are as they were
        assertEquals(db.findOneByPk(tabFilm, 20).getTitle(), film.getTitle());
    }
}
