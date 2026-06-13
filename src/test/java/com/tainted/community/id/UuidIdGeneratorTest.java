package com.tainted.community.id;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UuidIdGeneratorTest {

    private final UuidIdGenerator generator = new UuidIdGenerator();

    @Test
    void newIdIsNonBlank() {
        String id = generator.newId();
        assertNotNull(id);
        assertFalse(id.trim().isEmpty());
    }

    @Test
    void newIdIsUnique() {
        assertNotEquals(generator.newId(), generator.newId());
    }
}
