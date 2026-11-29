package io.github.nicolasgoyon.safehaven;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SafeHavenTest {
    @Test
    void modIdIsSafeHaven() {
        assertEquals("safehaven", SafeHaven.MOD_ID);
    }
}
