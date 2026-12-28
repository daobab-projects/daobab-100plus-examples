package io.daobab.demo.dao.procedure;

import java.math.BigDecimal;

/**
 * The stored procedures of the example H2 database. H2 runs a procedure as a static Java method, registered in
 * schema.sql by {@code CREATE ALIAS}.
 */
public final class H2Procedures {

    private H2Procedures() {
    }

    /**
     * The procedure {@code TEST}, called by {@code SakilaDataBase.test(SomeIn)}: the length of the text plus the age.
     */
    public static BigDecimal test(String text, Integer age) {
        int length = text == null ? 0 : text.length();
        return BigDecimal.valueOf(length + (age == null ? 0 : age));
    }
}
