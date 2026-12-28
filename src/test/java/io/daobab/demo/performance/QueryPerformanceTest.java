package io.daobab.demo.performance;

import io.daobab.demo.dao.SakilaDataBase;
import io.daobab.demo.dao.SakilaTables;
import io.daobab.demo.dao.table.Film;
import io.daobab.statement.condition.Order;
import io.daobab.statement.function.FunctionWhispererBuffer;
import io.daobab.target.buffer.nonheap.NonHeapEntities;
import io.daobab.target.buffer.single.Entities;
import io.daobab.target.buffer.single.EntityList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * ---------------------------------------------------------
 * Performance: the same queries over the same rows, four ways
 * ---------------------------------------------------------
 * <ul>
 *     <li><b>Stream</b> - a plain Java stream over the list of entities, the code one would write by hand</li>
 *     <li><b>Entities</b> - a Daobab query against the buffer on the heap (an EntityList)</li>
 *     <li><b>Entities + indexes</b> - the same buffer after calculateIndexes()</li>
 *     <li><b>NoHeap</b> - a Daobab query against the rows kept off the heap (NonHeapEntities); it builds the index of
 *     a column on the first query which can use one</li>
 * </ul>
 * The rows: the films of the database, copied {@code perf.copies} times (100 by default: 100 000 films).
 * <p>
 * Each query is checked to give the same answer four times, then timed: {@code perf.warmup} runs to warm the JIT up
 * (3 by default), then {@code perf.runs} measured runs (10 by default), of which the median is reported. The table is
 * logged at the end. The times are not asserted - they depend on the machine.
 * <p>
 * Not run by the default build. To run:
 * <pre>
 * mvn test -Pperformance
 * mvn test -Pperformance -Dperf.copies=500 -Dperf.runs=20
 * </pre>
 */
