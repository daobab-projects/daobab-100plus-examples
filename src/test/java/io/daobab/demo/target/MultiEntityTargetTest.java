package io.daobab.demo.target;

import io.daobab.demo.base.InMemoryFilm;
import io.daobab.demo.dao.SakilaDataBase;
import io.daobab.demo.dao.SakilaTables;
import io.daobab.demo.dao.table.Actor;
import io.daobab.demo.dao.table.FilmActor;
import io.daobab.statement.function.FunctionWhispererBuffer;
import io.daobab.target.buffer.multi.MultiEntityTarget;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ---------------------------------------------------------
 * The multi-entity target (several tables in memory)
 * ---------------------------------------------------------
 * A {@link MultiEntityTarget} holds the entities of several tables, so the queries against it may join them - as
 * the database would, but in memory.
 * <p>
 * {@link InMemoryFilm} (see io.daobab.demo.base) goes one step further: it reads the tables it registers from the
 * database itself, and answers from memory afterwards - a cache of the tables.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class MultiEntityTargetTest implements SakilaTables, FunctionWhispererBuffer {

    @Autowired
    private SakilaDataBase db;

    @Autowired
    private InMemoryFilm inMemoryFilm;

    @Test
    void severalTablesInOneTarget() {
        var memory = new MultiEntityTarget(
                db.findAll(tabFilm),
                db.findAll(tabActor),
                db.findAll(tabFilmActor));

        //each table is queried as in the database
        assertEquals(db.findAll(tabActor).size(), memory.select(count(tabActor)).findOne());
        assertEquals(db.findOneByPk(tabFilm, 5).getTitle(), memory.select(tabFilm.colTitle()).whereEqual(tabFilm.colFilmId(), 5).findOne());
    }

    @Test
    void aJoinInMemory() {
        var memory = new MultiEntityTarget(
                db.findAll(tabActor),
                db.findAll(tabFilmActor));

        //the actors of the film 1: FILM_ACTOR joined with ACTOR by ACTOR_ID
        var fromDb = db.select(tabActor.colLastName())
                .join(tabFilmActor, tabActor.colActorId())
                .whereEqual(tabFilmActor.colFilmId(), 1)
                .orderAscBy(tabActor.colLastName())
                .findMany();
        var fromMemory = memory.select(tabActor.colLastName())
                .join(tabFilmActor, tabActor.colActorId())
                .whereEqual(tabFilmActor.colFilmId(), 1)
                .orderAscBy(tabActor.colLastName())
                .findMany();

        assertFalse(fromMemory.isEmpty());
        assertEquals(fromDb, fromMemory);
    }

    @Test
    void entitiesJoinedTogether() {
        //a shortcut: one buffer joined with others gives a multi-entity target
        var memory = db.select(tabFilm).whereLess(tabFilm.colFilmId(), 11).findMany()
                .joinEntities(db.select(tabFilmActor).whereLess(tabFilmActor.colFilmId(), 11).findMany());

        var fromMemory = memory.select(tabFilm.colTitle(), tabFilmActor.colActorId())
                .join(tabFilmActor, tabFilm.colFilmId())
                .whereEqual(tabFilm.colFilmId(), 2)
                .findMany();

        var fromDb = db.select(tabFilmActor.colActorId()).whereEqual(tabFilmActor.colFilmId(), 2).findMany();
        assertEquals(fromDb.size(), fromMemory.size());
        String title = db.findOneByPk(tabFilm, 2).getTitle();
        assertTrue(fromMemory.stream().allMatch(p -> title.equals(p.getValue(tabFilm.colTitle()))));
    }

    @Test
    void aCacheOfTheDatabaseTables() {
        //InMemoryFilm read FILM, ACTOR and FILM_ACTOR at the start, the queries do not reach the database
        var fromCache = inMemoryFilm.select(tabFilm.colTitle())
                .whereGreater(tabFilm.colLength(), 180)
                .orderAscBy(tabFilm.colTitle())
                .findMany();

        assertFalse(fromCache.isEmpty());
        assertEquals(db.select(tabFilm.colTitle()).whereGreater(tabFilm.colLength(), 180).orderAscBy(tabFilm.colTitle()).findMany(),
                fromCache);
    }

    @Test
    void changesOfSeveralTables() {
        var memory = new MultiEntityTarget(
                db.findAll(tabActor).copy(),
                db.findAll(tabFilmActor).copy());
        int actors = memory.getEntities(tabActor).size();

        //each query changes the entities of its table
        memory.insert(new Actor().setActorId(10_000).setFirstName("NEW").setLastName("ACTOR")).execute();
        memory.insert(new FilmActor().setActorId(10_000).setFilmId(1)).execute();
        memory.update(tabActor.colLastName(), "RENAMED").whereEqual(tabActor.colActorId(), 1).execute();

        assertEquals(actors + 1, memory.getEntities(tabActor).size());
        //the new actor plays in the film 1
        assertTrue(memory.select(tabActor.colLastName())
                .join(tabFilmActor, tabActor.colActorId())
                .whereEqual(tabFilmActor.colFilmId(), 1)
                .findMany().contains("ACTOR"));
        assertEquals("RENAMED", memory.select(tabActor.colLastName()).whereEqual(tabActor.colActorId(), 1).findOne());
    }
}
