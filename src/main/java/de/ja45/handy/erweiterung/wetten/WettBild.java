package de.ja45.handy.erweiterung.wetten;

import de.ja45.handy.erweiterung.messenger.BrettBild;
import de.ja45.handy.erweiterung.ui.Bausteine;
import de.ja45.handy.mod.ui.Farben;
import de.ja45.handy.mod.ui.Zeichner;

/** Symbole der Spiele und die Bilder beim Auslosen. Der Gastgeber ist immer blau, der Gast gold. */
public final class WettBild {
    static final int BLAU = 0xFF3D8BFF;
    static final int GOLD = 0xFFFFC23D;
    static final String[] SSP = {"Schere", "Stein", "Papier"};
    /** So lange rollt, dreht und fliegt es, bis das Ergebnis steht. */
    static final long DAUER_MS = 2200;

    private WettBild() {
    }

    static int farbe(int spieler) {
        return spieler == WettSpiel.GASTGEBER ? BLAU : GOLD;
    }

    /** Kleines Bild des Spiels, Mitte (cx, cy), etwa 2r groß. */
    public static void symbol(Zeichner z, WettArt art, float cx, float cy, float r) {
        switch (art) {
            case TTT -> {
                float g = r * 0.66f;
                for (int i = 0; i < 9; i++) {
                    z.rund(cx - r + i % 3 * g + 0.4f, cy - r + i / 3 * g + 0.4f, g - 0.8f, g - 0.8f, 1f, i == 0 || i == 4 || i == 8 ? BLAU : i == 2 || i == 3 ? GOLD : 0xFF4A4A52);
                }
            }
            case VIER -> {
                z.rund(cx - r, cy - r, 2 * r, 2 * r, r * 0.3f, 0xFF1B4FBF);
                for (int i = 0; i < 9; i++) {
                    z.kreis(cx + (i % 3 - 1) * r * 0.6f, cy + (i / 3 - 1) * r * 0.6f, r * 0.22f, i == 6 || i == 4 || i == 2 ? BrettBild.farbe(1) : i > 6 ? BrettBild.farbe(2) : 0xFF0E2458);
                }
            }
            case SSP -> hand(z, 0, cx, cy, r);
            case MUENZE -> muenze(z, cx, cy, r, 1, 0);
            case WUERFEL -> wuerfel(z, cx - r * 0.85f, cy - r * 0.85f, r * 1.7f, 5, Farben.WEISS);
            case KARTE -> {
                karte(z, cx - r * 0.95f, cy - r * 0.9f, r * 1.1f, r * 1.6f, -1, BLAU);
                karte(z, cx - r * 0.2f, cy - r * 0.7f, r * 1.1f, r * 1.6f, 12, GOLD);
            }
            case RAD -> rad(z, cx, cy, r, 0);
        }
    }

    /** Münze, {@code breit} von 0 (von der Seite) bis 1 (von vorn). */
    static void muenze(Zeichner z, float cx, float cy, float r, float breit, int seite) {
        float b = Math.max(r * 0.12f, r * breit);
        z.rund(cx - b, cy - r, 2 * b, 2 * r, b, 0xFFB7791F);
        z.rund(cx - b * 0.86f, cy - r * 0.88f, 1.72f * b, 1.76f * r, b, 0xFFFFD25E);
        if (breit > 0.45f) {
            String s = seite == 0 ? "K" : "Z";
            z.textGross(s, Math.round(cx), Math.round(cy - r * 0.55f), r / 7f, 0xFF7A4B0A);
        }
    }

    static void wuerfel(Zeichner z, float x, float y, float g, int augen, int farbe) {
        z.rund(x, y, g, g, g * 0.2f, farbe);
        float r = g * 0.09f;
        float[] p = {0.24f, 0.5f, 0.76f};
        for (int i = 0; i < 9; i++) {
            boolean ecke = i == 0 || i == 8;
            boolean ecke2 = i == 2 || i == 6;
            boolean seite = i == 3 || i == 5;
            if (i == 4 && augen % 2 == 1 || ecke && augen > 1 || ecke2 && augen > 3 || seite && augen == 6) {
                z.kreis(x + p[i % 3] * g, y + p[i / 3] * g, r, 0xFF1C1C1E);
            }
        }
    }

