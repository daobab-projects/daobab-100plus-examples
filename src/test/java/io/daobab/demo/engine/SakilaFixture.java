package io.daobab.demo.engine;

import io.daobab.demo.dao.Lang;
import io.daobab.demo.dao.table.Actor;
import io.daobab.demo.dao.table.Customer;
import io.daobab.demo.dao.table.Film;
import io.daobab.demo.dao.table.FilmActor;
import io.daobab.demo.dao.table.FilmCategory;
import io.daobab.demo.dao.table.Language;
import io.daobab.demo.dao.table.Rental;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * A few Sakila rows, the same on every engine: every Java type of the entities is there (texts, numbers, decimals,
 * dates, timestamps, booleans, an enum).
 * <p>
 * The categories (Action, Comedy, Drama) come of the schema script of each engine.
 */
final class SakilaFixture {

    static final LocalDateTime LAST_UPDATE = LocalDateTime.of(2006, 2, 15, 4, 34, 33);

    static final int ACTION = 1;
    static final int COMEDY = 2;
    static final int DRAMA = 3;

    private SakilaFixture() {
    }

    static void insertInto(PlainJdbcInsert jdbc) {
        jdbc.insert(languages());
        jdbc.insert(films());
        jdbc.insert(actors());
        jdbc.insert(filmActors());
        jdbc.insert(filmCategories());
        jdbc.insert(customers());
        jdbc.insert(rentals());
    }

    static List<Language> languages() {
        return List.of(
                language(1, Lang.English),
                language(2, Lang.Italian),
                language(3, Lang.Japanese));
    }

    static List<Film> films() {
        return List.of(
                film(1, "ACADEMY DINOSAUR", 1, "0.99", 86, "PG"),
                film(2, "ACE GOLDFINGER", 1, "4.99", 48, "G").setOriginalLanguageId(2),
                film(3, "ADAPTATION HOLES", 1, "2.99", 50, "NC-17"),
                film(4, "AFFAIR PREJUDICE", 1, "2.99", 117, "G"),
                film(5, "AFRICAN EGG", 2, "2.99", 130, "G"),
                film(6, "AGENT TRUMAN", 3, "2.99", 169, "PG"),
                film(7, "AIRPLANE SIERRA", 1, "4.99", 62, "PG-13"),
                film(8, "AIRPORT POLLOCK", 1, "4.99", 54, "R"));
    }

    static Film film(int id) {
        return films().stream().filter(f -> f.getFilmId() == id).findFirst().orElseThrow();
    }

    static List<Actor> actors() {
        return List.of(
                actor(1, "PENELOPE", "GUINESS"),
                actor(2, "NICK", "WAHLBERG"),
                actor(3, "ED", "CHASE"),
                actor(4, "JENNIFER", "DAVIS"));
    }

    static List<FilmActor> filmActors() {
        return List.of(
                filmActor(1, 1), filmActor(1, 7),
                filmActor(2, 3),
                filmActor(3, 1), filmActor(3, 5),
                filmActor(4, 6), filmActor(4, 7), filmActor(4, 8));
    }

    static List<FilmCategory> filmCategories() {
        return List.of(
                filmCategory(1, DRAMA), filmCategory(2, ACTION), filmCategory(3, ACTION), filmCategory(4, COMEDY),
                filmCategory(5, DRAMA), filmCategory(6, ACTION), filmCategory(7, COMEDY), filmCategory(8, DRAMA));
    }

    static List<Customer> customers() {
        return List.of(
                customer(1, "MARY", "SMITH", true),
                customer(2, "PATRICIA", "JOHNSON", true),
                customer(3, "LINDA", "WILLIAMS", false));
    }

    static List<Rental> rentals() {
        return List.of(
                rental(1, LocalDateTime.of(2005, 5, 24, 22, 53, 30), 1, LocalDateTime.of(2005, 5, 26, 22, 4, 30)),
                rental(2, LocalDateTime.of(2005, 5, 24, 22, 54, 33), 2, LocalDateTime.of(2005, 5, 28, 19, 40, 33)),
                rental(3, LocalDateTime.of(2005, 5, 24, 23, 3, 39), 1, null));
    }

    static Rental rental(int id) {
        return rentals().stream().filter(r -> r.getRentalId().intValue() == id).findFirst().orElseThrow();
    }

    private static Language language(int id, Lang name) {
        return new Language().setLanguageId(id).setName(name).setLastUpdate(LAST_UPDATE);
    }

    private static Film film(int id, String title, int languageId, String rentalRate, int length, String rating) {
        return new Film()
                .setFilmId(id)
                .setTitle(title)
                .setDescription("A film no. " + id + " of the Sakila sample - its title is " + title)
                .setReleaseYear(LocalDate.of(2006, 1, 1))
                .setLanguageId(languageId)
                .setRentalDuration(3 + id % 5)
                .setRentalRate(new BigDecimal(rentalRate))
                .setLength(length)
                .setReplacementCost(new BigDecimal("19.99"))
                .setRating(rating)
                .setSpecialFeatures("Trailers,Deleted Scenes")
                .setLastUpdate(LAST_UPDATE);
    }

    private static Actor actor(int id, String firstName, String lastName) {
        return new Actor().setActorId(id).setFirstName(firstName).setLastName(lastName).setLastUpdate(LAST_UPDATE);
    }

    private static FilmActor filmActor(int actorId, int filmId) {
        return new FilmActor().setActorId(actorId).setFilmId(filmId).setLastUpdate(LAST_UPDATE);
    }

    private static FilmCategory filmCategory(int filmId, int categoryId) {
        return new FilmCategory().setFilmId(filmId).setCategoryId(categoryId).setLastUpdate(LAST_UPDATE);
    }

    private static Customer customer(int id, String firstName, String lastName, boolean active) {
        return new Customer()
                .setCustomerId(id)
                .setStoreId(1)
                .setFirstName(firstName)
                .setLastName(lastName)
                .setEmail(firstName + "." + lastName + "@sakilacustomer.org")
                .setAddressId(4 + id)
                .setActive(active)
                .setCreateDate(LocalDateTime.of(2006, 2, 14, 22, 4, 36))
                .setLastUpdate(LAST_UPDATE);
    }

    private static Rental rental(int id, LocalDateTime rentalDate, int customerId, LocalDateTime returnDate) {
        return new Rental()
                .setRentalId(BigDecimal.valueOf(id))
                .setRentalDate(rentalDate)
                .setInventoryId(BigDecimal.valueOf(100 + id))
                .setCustomerId(customerId)
                .setReturnDate(returnDate)
                .setStaffId(1)
                .setLastUpdate(LAST_UPDATE);
    }
}
