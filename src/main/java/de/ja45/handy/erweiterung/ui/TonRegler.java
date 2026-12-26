package de.ja45.handy.erweiterung.ui;

import de.ja45.handy.mod.ui.Farben;
import de.ja45.handy.mod.ui.Zeichner;
import java.util.function.Consumer;

/** Lautsprecher mit Schieberegler, wie ihn YouTube, Twitch und TikTok auf dem Handy benutzen. */
public final class TonRegler {
    private boolean zieht;

    /** Wird der Regler gerade gezogen? */
    public boolean zieht() {
        return zieht;
    }

    /**
     * @param m      Maus in Handy-Koordinaten oder null
     * @param wert   0 bis 1
     * @param setzen bekommt jeden neuen Wert, auch während des Ziehens
     * @param fertig nach dem Loslassen, zum Speichern
     */
    public void zeichnen(Zeichner z, int x, int y, int b, double[] m, float wert, int farbe, Consumer<Float> setzen, Runnable fertig) {
        lautsprecher(z, x, y, wert);
        int sx = x + 21; // so weit weg, dass der Knopf bei 0 das × nicht berührt
        int sb = b - 21;
        if (zieht) {
            if (m == null || !MausTaste.links()) {
                zieht = false;
                fertig.run();
            } else {
                setzen.accept(begrenzt((float) ((m[0] - sx) / sb)));
            }
        }
        z.rund(sx, y + 5, sb, 3, 1.5f, 0xFF4A4A52);
        z.rund(sx, y + 5, Math.max(3, sb * wert), 3, 1.5f, farbe);
        z.kreis(sx + sb * wert, y + 6.5f, 4, Farben.WEISS);
        z.klickbar(sx - 5, y, sb + 10, 13, () -> {
            zieht = true;
            setzen.accept(begrenzt((KlickOrt.x() - sx) / sb));
        });
    }

    public static void lautsprecher(Zeichner z, int x, int y, float wert) {
        z.rund(x, y + 4, 3, 5, 0.5f, Farben.WEISS);
        for (int i = 0; i < 4; i++) {
            z.rund(x + 3 + i, y + 4 - i * 0.8f, 1, 5 + i * 1.6f, 0, Farben.WEISS);
        }
        if (wert <= 0) {
            z.text("×", x + 9, y + 3, 0xFFFF453A);
        } else {
            z.rund(x + 9, y + 4.5f, 1, 4, 0.5f, 0xC0FFFFFF);
            if (wert > 0.5f) {
                z.rund(x + 11, y + 3, 1, 7, 0.5f, 0x90FFFFFF);
            }
        }
    }

    /** Ganz links rastet der Regler auf stumm ein. */
    public static float begrenzt(float v) {
        float w = Math.max(0, Math.min(1, v));
        return w < 0.03f ? 0 : w;
    }
}
