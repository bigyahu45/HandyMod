package de.ja45.handy.erweiterung.werkzeuge.karte;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class WegpunktDatenTest {
    private static WegpunktDaten alt() {
        WegpunktDaten d = new WegpunktDaten();
        Wegpunkt w = new Wegpunkt();
        w.name = "Dorf";
        w.dimension = "minecraft:overworld";
        d.fuer("Einzelspieler: Neue Welt").add(w);
        d.ziele.put("Einzelspieler: Neue Welt", "Dorf");
        d.pruefen();
        d.seitOrdner = 1000L;
        return d;
    }

    @Test
    void alteWeltBehaeltIhreWegpunkte() {
        WegpunktDaten d = alt();
        assertTrue(d.uebernehmen("Einzelspieler: Neue Welt", "Einzelspieler: Neue Welt (1)", 500));
        assertEquals("Dorf", d.fuer("Einzelspieler: Neue Welt (1)").get(0).name);
        assertEquals("Dorf", d.ziele.get("Einzelspieler: Neue Welt (1)"));
        d.fuer("Einzelspieler: Neue Welt (1)").clear();
        assertFalse(d.uebernehmen("Einzelspieler: Neue Welt", "Einzelspieler: Neue Welt (1)", 500), "nur einmal");
        assertEquals(1, d.fuer("Einzelspieler: Neue Welt").size(), "die andere Welt behält ihre");
    }

    @Test
    void neueWeltMitGleichemNamenFaengtLeerAn() {
        WegpunktDaten d = alt();
        assertFalse(d.uebernehmen("Einzelspieler: Neue Welt", "Einzelspieler: Neue Welt (2)", 2000));
        assertTrue(d.fuer("Einzelspieler: Neue Welt (2)").isEmpty());
    }
}
