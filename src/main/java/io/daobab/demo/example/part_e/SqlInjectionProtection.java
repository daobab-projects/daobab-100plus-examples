package io.daobab.demo.example.part_e;

import io.daobab.demo.DemoApplication;
import io.daobab.demo.base.ServiceBase;
import io.daobab.demo.dao.table.FilmText;
import org.springframework.boot.SpringApplication;
import org.springframework.stereotype.Component;

/**
 * ---------------------------------------------------------
 * SQL Injection Protection
 * ---------------------------------------------------------
 * - Daobab protection against SQLInjection
 * - every value is sent to the database as a bound parameter of a prepared statement, never as a part of the SQL,
 * so a value crafted to break out of the SQL is stored as it is - as plain text
 */
@Component
public class SqlInjectionProtection extends ServiceBase<FilmText> {

    public static final String MALICIOUS_DESCRIPTION = " ');  Drop table xxx; Select * from film where (film.title like '%a";

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, SqlInjectionProtection.class.getName());
    }

    @Override
    public FilmText call() {
        var t = tabFilmText;
        new FilmText()
                .setFilmId(1)
                .setDescription(MALICIOUS_DESCRIPTION)
                .update(db, t.colDescription());

        //the description holds the text exactly as given, nothing of it was executed
        return db.select(t).whereEqual(t.colFilmId(), 1).findOne();
    }
}
