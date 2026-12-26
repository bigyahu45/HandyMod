package de.ja45.handy.erweiterung.spiele;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class SpielUhrTest {
    @Test
    void laeuftNurSolangeDasSpielZuSehenIst() {
        SpielUhr u = new SpielUhr();
        assertEquals(10_000, u.bild(true, 10_000));
        assertEquals(10_100, u.bild(true, 10_100));
        // Handy eine Minute weggesteckt
        assertEquals(10_100, u.bild(true, 70_100));
        assertEquals(10_150, u.bild(true, 70_150));
        // Vorschau in der App-Übersicht wird gezeichnet, zählt aber nicht
        for (int t = 70_200; t <= 75_150; t += 50) {
            assertEquals(10_150, u.bild(false, t));
        }
        assertEquals(10_200, u.bild(true, 75_200));
        assertEquals(10_200, u.zeit());
    }
}
