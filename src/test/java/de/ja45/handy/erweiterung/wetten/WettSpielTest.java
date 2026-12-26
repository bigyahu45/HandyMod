package de.ja45.handy.erweiterung.wetten;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class WettSpielTest {
    private static final String SID = "abcdef0123456789";
    private static final int HOST = WettSpiel.GASTGEBER;
    private static final int GAST = WettSpiel.GAST;
    private final Random zufall = new Random(7);

    private WettSpiel lesen(WettArt art, List<Integer> v) {
        return WettSpiel.aus(art, SID, "Alex", "Steve", v);
    }

    private boolean folgt(WettArt art, List<Integer> alt, List<Integer> neu, int von) {
        return WettSpiel.darfFolgen(art, SID, "Alex", "Steve", alt, neu, von);
    }

    /** Angebot, Annahme, Aufdecken. */
    private List<List<Integer>> bisAufgedeckt(WettArt art, int einsatz, int wahlHost, int wahlGast) {
        int[] h = WettSpiel.geheimnis(zufall, wahlHost);
        List<Integer> a = WettSpiel.angebot(art, SID, einsatz, "Alex", "Steve", h);
        List<Integer> b = WettSpiel.mit(a, WettSpiel.geheimnis(zufall, wahlGast));
        return List.of(a, b, WettSpiel.mit(b, h));
    }

    @Test
    void ablaufVomAngebotBisZumErgebnis() {
        for (WettArt art : WettArt.values()) {
            List<List<Integer>> s = bisAufgedeckt(art, 250, 0, 1);
            assertEquals(WettSpiel.Phase.ANGEBOT, lesen(art, s.get(0)).phase());
            assertEquals(GAST, lesen(art, s.get(0)).amZug());
            assertEquals(250, lesen(art, s.get(0)).einsatz());
            assertEquals(WettSpiel.Phase.ANGENOMMEN, lesen(art, s.get(1)).phase());
            assertEquals(HOST, lesen(art, s.get(1)).amZug());
            assertEquals(art.brett == null ? WettSpiel.Phase.FERTIG : WettSpiel.Phase.LAEUFT, lesen(art, s.get(2)).phase(), art.name);
            assertTrue(folgt(art, s.get(0), s.get(1), GAST));
            assertTrue(folgt(art, s.get(1), s.get(2), HOST));
            assertTrue(s.get(2).size() + 42 <= 100, "so viel nimmt der Messenger-Server höchstens an");
        }
    }

    @Test
    void keinerKannNachtraeglichEtwasAendern() {
        List<List<Integer>> s = bisAufgedeckt(WettArt.MUENZE, 100, 0, 0);
        // Der Gastgeber sucht sich nach der Annahme ein besseres Geheimnis aus
        List<Integer> anderes = WettSpiel.mit(s.get(1), WettSpiel.geheimnis(zufall, 0));
        assertNull(lesen(WettArt.MUENZE, anderes));
        assertFalse(folgt(WettArt.MUENZE, s.get(1), anderes, HOST));
        // Der Gast nimmt an und ändert dabei den Einsatz
        List<Integer> billiger = new ArrayList<>(s.get(1));
        billiger.set(1, 1);
        assertFalse(folgt(WettArt.MUENZE, s.get(0), billiger, GAST));
        List<Integer> aufgedecktBilliger = new ArrayList<>(s.get(2));
        aufgedecktBilliger.set(1, 1);
        assertNull(lesen(WettArt.MUENZE, aufgedecktBilliger), "der Einsatz steckt im Siegel");
        // Dasselbe Geheimnis in einem anderen Spiel, unter anderem Namen, in einer anderen Wette
        assertNull(lesen(WettArt.RAD, s.get(2)));
        assertNull(WettSpiel.aus(WettArt.MUENZE, SID, "Alex", "Bob", s.get(2)));
        assertNull(WettSpiel.aus(WettArt.MUENZE, "anderewette", "Alex", "Steve", s.get(2)));
        assertNotNull(WettSpiel.aus(WettArt.MUENZE, SID, "ALEX", "steve", s.get(2)), "Groß und klein ist egal");
    }

    @Test
    void jederDarfNurFuerSichHandeln() {
        List<List<Integer>> s = bisAufgedeckt(WettArt.TTT, 100, 0, 0);
        assertFalse(folgt(WettArt.TTT, s.get(0), s.get(1), HOST), "der Gastgeber nimmt für den Gast an");
        assertFalse(folgt(WettArt.TTT, s.get(0), s.get(2), HOST), "der Gastgeber macht alles allein");
        assertFalse(folgt(WettArt.TTT, s.get(0), s.get(2), GAST));
        assertFalse(folgt(WettArt.TTT, s.get(1), s.get(1), HOST), "nichts Neues");
        assertFalse(folgt(WettArt.TTT, s.get(2), s.get(1), HOST), "Rückschritt");
        WettSpiel w = lesen(WettArt.TTT, s.get(2));
        int erster = w.amZug();
        int zweiter = 3 - erster;
        List<Integer> z1 = WettSpiel.mit(s.get(2), 4);
        assertTrue(folgt(WettArt.TTT, s.get(2), z1, erster));
        assertFalse(folgt(WettArt.TTT, s.get(2), z1, zweiter), "zieht, obwohl der andere dran ist");
        assertFalse(folgt(WettArt.TTT, s.get(2), WettSpiel.mit(z1, 0), erster), "zieht für den anderen gleich mit");
        assertNull(lesen(WettArt.TTT, WettSpiel.mit(z1, 4)), "Feld ist besetzt");
        assertNull(lesen(WettArt.TTT, WettSpiel.mit(s.get(2), 9)));
        // Aufdecken und der erste Zug dürfen zusammen ankommen, wenn der Gastgeber anfängt
        assertEquals(erster == HOST, folgt(WettArt.TTT, s.get(1), z1, HOST));
    }

    @Test
    void brettspielHatDenRichtigenSieger() {
        for (int i = 0; i < 20; i++) {
            List<Integer> v = bisAufgedeckt(WettArt.TTT, 5, 0, 0).get(2);
            WettSpiel w = lesen(WettArt.TTT, v);
            int erster = w.amZug();
            assertEquals(1, w.brettNummer(erster));
            assertEquals(2, w.brettNummer(3 - erster));
            WettSpiel ende = lesen(WettArt.TTT, WettSpiel.mit(v, 0, 3, 1, 4, 2));
            assertEquals(erster, ende.sieger());
            assertEquals(0, ende.amZug());
            WettSpiel zweite = lesen(WettArt.TTT, WettSpiel.mit(v, 0, 3, 1, 4, 8, 5));
            assertEquals(3 - erster, zweite.sieger());
            assertEquals(WettSpiel.UNENTSCHIEDEN, lesen(WettArt.TTT, WettSpiel.mit(v, 0, 1, 2, 4, 3, 5, 7, 6, 8)).sieger());
        }
    }

    @Test
    void schereSteinPapier() {
        int[][] erwartet = { // Zeile: Gastgeber, Spalte: Gast
            {WettSpiel.UNENTSCHIEDEN, GAST, HOST}, // Schere
            {HOST, WettSpiel.UNENTSCHIEDEN, GAST}, // Stein
            {GAST, HOST, WettSpiel.UNENTSCHIEDEN}}; // Papier
        for (int h = 0; h < 3; h++) {
            for (int g = 0; g < 3; g++) {
                WettSpiel w = lesen(WettArt.SSP, bisAufgedeckt(WettArt.SSP, 1, h, g).get(2));
                assertArrayEquals(new int[] {h, g}, w.werte());
                assertEquals(erwartet[h][g], w.sieger(), h + " gegen " + g);
            }
        }
    }

    @Test
    void glueckIstGleichVerteilt() {
        for (WettArt art : new WettArt[] {WettArt.MUENZE, WettArt.WUERFEL, WettArt.KARTE, WettArt.RAD}) {
            int host = 0;
            int n = 4000;
            for (int i = 0; i < n; i++) {
                WettSpiel w = lesen(art, bisAufgedeckt(art, 1, 0, 0).get(2));
                assertTrue(w.sieger() == HOST || w.sieger() == GAST, "Glücksspiele gehen nie unentschieden aus");
                host += w.sieger() == HOST ? 1 : 0;
                int[] v = w.werte();
                if (art == WettArt.WUERFEL) {
                    assertEquals(v[0] + v[1] > v[2] + v[3], w.sieger() == HOST);
                } else if (art == WettArt.KARTE) {
                    assertEquals(v[0] % 13 > v[1] % 13, w.sieger() == HOST);
                }
            }
            assertEquals(0.5, host / (double) n, 0.035, art.name);
        }
    }

    @Test
    void unsinnWirdAbgelehnt() {
        List<Integer> a = bisAufgedeckt(WettArt.MUENZE, 100, 0, 0).get(0);
        assertNull(lesen(WettArt.MUENZE, List.of()));
        assertNull(lesen(WettArt.MUENZE, a.subList(0, 9)));
        assertNull(lesen(WettArt.MUENZE, WettSpiel.mit(a, 1, 2)));
        assertNull(lesen(null, a));
        List<Integer> minus = new ArrayList<>(a);
        minus.set(1, -5);
        assertNull(lesen(WettArt.MUENZE, minus));
        List<Integer> version = new ArrayList<>(a);
        version.set(0, 2);
        assertNull(lesen(WettArt.MUENZE, version));
        List<Integer> s = bisAufgedeckt(WettArt.MUENZE, 100, 0, 0).get(2);
        assertNull(lesen(WettArt.MUENZE, WettSpiel.mit(s, 0)), "nach dem Ende kommt nichts mehr");
    }

    // ------------------------------------------------------------------ Schulden

    private Wette wette(boolean gastgeber, int einsatz) {
        Wette w = new Wette();
        w.sid = SID;
        w.art = WettArt.MUENZE.id;
        w.ich = gastgeber ? "Alex" : "Steve";
        w.mit = gastgeber ? "Steve" : "Alex";
        w.gastgeber = gastgeber;
        w.verlauf = bisAufgedeckt(WettArt.MUENZE, einsatz, 0, 0).get(2);
        return w;
    }

    @Test
    void genauEinerZahltUndNurEinmal() {
        for (int i = 0; i < 30; i++) {
            Wette host = wette(true, 100);
            Wette gast = wette(false, 100);
            gast.verlauf = host.verlauf;
            Wette verlierer = host.stand() == Wette.Stand.VERLOREN ? host : gast;
            Wette gewinner = verlierer == host ? gast : host;
            assertEquals(Wette.Stand.GEWONNEN, gewinner.stand());
            assertEquals(Wette.Stand.VERLOREN, verlierer.stand());
            assertTrue(verlierer.ichSchulde());
            assertFalse(gewinner.ichSchulde());
            assertTrue(gewinner.erSchuldet());
            verlierer.meine += "B";
            gewinner.seine = verlierer.meine;
            assertFalse(verlierer.ichSchulde());
            assertFalse(gewinner.erSchuldet());
            gewinner.meine += "N";
            verlierer.seine = gewinner.meine;
            assertTrue(verlierer.ichSchulde(), "Geld kam nicht an");
            assertTrue(gewinner.erSchuldet());
            verlierer.meine += "B";
            assertFalse(verlierer.ichSchulde());
        }
        Wette spass = wette(true, 0);
        assertFalse(spass.ichSchulde() || spass.erSchuldet());
    }

    @Test
    void falscheMeldungenKostenNichts() {
        Wette w = wette(true, 100);
        while (w.stand() != Wette.Stand.GEWONNEN) {
            w = wette(true, 100);
        }
        // Der Verlierer behauptet, ich hätte aufgegeben, bezahlt oder die Zeit sei um: Das kann er nur über sich selbst sagen
        w.seine = "GTNE";
        assertEquals(Wette.Stand.GEWONNEN, w.stand());
        assertFalse(w.ichSchulde());
        assertTrue(w.erSchuldet());
    }
}
