package io.daobab.demo.engine;

import io.daobab.demo.dao.table.Category;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The key of {@code CATEGORY} comes of the sequence {@code CATEGORY_SEQ}: Daobab reads its next value in the form
 * of the engine. Every engine with sequences has it - MySQL has none.
 */
interface SequenceKeyContract extends SakilaOnEngine {

    @Test
    default void aKeyOfASequence() {
        // given
        //CATEGORY_SEQ starts with 20 (see the schema script of the engine)
        var transaction = db().beginTransaction();
        Category western;
        String found;
        try {
            // when
            western = new Category().setName("Western").setLastUpdate(LocalDateTime.of(2026, 12, 13, 10, 0)).insert(transaction);
            found = transaction.select(tabCategory.colName()).whereEqual(tabCategory.colID(), western.getCategoryId()).findOne();
        } finally {
            transaction.rollback();
        }

        // then
        assertTrue(western.getCategoryId() >= 20, "a key of the sequence: " + western.getCategoryId());
        assertEquals("Western", found);
    }
}
