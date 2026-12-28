package io.daobab.demo.example.part_c;

import io.daobab.demo.DemoApplication;
import io.daobab.demo.base.ServiceBase;
import org.springframework.boot.SpringApplication;
import org.springframework.stereotype.Component;

import java.util.List;


/**
 * ---------------------------------------------------------
 * SQL Operator Minus
 * ---------------------------------------------------------
 * - Example how to use 'minus': the rows of the first query which the second one does not return
 * - minus() is the Oracle name of the operator, except() the standard one. The example database runs in the MySQL
 *   mode of H2 (see application.properties), which knows only the standard EXCEPT - so except() is used here
 */
@Component
public class Minus extends ServiceBase<List<Integer>> {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, Minus.class.getName());
    }

    @Override
    public List<Integer> call() {
        return db.select(tabFilmActor.colFilmId())
                .whereLess(tabFilmActor.colFilmId(), 110)
                .except(db.select(tabFilmCategory.colFilmId())
                        .whereGreater(tabFilmCategory.colFilmId(), 10))
                .findMany();

    }


}
