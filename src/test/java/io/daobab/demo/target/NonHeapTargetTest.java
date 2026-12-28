package io.daobab.demo.target;

import io.daobab.demo.dao.Lang;
import io.daobab.demo.dao.SakilaDataBase;
import io.daobab.demo.dao.SakilaTables;
import io.daobab.demo.dao.table.Category;
import io.daobab.demo.dao.table.Film;
import io.daobab.demo.dao.table.Rental;
import io.daobab.target.buffer.nonheap.NonHeapEntities;
import io.daobab.target.buffer.nonheap.NonHeapPlates;
import io.daobab.target.buffer.single.Entities;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ---------------------------------------------------------
 * The no-heap target (a buffer off the Java heap)
 * ---------------------------------------------------------
 * {@link NonHeapEntities} keeps the rows in memory outside the heap: they are written as bytes, column by column, and
 * become entities again only when a query returns them. A large buffer costs the garbage collector nothing.
 * <p>
 * It answers the same queries as the database and as a buffer on the heap - the tests compare the answers.
 * Its rows are changed by the insert, delete and update queries, as well as by its list-like methods.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class NonHeapTargetTest implements SakilaTables {

    @Autowired
    private SakilaDataBase db;

    @Test
    void aQueryResultMovedOffTheHeap() {
        //straight from a query...
        NonHeapEntities<Rental> rentals = db.select(tabRental).toNonHeap();
        //...or from entities already read
        NonHeapEntities<Film> films = db.findAll(tabFilm).toNonHeap();

        assertEquals(db.findAll(tabRental).size(), rentals.size());
        assertEquals(1000, films.size());
        //the memory taken outside the heap
        assertTrue(rentals.getBufferMemoryUsage() > 0);
    }

    @Test
    void theSameAnswerAsTheHeapAndTheDatabase() {
        Entities<Rental> onHeap = db.findAll(tabRental);
        NonHeapEntities<Rental> offHeap = onHeap.toNonHeap();

        //(5 < id < 15 and id != 9) or (25 < id < 35 and id != 29)
        var where = or(
                and().greater(tabRental.colID(), new BigDecimal(5))
                        .less(tabRental.colID(), new BigDecimal(15))
                        .notEqual(tabRental.colID(), new BigDecimal(9)),
                and().greater(tabRental.colID(), new BigDecimal(25))
                        .less(tabRental.colID(), new BigDecimal(35))
                        .notEqual(tabRental.colID(), new BigDecimal(29)));

        var fromDb = db.select(tabRental.colID()).where(where).orderAscBy(tabRental.colID()).findMany();
        var fromHeap = onHeap.select(tabRental.colID()).where(where).orderAscBy(tabRental.colID()).findMany();
        var fromOffHeap = offHeap.select(tabRental.colID()).where(where).orderAscBy(tabRental.colID()).findMany();

        assertEquals(16, fromOffHeap.size());
        assertEquals(fromDb, fromOffHeap);
        assertEquals(fromHeap, fromOffHeap);
    }

    @Test
    void wholeEntitiesComeBack() {
        NonHeapEntities<Film> films = db.findAll(tabFilm).toNonHeap();

        Film fromOffHeap = films.select(tabFilm).whereEqual(tabFilm.colFilmId(), 7).findOne();
        Film fromDb = db.findOneByPk(tabFilm, 7);

        //every column is read back: texts, numbers, dates
        assertEquals(fromDb.getTitle(), fromOffHeap.getTitle());
        assertEquals(fromDb.getDescription(), fromOffHeap.getDescription());
        assertEquals(0, fromDb.getRentalRate().compareTo(fromOffHeap.getRentalRate()));
        assertEquals(fromDb.getLength(), fromOffHeap.getLength());
        assertEquals(fromDb.getLastUpdate(), fromOffHeap.getLastUpdate());
    }

    @Test
    void orderedAndPaged() {
        NonHeapEntities<Film> films = db.findAll(tabFilm).toNonHeap();

        var fromDb = db.select(tabFilm.colTitle())
                .whereLike(tabFilm.colTitle(), "A%")
                .orderDescBy(tabFilm.colTitle())
                .limitBy(5)
                .findMany();
        var fromOffHeap = films.select(tabFilm.colTitle())
                .whereLike(tabFilm.colTitle(), "A%")
                .orderDescBy(tabFilm.colTitle())
                .limitBy(5)
                .findMany();

        assertEquals(5, fromOffHeap.size());
        assertEquals(fromDb, fromOffHeap);
    }

    @Test
    void someColumnsAsPlates() {
        NonHeapEntities<Film> films = db.findAll(tabFilm).toNonHeap();

        var plates = films.select(tabFilm.colTitle(), tabFilm.colRating())
                .whereEqual(tabFilm.colRating(), "NC-17")
                .orderAscBy(tabFilm.colTitle())
                .findMany();

        assertFalse(plates.isEmpty());
        assertTrue(plates.stream().allMatch(p -> "NC-17".equals(p.getValue(tabFilm.colRating()))));
        assertEquals(db.select(tabFilm.colTitle()).whereEqual(tabFilm.colRating(), "NC-17").orderAscBy(tabFilm.colTitle()).findMany(),
                plates.stream().map(p -> p.getValue(tabFilm.colTitle())).toList());
    }

    @Test
    void platesOfAJoinOffTheHeap() {
        //a result of a join (columns of two tables) is kept off the heap as plates
        var plates = db.select(tabFilm.colTitle(), tabLanguage.colName())
                .join(tabLanguage, tabFilm.colLanguageId())
                .findMany();
        NonHeapPlates offHeap = new NonHeapPlates(plates);

        var english = offHeap.select(tabFilm.colTitle())
                .whereEqual(tabLanguage.colName(), Lang.English)
                .orderAscBy(tabFilm.colTitle())
                .findMany();

        assertEquals(plates.size(), offHeap.size());
        assertEquals(db.select(tabFilm.colTitle())
                        .join(tabLanguage, tabFilm.colLanguageId())
                        .whereEqual(tabLanguage.colName(), Lang.English)
                        .orderAscBy(tabFilm.colTitle())
                        .findMany(),
                english);
    }

    @Test
    void anEnumColumn() {
        NonHeapEntities<?> languages = db.findAll(tabLanguage).toNonHeap();

        assertEquals(Lang.English, languages.select(tabLanguage.colName()).whereEqual(tabLanguage.colName(), Lang.English).findOne());
    }

    @Test
    void rowsAddedAndRemoved() {
        NonHeapEntities<Film> films = db.select(tabFilm).whereLess(tabFilm.colFilmId(), 4).toNonHeap();
        assertEquals(3, films.size());

        films.add(new Film().setFilmId(100_001).setTitle("OFF THE HEAP").setLength(999));
        assertEquals("OFF THE HEAP", films.select(tabFilm.colTitle()).whereGreater(tabFilm.colLength(), 900).findOne());

        //a row is removed by its position
        films.remove(0);
        List<Integer> ids = films.select(tabFilm.colFilmId()).orderAscBy(tabFilm.colFilmId()).findMany();
        assertEquals(List.of(2, 3, 100_001), ids);
    }

    @Test
    void aDeleteQuery() {
        NonHeapEntities<Film> films = db.findAll(tabFilm).toNonHeap();
        int rated = db.select(tabFilm.colFilmId()).whereEqual(tabFilm.colRating(), "NC-17").findMany().size();

        //the rows of the WHERE are removed from the buffer - the database keeps them
        int deleted = films.delete(tabFilm).whereEqual(tabFilm.colRating(), "NC-17").execute();

        assertEquals(rated, deleted);
        assertEquals(1000 - rated, films.size());
        assertTrue(films.select(tabFilm.colFilmId()).whereEqual(tabFilm.colRating(), "NC-17").findMany().isEmpty());
        assertEquals(rated, db.select(tabFilm.colFilmId()).whereEqual(tabFilm.colRating(), "NC-17").findMany().size());
    }

    @Test
    void anUpdateQuery() {
        NonHeapEntities<Film> films = db.findAll(tabFilm).toNonHeap();

        //one column of the rows of the WHERE...
        int updated = films.update(tabFilm.colRentalRate(), new BigDecimal("0.50"))
                .whereLess(tabFilm.colFilmId(), 11)
                .execute();
        //...or a whole entity, found by its primary key
        Film film = films.select(tabFilm).whereEqual(tabFilm.colFilmId(), 20).findOne();
        films.update(film.setTitle("RENAMED OFF THE HEAP")).execute();

        assertEquals(10, updated);
        assertEquals(10, films.select(tabFilm.colFilmId()).whereEqual(tabFilm.colRentalRate(), new BigDecimal("0.50")).findMany().size());
        assertEquals("RENAMED OFF THE HEAP", films.select(tabFilm.colTitle()).whereEqual(tabFilm.colFilmId(), 20).findOne());
        //the database is not changed
        assertEquals(db.findOneByPk(tabFilm, 20).getTitle(), db.findAll(tabFilm).toNonHeap().select(tabFilm.colTitle()).whereEqual(tabFilm.colFilmId(), 20).findOne());
    }

    @Test
    void anInsertQuery() {
        NonHeapEntities<Category> categories = db.findAll(tabCategory).toNonHeap();
        Integer greatest = db.select(tabCategory.colCategoryId()).orderDescBy(tabCategory.colCategoryId()).findFirst().orElseThrow();

        //CATEGORY_ID comes of the sequence CATEGORY_SEQ: in the buffer it is the greatest key plus one
        Category inserted = categories.insert(new Category().setName("Western")).execute();
        //several at once
        categories.insertAll(List.of(new Category().setName("Musical"), new Category().setName("Noir")));

        assertEquals(greatest + 1, inserted.getCategoryId());
        assertEquals(List.of("Western", "Musical", "Noir"), categories.select(tabCategory.colName())
                .whereGreater(tabCategory.colCategoryId(), greatest)
                .orderAscBy(tabCategory.colCategoryId())
                .findMany());
        //the database is not changed
        assertTrue(db.select(tabCategory).whereEqual(tabCategory.colName(), "Western").findMany().isEmpty());
    }

    @Test
    void anInsertOfAnEntityWithItsKey() {
        NonHeapEntities<Rental> rentals = db.select(tabRental).whereLess(tabRental.colID(), new BigDecimal(100)).toNonHeap();

        //RENTAL_ID comes of a generator of the database: an entity with its key is inserted as it is
        rentals.insert(new Rental().setRentalId(new BigDecimal(1_000_000)).setCustomerId(1)).execute();

        assertEquals(1, rentals.select(tabRental.colCustomerId()).whereEqual(tabRental.colID(), new BigDecimal(1_000_000)).findOne());
    }
}
