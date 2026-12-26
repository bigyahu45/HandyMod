package de.ja45.handy.erweiterung.wetten;

import static org.junit.jupiter.api.Assertions.*;

import de.ja45.handy.erweiterung.wetten.Wette.Stand;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Zwei Handys, von denen eins betrügen will: Was es schickt, darf dem anderen nie schaden. */
class WetteTest {
    private static final long T0 = 1_000_000_000L;
    private final Random zufall = new Random(5);
    private int nr;

    private Wette wette(WettArt art, int einsatz, boolean ichGastgeber) {
        Wette w = new Wette();
        w.sid = "w" + nr++;
        w.art = art.id;
        w.ich = "Ich";
        w.mit = "Nele";
        w.gastgeber = ichGastgeber;
        w.erstellt = w.zeit = w.zugSeit = T0;
        w.geheim = WettSpiel.geheimnis(zufall, 0);
        w.verlauf = WettSpiel.angebot(art, w.sid, einsatz, ichGastgeber ? "Ich" : "Nele", ichGastgeber ? "Nele" : "Ich", w.geheim);
        return w;
    }

    private List<Integer> angenommen(Wette w) {
        return WettSpiel.mit(w.verlauf, WettSpiel.geheimnis(zufall, 0));
    }

    /** Eine fertig geloste Münzwette, die ich gewonnen oder verloren habe. */
    private Wette muenze(boolean gewonnen) {
        while (true) {
            Wette w = wette(WettArt.MUENZE, 50, true);
            assertTrue(w.empfangen(angenommen(w), "", false, T0 + 5000).neu());
            assertEquals(Stand.WARTET, w.stand());
            w.verlauf = WettSpiel.mit(w.verlauf, w.geheim);
            if (w.stand() == (gewonnen ? Stand.GEWONNEN : Stand.VERLOREN)) {
                return w;
            }
        }
    }

    @Test
    void aufgebenVorDemLosenZaehltNicht() {
        Wette w = wette(WettArt.MUENZE, 0, false);
        w.verlauf = angenommen(w);
        assertFalse(w.empfangen(w.verlauf, "G", false, T0 + 5000).neu());
        assertFalse(w.empfangen(w.verlauf, "T", false, T0 + 5000).neu());
        assertEquals(Stand.WARTET, w.stand(), "sonst stünde „Gewonnen“ da, ohne dass etwas gelost wurde");
        w.seine = "G"; // schon so gespeichert
        assertEquals(Stand.WARTET, w.stand());
    }

    @Test
    void zurueckgezogenesAngebotGiltNurFuerGekreuzteAnnahmen() {
        Wette w = wette(WettArt.MUENZE, 100, true);
        w.meine = "L";
        w.zuUm = T0 + 20_000;
        assertEquals(Stand.ZURUECKGEZOGEN, w.stand());
        List<Integer> an = angenommen(w);
        // Mit immer längeren Texten lässt sich die Frist nicht mehr verlängern
        for (int s = 1; s <= 5; s++) {
            assertFalse(w.empfangen(w.verlauf, "BBBBB".substring(0, s), false, T0 + 20_000 + s * 9000L).neu());
        }
        Wette.Folge f = w.empfangen(an, "", false, T0 + 65_000);
        assertFalse(f.neu());
        assertTrue(f.antworten(), "der andere soll erfahren, dass es zu spät war");
        assertEquals(Stand.ZURUECKGEZOGEN, w.stand());

        w.zuUm = T0 + 62_000; // nur 3 Sekunden vorher: war schon unterwegs
        assertTrue(w.empfangen(an, "", false, T0 + 65_000).neu());
        assertEquals(Stand.WARTET, w.stand());
        assertEquals("", w.meine);
    }

    @Test
    void keineZweiteGeldwetteNebenher() {
        Wette w = wette(WettArt.MUENZE, 100, true);
        assertTrue(w.empfangen(angenommen(w), "", true, T0 + 5000).antworten());
        assertEquals(Stand.ZURUECKGEZOGEN, w.stand());
        Wette spass = wette(WettArt.MUENZE, 0, true);
        spass.empfangen(angenommen(spass), "", true, T0 + 5000);
        assertEquals(Stand.WARTET, spass.stand());
    }

    @Test
    void altesAngebotLaesstSichNichtTageSpaeterAnnehmen() {
        Wette w = wette(WettArt.MUENZE, 100, true);
        w.empfangen(angenommen(w), "", false, T0 + 3 * 24 * 3_600_000L);
        assertEquals(Stand.ABGELAUFEN, w.stand());
        assertFalse(w.empfangen(angenommen(w), "", false, T0 + 3 * 24 * 3_600_000L + 1000).neu(), "auch nicht beim zweiten Versuch");
    }

