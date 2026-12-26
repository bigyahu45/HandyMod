package de.ja45.handy.mod;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TastenTest {
    @Test
    void f3KombinationenSindKeineDoppelbelegung() {
        assertTrue(Tasten.nurMitF3("key.debug.showAdvancedTooltips")); // F3+H, die Handy-Taste ist H
        assertFalse(Tasten.nurMitF3("key.debug.modifier")); // F3 selbst
        assertFalse(Tasten.nurMitF3("key.debug.overlay"));
        assertFalse(Tasten.nurMitF3("key.inventory"));
    }
}
