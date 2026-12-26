package de.ja45.handy.erweiterung.spiele;

/**
 * Uhr eines Spiels: läuft nur, solange das Spiel wirklich zu sehen ist. Steckt das Handy weg, ist eine andere App offen oder
 * zeigt die App-Übersicht nur die Vorschau, bleibt sie stehen.
 */
public final class SpielUhr {
    /** So lange darf zwischen zwei Bildern Pause sein, bevor das Spiel als weggelegt gilt. */
    static final long LUECKE_MS = 500;
    private long letztes;
    private long weg;

    /** Bei jedem Bild aufrufen. {@code vorn}: Das Spiel ist die offene Seite, nicht nur eine Vorschau. */
    public long bild(boolean vorn) {
        return bild(vorn, System.currentTimeMillis());
    }

    long bild(boolean vorn, long jetzt) {
        if (letztes != 0 && (!vorn || jetzt - letztes > LUECKE_MS)) {
            weg += jetzt - letztes;
        }
        letztes = jetzt;
        return jetzt - weg;
    }

    /** Spielzeit in Millisekunden, wie beim letzten Bild (davor die echte Uhrzeit). */
    public long zeit() {
        return letztes == 0 ? System.currentTimeMillis() : letztes - weg;
    }
}