    /** Spielkarte 0 bis 51, −1 zeigt die Rückseite. */
    static void karte(Zeichner z, float x, float y, float b, float h, int karte, int farbe) {
        z.rund(x, y, b, h, b * 0.14f, 0xFFBFBFC6);
        if (karte < 0) {
            z.rund(x + 0.5f, y + 0.5f, b - 1, h - 1, b * 0.13f, farbe);
            z.rund(x + b * 0.14f, y + b * 0.14f, b * 0.72f, h - b * 0.28f, b * 0.08f, 0x40FFFFFF);
            return;
        }
        z.rund(x + 0.5f, y + 0.5f, b - 1, h - 1, b * 0.13f, Farben.WEISS);
        int w = karte % 13;
        String wert = w < 9 ? String.valueOf(w + 2) : new String[] {"B", "D", "K", "A"}[w - 9];
        int art = karte / 13;
        int f = art == 1 || art == 2 ? 0xFFD62F2F : 0xFF1C1C1E;
        if (b < 20) {
            z.textKleinMitte(wert, Math.round(x + b / 2), Math.round(y + h / 2 - 3), 0.8f, f);
            return;
        }
        z.textGross(wert, Math.round(x + b / 2), Math.round(y + h * 0.16f), b / 22f, f);
        farbzeichen(z, art, x + b / 2, y + h * 0.7f, b * 0.17f, f);
    }

    /** Pik, Herz, Karo, Kreuz aus einfachen Formen, damit es ohne Sonderzeichen geht. */
    private static void farbzeichen(Zeichner z, int art, float cx, float cy, float r, int f) {
        int n = Math.max(6, Math.round(r * 2 * (float) z.nativ()));
        for (int i = 0; i < n; i++) {
            float t = (i + 0.5f) / n; // 0 oben, 1 unten
            float halb = switch (art) {
                case 0 -> t < 0.62f ? t / 0.62f : t < 0.72f ? 0.9f : 0.18f;
                case 1 -> t < 0.3f ? 0.8f + t * 0.65f : (1 - t) / 0.7f;
                case 2 -> 1 - Math.abs(2 * t - 1);
                default -> t < 0.42f ? 0.5f * (float) Math.sqrt(Math.max(0, 1 - Math.pow((t - 0.21) / 0.21, 2))) : t < 0.8f ? 0.55f + 0.45f * (float) Math.sqrt(Math.max(0, 1 - Math.pow((t - 0.6) / 0.2, 2))) : 0.2f;
            };
            float h = 2 * r / n;
            if (art == 1 && t < 0.18f) { // die beiden Bögen des Herzens
                float w = 0.45f * (float) Math.sqrt(Math.max(0, 1 - Math.pow((t - 0.18) / 0.18, 2)));
                z.rund(cx - r * (0.47f + w), cy - r + i * h, 2 * r * w, h, 0, f);
                z.rund(cx + r * (0.47f - w), cy - r + i * h, 2 * r * w, h, 0, f);
            } else {
                z.rund(cx - r * halb, cy - r + i * h, 2 * r * halb, h, 0, f);
            }
        }
    }

    /** Ring aus zwölf Lichtern, abwechselnd blau und gold. {@code stelle} leuchtet. */
    static void rad(Zeichner z, float cx, float cy, float r, int stelle) {
        z.kreis(cx, cy, r, 0xFF2C2C31);
        for (int i = 0; i < 12; i++) {
            double w = Math.PI * 2 * i / 12 - Math.PI / 2;
            float x = cx + (float) Math.cos(w) * r * 0.74f;
            float y = cy + (float) Math.sin(w) * r * 0.74f;
            boolean an = i == stelle;
            if (an) {
                z.kreis(x, y, r * 0.24f, Farben.WEISS);
            }
            z.kreis(x, y, r * (an ? 0.18f : 0.15f), an ? farbe(i % 2 + 1) : Bausteine.mischen(farbe(i % 2 + 1), 0xFF2C2C31, 0.45f));
        }
    }

    /** 0 Schere, 1 Stein, 2 Papier. */
    static void hand(Zeichner z, int was, float cx, float cy, float r) {
        switch (was) {
            case 1 -> {
                z.kreis(cx, cy + r * 0.1f, r * 0.78f, 0xFF7C7F87);
                z.kreis(cx - r * 0.2f, cy - r * 0.1f, r * 0.45f, 0xFF999CA5);
            }
            case 2 -> {
                z.rund(cx - r * 0.65f, cy - r * 0.85f, r * 1.3f, r * 1.7f, r * 0.12f, Farben.WEISS);
                for (int i = 0; i < 4; i++) {
                    z.rund(cx - r * 0.42f, cy - r * 0.5f + i * r * 0.34f, r * (i == 3 ? 0.5f : 0.84f), r * 0.1f, 0, 0xFFB9BDC7);
                }
            }
            default -> {
                for (float t = -1; t <= 1; t += 0.08f) { // zwei Klingen über Kreuz, unten die Griffe
                    float y = cy + t * r * 0.8f - r * 0.1f;
                    z.kreis(cx + t * r * 0.45f, y, r * 0.11f, t < 0.15f ? 0xFFDFE3EA : 0xFFE5484D);
                    z.kreis(cx - t * r * 0.45f, y, r * 0.11f, t < 0.15f ? 0xFFC9CEDA : 0xFFE5484D);
                }
                z.kreis(cx - r * 0.52f, cy + r * 0.68f, r * 0.27f, 0xFFE5484D);
                z.kreis(cx + r * 0.52f, cy + r * 0.68f, r * 0.27f, 0xFFE5484D);
            }
        }
    }