@Tag("performance")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class QueryPerformanceTest implements SakilaTables, FunctionWhispererBuffer {

    private static final Logger log = LoggerFactory.getLogger(QueryPerformanceTest.class);

    private static final int COPIES = Integer.getInteger("perf.copies", 100);
    private static final int WARMUP = Integer.getInteger("perf.warmup", 3);
    private static final int RUNS = Integer.getInteger("perf.runs", 10);
    /** The primary key lookups of one run of the lookup test. */
    private static final int LOOKUPS = 100;

    @Autowired
    private SakilaDataBase db;

    private Entities<Film> entities;
    private Entities<Film> indexed;
    private NonHeapEntities<Film> noHeap;

    private final List<Result> results = new ArrayList<>();

    @BeforeAll
    void buildTheRows() {
        Entities<Film> films = db.findAll(tabFilm);
        List<Film> copies = new ArrayList<>(films.size() * COPIES);
        for (int copy = 0; copy < COPIES; copy++) {
            for (Film film : films) {
                //an entity is immutable: each setter gives a new one
                copies.add(film.setFilmId(copy * 1_000 + film.getFilmId()).setTitle(film.getTitle() + " " + copy));
            }
        }
        entities = new EntityList<>(copies, Film.class);
        indexed = new EntityList<>(new ArrayList<>(copies), Film.class).calculateIndexes();
        noHeap = entities.toNonHeap();
        log.info("{} films; off the heap they take {} MB", copies.size(), noHeap.getBufferMemoryUsage() / (1024 * 1024));
    }

    @Test
    void equalOnAText() {
        compare("rating = 'PG'", false,
                () -> ids(entities.stream().filter(f -> "PG".equals(f.getRating()))),
                () -> entities.select(tabFilm.colFilmId()).whereEqual(tabFilm.colRating(), "PG").findMany(),
                () -> indexed.select(tabFilm.colFilmId()).whereEqual(tabFilm.colRating(), "PG").findMany(),
                () -> noHeap.select(tabFilm.colFilmId()).whereEqual(tabFilm.colRating(), "PG").findMany());
    }

    @Test
    void rangeOfANumber() {
        compare("length between 60 and 90", false,
                () -> ids(entities.stream().filter(f -> f.getLength() != null && f.getLength() >= 60 && f.getLength() <= 90)),
                () -> entities.select(tabFilm.colFilmId()).where(and().greaterOrEqual(tabFilm.colLength(), 60).lessOrEqual(tabFilm.colLength(), 90)).findMany(),
                () -> indexed.select(tabFilm.colFilmId()).where(and().greaterOrEqual(tabFilm.colLength(), 60).lessOrEqual(tabFilm.colLength(), 90)).findMany(),
                () -> noHeap.select(tabFilm.colFilmId()).where(and().greaterOrEqual(tabFilm.colLength(), 60).lessOrEqual(tabFilm.colLength(), 90)).findMany());
    }

    @Test
    void conditionsWithAndOr() {
        BigDecimal one = BigDecimal.ONE;
        BigDecimal cost = new BigDecimal(25);
        var where = or(
                and().greater(tabFilm.colLength(), 150).equal(tabFilm.colRating(), "R"),
                and().less(tabFilm.colRentalRate(), one).greater(tabFilm.colReplacementCost(), cost));
        compare("(length > 150 and rating = 'R') or (rate < 1 and cost > 25)", false,
                () -> ids(entities.stream().filter(f ->
                        (f.getLength() != null && f.getLength() > 150 && "R".equals(f.getRating()))
                                || (f.getRentalRate().compareTo(one) < 0 && f.getReplacementCost().compareTo(cost) > 0))),
                () -> entities.select(tabFilm.colFilmId()).where(where).findMany(),
                () -> indexed.select(tabFilm.colFilmId()).where(where).findMany(),
                () -> noHeap.select(tabFilm.colFilmId()).where(where).findMany());
    }

    @Test
    void textContaining() {
        compare("title like '%LOVE%'", false,
                () -> ids(entities.stream().filter(f -> f.getTitle().contains("LOVE"))),
                () -> entities.select(tabFilm.colFilmId()).whereLike(tabFilm.colTitle(), "%LOVE%").findMany(),
                () -> indexed.select(tabFilm.colFilmId()).whereLike(tabFilm.colTitle(), "%LOVE%").findMany(),
                () -> noHeap.select(tabFilm.colFilmId()).whereLike(tabFilm.colTitle(), "%LOVE%").findMany());
    }

    @Test
    void theFirstOfAnOrder() {
        Comparator<Film> order = Comparator.comparing(Film::getLength, Comparator.nullsFirst(Comparator.<Integer>naturalOrder()).reversed())
                .thenComparing(Film::getFilmId);
        //one Order for the three queries (the same as .orderDescBy(colLength()).orderAscBy(colFilmId()))
        var byLength = new Order().desc(tabFilm.colLength()).asc(tabFilm.colFilmId());
        compare("order by length desc, id limit 10", true,
                () -> ids(entities.stream().sorted(order).limit(10)),
                () -> entities.select(tabFilm.colFilmId()).orderBy(byLength).limitBy(10).findMany(),
                () -> indexed.select(tabFilm.colFilmId()).orderBy(byLength).limitBy(10).findMany(),
                () -> noHeap.select(tabFilm.colFilmId()).orderBy(byLength).limitBy(10).findMany());
    }

    @Test
    void aCount() {
        compare("count where rating = 'G'", true,
                () -> List.of(entities.stream().filter(f -> "G".equals(f.getRating())).count()),
                () -> List.of(entities.select(count(tabFilm)).whereEqual(tabFilm.colRating(), "G").findOne()),
                () -> List.of(indexed.select(count(tabFilm)).whereEqual(tabFilm.colRating(), "G").findOne()),
                () -> List.of(noHeap.select(count(tabFilm)).whereEqual(tabFilm.colRating(), "G").findOne()));
    }

    @Test
    void wholeEntities() {
        //the rows come back as entities: the off-heap buffer builds each of them anew
        compare("whole entities where rating = 'NC-17'", false,
                () -> ids(entities.stream().filter(f -> "NC-17".equals(f.getRating()))),
                () -> ids(entities.select(tabFilm).whereEqual(tabFilm.colRating(), "NC-17").findMany().stream()),
                () -> ids(indexed.select(tabFilm).whereEqual(tabFilm.colRating(), "NC-17").findMany().stream()),
                () -> ids(noHeap.select(tabFilm).whereEqual(tabFilm.colRating(), "NC-17").findMany().stream()));
    }

    @Test
    void lookupsByThePrimaryKey() {
        int[] keys = new Random(42).ints(LOOKUPS, 1, COPIES * 1_000).toArray();
        compare(LOOKUPS + " lookups by the primary key", true,
                () -> lookups(keys, id -> entities.stream().filter(f -> f.getFilmId() == id).findFirst().map(Film::getTitle).orElse(null)),
                () -> lookups(keys, id -> entities.select(tabFilm.colTitle()).whereEqual(tabFilm.colFilmId(), id).findOne()),
                () -> lookups(keys, id -> indexed.select(tabFilm.colTitle()).whereEqual(tabFilm.colFilmId(), id).findOne()),
                () -> lookups(keys, id -> noHeap.select(tabFilm.colTitle()).whereEqual(tabFilm.colFilmId(), id).findOne()));
    }

    @AfterAll
    void report() {
        String format = "%-62s %9s %11s %11s %13s %11s%n";
        StringBuilder table = new StringBuilder(String.format("%nQuery performance over %d films, median of %d runs (ms)%n", COPIES * 1_000, RUNS));
        table.append(String.format(format, "query", "rows", "Stream", "Entities", "Entities+idx", "NoHeap"));
        for (Result result : results) {
            table.append(String.format(format, result.name(), result.rows(),
                    ms(result.stream()), ms(result.entities()), ms(result.indexed()), ms(result.noHeap())));
        }
        log.info(table.toString());
    }

    // ----------------------------------------------------------------- the harness

    private record Result(String name, int rows, long stream, long entities, long indexed, long noHeap) {
    }

    /**
     * Checks that the four ways give the same answer, then times each of them.
     *
     * @param ordered whether the answer has an order (else it is compared as a set of rows)
     */
    private void compare(String name, boolean ordered, Supplier<List<?>> stream, Supplier<List<?>> entitiesQuery,
                         Supplier<List<?>> indexedQuery, Supplier<List<?>> noHeapQuery) {
        List<?> expected = normalised(stream.get(), ordered);
        assertEquals(expected, normalised(entitiesQuery.get(), ordered), name + ": Entities");
        assertEquals(expected, normalised(indexedQuery.get(), ordered), name + ": Entities with indexes");
        assertEquals(expected, normalised(noHeapQuery.get(), ordered), name + ": NoHeap");

        results.add(new Result(name, expected.size(), median(stream), median(entitiesQuery), median(indexedQuery), median(noHeapQuery)));
    }

    /** The median time of the measured runs, in nanoseconds. */
    private static long median(Supplier<List<?>> query) {
        for (int i = 0; i < WARMUP; i++) {
            query.get();
        }
        long[] times = new long[RUNS];
        for (int i = 0; i < RUNS; i++) {
            long start = System.nanoTime();
            query.get();
            times[i] = System.nanoTime() - start;
        }
        java.util.Arrays.sort(times);
        return times[RUNS / 2];
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static List<?> normalised(List<?> rows, boolean ordered) {
        if (ordered) {
            return new ArrayList<>(rows);
        }
        List sorted = new ArrayList<>(rows);
        sorted.sort(null);
        return sorted;
    }

    private static List<Integer> ids(java.util.stream.Stream<Film> films) {
        return films.map(Film::getFilmId).toList();
    }

    private static List<String> lookups(int[] keys, java.util.function.IntFunction<String> lookup) {
        List<String> titles = new ArrayList<>(keys.length);
        for (int key : keys) {
            titles.add(lookup.apply(key));
        }
        return titles;
    }

    private static String ms(long nanos) {
        return String.format("%.2f", nanos / 1_000_000.0);
    }
}
