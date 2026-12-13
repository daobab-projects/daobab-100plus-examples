package io.daobab.demo;

import io.daobab.demo.dao.SakilaDataBase;
import io.daobab.demo.dao.SakilaTables;
import io.daobab.demo.dao.procedure.SomeIn;
import io.daobab.demo.dao.procedure.SomeOut;
import io.daobab.model.TableColumn;
import io.daobab.statement.function.FunctionWhispererH2;
import io.daobab.target.database.meta.MetaDataTables;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TestProcedureCall implements MetaDataTables, FunctionWhispererH2, SakilaTables {

    private final Logger log = LoggerFactory.getLogger("Test");

    @Autowired
    private SakilaDataBase db;

    @Test
    void test(){
        SomeIn in=new SomeIn("tgest",12);
        SomeOut out=db.callProcedure("test",in,new SomeOut());
        //the procedure TEST (H2Procedures.test) gives the length of the text plus the age
        assertEquals(0, new java.math.BigDecimal("17").compareTo(out.getResult()));
    }

    @Test
    void test1(){

        var columns=tabFilm.columns().stream().map(TableColumn::getColumn).map(c->max(length(c)).as(c.getColumnName())).collect(Collectors.toList());

        var res=db.select(columns).findOne();
        log.info(res.toString());

        var metaColumn =db.getMetaDataForColumn(tabFilm.colTitle());

        log.info(metaColumn.getColumnSize().toString());

        var res2=db.select(tabFilm.colRentalRate())
                .groupBy(tabFilm.colRentalRate())
                .findMany();

        res2.forEach(c->log.info(c.toString()));
//        log.info(res.toJson());
    }


    @Test
    void test2(){
        //every table of the database, with its columns, read out of the meta data
        var metaData=db.getMetaData();

        for (var metaTable:metaData.select(tabMetaTable.colTableName()).findMany()){

            var columns=metaData.select(tabMetaColumn.colColumnName())
                    .whereEqual(tabMetaColumn.colTableName(),metaTable)
                    .findMany();

            assertFalse(columns.isEmpty(), "no columns read for "+metaTable);
            log.info(metaTable+": "+String.join(", ",columns));
        }
    }



    @Test
    void test3(){

        var optmeta=db.getMetaData().getMetaColumn(tabFilm.colFilmId());

        optmeta.ifPresent(c->log.info(c.toJson()));

        db.getMetaData().select(tabMetaIndex)
                .where(and()
                        .equal(tabMetaIndex.colColumnName(),tabFilm.colFilmId().getColumnName())
                        .equal(tabMetaIndex.colTableName(),db.getEntityName(tabFilm.entityClass())))
                    .findMany().forEach(c->log.info(c.toJson()));



    }



}