    /**
     * Das Auslosen. {@code ms} seit dem Start, ab {@link #DAUER_MS} steht das Ergebnis.
     *
     * @return Unterkante
     */
    static int auslosen(Zeichner z, Wette w, int x, int y, int b, long ms) {
        WettSpiel s = w.spiel();
        int[] v = s.werte();
        if (v.length == 0) {
            return y; // nichts gelost
        }
        boolean steht = ms >= DAUER_MS;
        float t = Math.min(1f, ms / (float) DAUER_MS);
        float weg = 1 - (1 - t) * (1 - t); // schnell los, langsam aus
        float cx = x + b / 2f;
        int ich = w.ichBin();
        switch (s.art()) {
            case MUENZE -> {
                double dreh = weg * 9 * Math.PI + v[0] * Math.PI;
                float hoch = (float) Math.sin(Math.min(1, t) * Math.PI) * 14;
                double c = Math.cos(dreh);
                // Am Ende sind es neun halbe Drehungen plus die geloste Seite: Kosinus -1 ist Kopf, +1 ist Zahl
                muenze(z, cx, y + 44 - hoch, 27, (float) Math.abs(c), c > 0 ? 1 : 0);
                z.textKleinMitte("Kopf: " + name(w, WettSpiel.GASTGEBER) + " · Zahl: " + name(w, WettSpiel.GAST), Math.round(cx), y + 80, 0.8f, Farben.TEXT_GRAU);
                return y + 90;
            }
            case RAD -> {
                int stelle = steht ? v[0] : Math.floorMod(Math.round(weg * (48 + v[0])), 12);
                rad(z, cx, y + 40, 38, stelle);
                z.textKleinMitte("Blau: " + name(w, WettSpiel.GASTGEBER) + " · Gold: " + name(w, WettSpiel.GAST), Math.round(cx), y + 84, 0.8f, Farben.TEXT_GRAU);
                return y + 94;
            }
            case WUERFEL -> {
                for (int k = 0; k < 2; k++) {
                    int wer = k == 0 ? ich : 3 - ich;
                    int ab = wer == WettSpiel.GASTGEBER ? 0 : 2;
                    float mx = x + b * (k == 0 ? 0.25f : 0.75f);
                    for (int i = 0; i < 2; i++) {
                        boolean fest = ms > DAUER_MS * (0.55f + 0.15f * (k * 2 + i));
                        int augen = fest ? v[ab + i] : 1 + (int) ((ms / 70 + i * 3 + k * 5) % 6);
                        wuerfel(z, mx - 29 + i * 30, y + 14 + (fest ? 0 : (ms / 60 + i) % 2 * 2), 27, augen, wer == WettSpiel.GASTGEBER ? 0xFFDCE9FF : 0xFFFFEFC8);
                    }
                    if (steht) {
                        z.textMitte(String.valueOf(v[ab] + v[ab + 1]), Math.round(mx), y + 48, Farben.TEXT);
                    }
                }
                return y + 62;
            }
            case KARTE -> {
                for (int k = 0; k < 2; k++) {
                    int wer = k == 0 ? ich : 3 - ich;
                    float mx = x + b * (k == 0 ? 0.25f : 0.75f);
                    boolean offen = ms > DAUER_MS * (k == 0 ? 0.45f : 0.9f);
                    karte(z, mx - 22, y + 6, 44, 62, offen ? v[wer == WettSpiel.GASTGEBER ? 0 : 1] : -1, farbe(wer));
                }
                return y + 76;
            }
            case SSP -> {
                for (int k = 0; k < 2; k++) {
                    int wer = k == 0 ? ich : 3 - ich;
                    float mx = x + b * (k == 0 ? 0.25f : 0.75f);
                    int was = v[wer == WettSpiel.GASTGEBER ? 0 : 1];
                    z.kreis(mx, y + 34, 29, 0xFF2C2C31);
                    hand(z, steht ? was : (int) (ms / 180 % 3), mx, y + 34 - (steht ? 0 : (float) Math.abs(Math.sin(ms / 180.0 * Math.PI)) * 5), 20);
                    z.textMitte(steht ? SSP[was] : "…", Math.round(mx), y + 68, Farben.TEXT_GRAU);
                }
                return y + 80;
            }
            default -> {
                return y;
            }
        }
    }

    private static String name(Wette w, int spieler) {
        return spieler == w.ichBin() ? "du" : w.mit;
    }
}
