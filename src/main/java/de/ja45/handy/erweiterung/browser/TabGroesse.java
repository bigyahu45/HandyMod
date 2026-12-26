package de.ja45.handy.erweiterung.browser;

/**
 * Entscheidet, wann ein Tab eine neue Größe bekommt. Ändert sie sich laufend (Mausrad, Fenster wird gezogen), erst danach:
 * Jede neue Größe lässt Chromium die ganze Seite neu zeichnen.
 */
public final class TabGroesse {
    private static final long RUHE_MS = 180;
    private int breite;
    private int hoehe;
    private float skala;
    private long seit;

    /** Ein neuer Tab hat diese Größe schon. */
    public void gesetzt(int b, int h, float s) {
        breite = b;
        hoehe = h;
        skala = s;
        seit = 0;
    }

    /** Jedes Bild aufrufen, solange der Tab zu sehen ist. */
    public void wuenschen(Browser.Tab tab, int b, int h, float s) {
        long jetzt = System.currentTimeMillis();
        if (b != breite || h != hoehe || s != skala) {
            boolean ruhig = jetzt - seit > 500;
            breite = b;
            hoehe = h;
            skala = s;
            seit = jetzt;
            if (!ruhig) {
                return;
            }
        } else if (jetzt - seit < RUHE_MS) {
            return;
        }
        Browser.tabGroesse(tab, b, h, s);
    }
}