    @Test
    void bezahltLaesstSichNichtImVorausBehaupten() {
        Wette w = wette(WettArt.MUENZE, 50, true);
        w.empfangen(angenommen(w), "BBBBBB", false, T0 + 5000);
        assertEquals("", w.seine);
        Wette g = muenze(true);
        assertTrue(g.erSchuldet());
        g.empfangen(g.verlauf, "BBBBBB", false, T0 + 9000);
        assertEquals("B", g.seine, "einmal bezahlt, mehr nicht");
        assertFalse(g.erSchuldet());
        g.meine = "N";
        assertTrue(g.erSchuldet(), "„kam nicht an“ wirkt");
        g.empfangen(g.verlauf, "BB", false, T0 + 20_000);
        assertEquals("BB", g.seine);
        assertFalse(g.erSchuldet());
    }

    @Test
    void kamNichtAnGiltErstNachDerZahlung() {
        Wette v = muenze(false);
        assertTrue(v.ichSchulde());
        v.empfangen(v.verlauf, "NNN", false, T0 + 7000);
        assertEquals("", v.seine);
        v.meine = "B";
        v.zahlt = true;
        v.empfangen(v.verlauf, "N", false, T0 + 8000);
        assertEquals("", v.seine, "die Zahlung ist noch unterwegs");
        v.zahlt = false;
        v.empfangen(v.verlauf, "NNN", false, T0 + 20_000);
        assertEquals("N", v.seine);
        assertTrue(v.ichSchulde());
        v.empfangen(v.verlauf, "NE", false, T0 + 30_000);
        assertFalse(v.ichSchulde(), "erlassen");
    }

    @Test
    void ergebnisKipptNichtNachtraeglich() {
        // Tic-Tac-Toe: Nele kann mit dem nächsten Zug gewinnen, gibt aber auf und zieht danach doch noch
        for (int i = 0; i < 40; i++) {
            Wette w = wette(WettArt.TTT, 50, true);
            w.empfangen(angenommen(w), "", false, T0 + 5000);
            w.verlauf = WettSpiel.mit(w.verlauf, w.geheim);
            boolean neleBeginnt = w.spiel().amZug() == WettSpiel.GAST;
            w.verlauf = WettSpiel.mit(w.verlauf, neleBeginnt ? new int[] {0, 3, 1, 4} : new int[] {8, 0, 3, 1, 4});
            assertEquals(WettSpiel.GAST, w.spiel().amZug());
            w.empfangen(w.verlauf, "G", false, T0 + 9000);
            assertEquals(Stand.GEWONNEN, w.stand());
            Wette.Folge f = w.empfangen(WettSpiel.mit(w.verlauf, 2), "G", false, T0 + 10_000);
            assertFalse(f.neu());
            assertEquals(Stand.GEWONNEN, w.stand());
        }
    }

    @Test
    void aufgelosteWetteZaehltNurKurzNoch() {
        Wette w = wette(WettArt.MUENZE, 50, false); // ich bin Gast, Nele deckt nicht auf
        int[] neles = w.geheim;
        w.verlauf = angenommen(w);
        w.meine = "X";
        w.zuUm = T0 + 200_000;
        assertEquals(Stand.GEPLATZT, w.stand());
        assertFalse(w.offen());
        assertFalse(w.ichSchulde());
        List<Integer> auf = WettSpiel.mit(w.verlauf, neles);
        assertFalse(w.empfangen(auf, "", false, T0 + 200_000 + 11 * 60_000).neu());
        assertEquals(Stand.GEPLATZT, w.stand());
        assertFalse(w.empfangen(auf, "", true, T0 + 200_000 + 60_000).neu(), "inzwischen läuft schon die nächste Geldwette");
        assertTrue(w.empfangen(auf, "", false, T0 + 200_000 + 60_000).neu());
        assertTrue(w.fertig());
        assertEquals("", w.meine);
    }

    @Test
    void zuSpaeteAnnahmeEndetOhnePingpong() {
        Wette gast = wette(WettArt.MUENZE, 50, false);
        List<Integer> angebot = gast.verlauf;
        gast.verlauf = angenommen(gast);
        Wette.Folge f = gast.empfangen(angebot, "L", false, T0 + 60_000);
        assertTrue(f.neu());
        assertFalse(f.antworten(), "sonst schicken sich beide endlos ihren Stand");
        assertEquals(Stand.GEPLATZT, gast.stand());
        assertFalse(gast.empfangen(angebot, "L", false, T0 + 61_000).antworten());
    }

    @Test
    void gleichzeitigAufgegebenUndGezogen() {
        Wette w = wette(WettArt.TTT, 0, true);
        w.empfangen(angenommen(w), "", false, T0 + 5000);
        w.verlauf = WettSpiel.mit(w.verlauf, w.geheim);
        if (w.spiel().amZug() == WettSpiel.GASTGEBER) {
            w.verlauf = WettSpiel.mit(w.verlauf, 4);
        }
        List<Integer> zug = WettSpiel.mit(w.verlauf, 0);
        w.meine = "G";
        assertEquals(Stand.VERLOREN, w.stand());
        assertTrue(w.empfangen(zug, "", false, T0 + 9000).neu(), "beide Handys sollen denselben Verlauf haben");
        assertEquals(Stand.VERLOREN, w.stand());
    }
}
