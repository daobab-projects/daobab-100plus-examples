package io.daobab.demo.example.function;

import io.daobab.demo.DemoApplication;
import io.daobab.demo.base.ServiceBase;
import io.daobab.statement.function.FunctionWhispererH2;
import org.springframework.boot.SpringApplication;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * ---------------------------------------------------------
 * SumRows
 * ---------------------------------------------------------
 */
@Component
public class FunctionSumRows extends ServiceBase<List<BigDecimal>> implements FunctionWhispererH2 {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, FunctionSumRows.class.getName());
    }

    @Override
    public List<BigDecimal> call() {
        //sumRows adds up the columns of each row (RENTAL_RATE + REPLACEMENT_COST) - it is no aggregate,
        //so it is not grouped
        return db.select(sumRows(tabFilm.colRentalRate(), tabFilm.colReplacementCost()).cast(BigDecimal.class))
                .whereLess(tabFilm.colFilmId(), 10)
                .findMany();
    }


}
