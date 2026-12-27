package de.ja45.handy.erweiterung.werkzeuge.karte;

import de.ja45.handy.erweiterung.ui.Rechtecke;
import de.ja45.handy.mod.ui.Zeichner;

/** Zeichnet gedrehte Pfeile (0° = nach oben, positiv = im Uhrzeigersinn), Zeile für Zeile in der Auflösung des Bildschirms. */
public final class Pfeil {
    private Pfeil() {
    }

    /** Pfeil mit Schaft: Richtung zu einem Ziel. */
    public static void zeichnen(Zeichner z, float cx, float cy, float groesse, float grad, int farbe) {
        double px = beginnen(z, cx, cy, grad);
        int h = Math.max(6, (int) Math.round(groesse * px));
        int spitze = Math.round(h * 0.6f);
        Rechtecke r = new Rechtecke(z.g, h);
        for (int i = 0; i < h; i++) {
            float halb = i < spitze ? h * 0.46f * (i + 1) / spitze : h * 0.15f;
            zeile(r, i - h / 2, 0, halb, farbe);
        }
        r.zeichnen();
        z.g.pose().popMatrix();
    }

    /** Pfeilspitze mit Kerbe und Rand: der Spieler auf der Karte. Auch schräg sieht man, wohin er zeigt. */
    public static void spieler(Zeichner z, float cx, float cy, float groesse, float grad, int farbe, int rand) {
        double px = beginnen(z, cx, cy, grad);
        int h = Math.max(8, (int) Math.round(groesse * px));
        int dick = Math.max(1, (int) Math.round(px * 0.9));
        Rechtecke r = new Rechtecke(z.g, 4 * h);
        kerbe(r, h + 3 * dick, -(h + 3 * dick) / 2 - dick / 2, rand);
        kerbe(r, h, -h / 2, farbe);
        r.zeichnen();
        z.g.pose().popMatrix();
    }

    private static void kerbe(Rechtecke r, int h, int oben, int farbe) {
        for (int i = 0; i < h; i++) {
            float t = (i + 1f) / h;
            float innen = t < 0.7f ? 0 : (t - 0.7f) / 0.3f * h * 0.4f;
            zeile(r, oben + i, innen, h * 0.4f * t, farbe);
        }
    }

    /** Eine Zeile links und rechts der Mitte, von {@code innen} bis {@code aussen}. */
    private static void zeile(Rechtecke r, int y, float innen, float aussen, int farbe) {
        int a = Math.max(1, Math.round(aussen));
        int i = Math.min(a, Math.round(innen));
        if (i == 0) {
            r.dazu(-a, y, a, y + 1, farbe);
        } else {
            r.dazu(-a, y, -i, y + 1, farbe);
            r.dazu(i, y, a, y + 1, farbe);
        }
    }

    private static double beginnen(Zeichner z, float cx, float cy, float grad) {
        double px = z.nativ();
        z.g.pose().pushMatrix();
        z.g.pose().translate(cx, cy);
        z.g.pose().rotate((float) Math.toRadians(grad));
        z.g.pose().scale((float) (1 / px), (float) (1 / px));
        return px;
    }
}
