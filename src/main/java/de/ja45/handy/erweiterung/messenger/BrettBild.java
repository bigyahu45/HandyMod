package de.ja45.handy.erweiterung.messenger;

import de.ja45.handy.erweiterung.messenger.spiel.BrettSpiel;
import de.ja45.handy.mod.ui.Farben;
import de.ja45.handy.mod.ui.Zeichner;
import java.util.function.IntConsumer;

/** Zeichnet das Brett von Vier gewinnt und Tic-Tac-Toe, für die Spiele im Chat und für die Spielhalle. */
public final class BrettBild {
    private static final int ROT = 0xFFFF453A;
    private static final int GELB = 0xFFFFD60A;
    private static final long FALLEN_MS = 350;
    private int gesehen = -1;
    private long letzterZug;

    /**
     * @param ichBin Nummer auf dem Brett, 1 fängt an
     * @param dran   Darf gerade gezogen werden?
     * @param zug    bekommt die Spalte (Vier gewinnt) oder das Feld (Tic-Tac-Toe)
     * @return Unterkante des Bretts
     */
    public int zeichnen(Zeichner z, BrettSpiel b, int ichBin, int x, int y, int w, boolean dran, IntConsumer zug) {
        if (gesehen != b.zuege().size()) {
            letzterZug = gesehen < 0 ? 0 : System.currentTimeMillis(); // beim Öffnen nichts fallen lassen
            gesehen = b.zuege().size();
        }
        return b.art() == BrettSpiel.Art.VIER ? vier(z, b, ichBin, x, y, w, dran, zug) : ttt(z, b, x, y, w, dran, zug);
    }

    /** Farbe der Steine bei Vier gewinnt. */
    public static int farbe(int spieler) {
        return spieler == 1 ? ROT : GELB;
    }

    /** Womit dieser Spieler spielt: Stein oder Kreuz und Kreis. */
    public static void stein(Zeichner z, BrettSpiel.Art art, float cx, float cy, int nr) {
        if (art == BrettSpiel.Art.VIER) {
            z.kreis(cx, cy, 5f, farbe(nr));
        } else {
            zeichen(z, cx, cy, 5, nr);
        }
    }

    // ------------------------------------------------------------------ Vier gewinnt

    private int vier(Zeichner z, BrettSpiel b, int ichBin, int x, int y, int w, boolean dran, IntConsumer zug) {
        int sp = b.art().spalten;
        int zl = b.art().zeilen;
        float g = w / (float) sp;
        int h = Math.round(g * zl);
        // Vorschau über dem Brett: hier fällt der Stein
        int ueber = -1;
        if (dran && z.ueber(x, y, w, h + 12)) {
            ueber = Math.min(sp - 1, (int) ((z.mausX - x) / g));
        }
        if (ueber >= 0 && b.ziel(ueber) >= 0) {
            z.kreis(x + (ueber + 0.5f) * g, y + 5, 4f, farbe(ichBin));
        }
        y += 12;
        z.rund(x - 2, y - 2, w + 4, h + 4, 8f, 0xFF1B4FBF);
        float fall = letzterZug == 0 ? 1f : Math.min(1f, (System.currentTimeMillis() - letzterZug) / (float) FALLEN_MS);
        for (int r = 0; r < zl; r++) {
            for (int s = 0; s < sp; s++) {
                float cx = x + (s + 0.5f) * g;
                float cy = y + (r + 0.5f) * g;
                z.kreis(cx, cy, g * 0.4f, s == ueber ? 0xFF16307A : 0xFF0E2458);
                int k = r * sp + s;
                int wer = b.feld(r, s);
                if (wer != 0 && !(k == b.letztes() && fall < 1f)) {
                    z.kreis(cx, cy, g * 0.4f, farbe(wer));
                    z.kreis(cx, cy, g * 0.29f, wer == 1 ? 0xFFD93027 : 0xFFE0B800);
                }
            }
        }
        if (fall < 1f && b.letztes() >= 0) {
            int s = b.letztes() % sp;
            float ziel = y + (b.letztes() / sp + 0.5f) * g;
            float von = y - 2;
            int wer = b.feld(b.letztes() / sp, s);
            z.kreis(x + (s + 0.5f) * g, von + (ziel - von) * fall * fall, g * 0.4f, farbe(wer));
        }
        boolean blink = System.currentTimeMillis() / 350 % 2 == 0;
        for (int k : b.linie()) {
            if (blink) {
                z.kreis(x + (k % sp + 0.5f) * g, y + (k / sp + 0.5f) * g, g * 0.16f, Farben.WEISS);
            }
        }
        if (dran) {
            for (int s = 0; s < sp; s++) {
                int spalte = s;
                z.klickbar(Math.round(x + s * g), y - 12, Math.round(g), h + 12, () -> zug.accept(spalte));
            }
        }
        return y + h;
    }

    // ------------------------------------------------------------------ Tic-Tac-Toe

    private static int ttt(Zeichner z, BrettSpiel b, int x, int y, int w, boolean dran, IntConsumer zug) {
        int g = Math.min(w, 132) / 3;
        int x0 = x + (w - 3 * g) / 2;
        for (int i = 0; i < 9; i++) {
            int fx = x0 + i % 3 * g;
            int fy = y + i / 3 * g;
            boolean ueber = dran && b.ziel(i) >= 0 && z.ueber(fx, fy, g, g);
            boolean gewinn = false;
            for (int k : b.linie()) {
                gewinn |= k == i;
            }
            z.rund(fx + 2, fy + 2, g - 4, g - 4, 7f, gewinn ? 0xFF1F5A33 : ueber ? Farben.FLAECHE_HELL : Farben.FLAECHE);
            int wer = b.feld(i / 3, i % 3);
            if (wer != 0) {
                zeichen(z, fx + g / 2f, fy + g / 2f, g * 0.27f, wer);
            }
            if (dran && wer == 0) {
                int feld = i;
                z.klickbar(fx, fy, g, g, () -> zug.accept(feld));
            }
        }
        return y + 3 * g;
    }

    /** Kreuz (Spieler 1) oder Kreis (Spieler 2). */
    public static void zeichen(Zeichner z, float cx, float cy, float r, int wer) {
        float d = Math.max(1f, r * 0.24f);
        if (wer == 1) {
            for (float t = -r; t <= r; t += 0.6f) {
                z.kreis(cx + t, cy + t, d, ROT);
                z.kreis(cx + t, cy - t, d, ROT);
            }
        } else {
            for (int i = 0; i < 40; i++) {
                double w = Math.PI * 2 * i / 40;
                z.kreis(cx + (float) Math.cos(w) * r, cy + (float) Math.sin(w) * r, d, GELB);
            }
        }
    }
}
