package de.ja45.handy.erweiterung.ui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import de.ja45.handy.mod.Grafik;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix3x2f;

/**
 * Viele farbige Rechtecke als ein einziges Element der Oberfläche.
 *
 * <p>Minecraft vergleicht jedes neue Element mit allen, die schon da sind. Runde Flächen bestehen aus einer Zeile pro Pixel;
 * als einzelne {@code fill}-Aufrufe waren das je nach Auflösung Tausende Elemente pro Bild, und das Handy bremste das Spiel.
 * Zusammengefasst sieht es genauso aus, zählt aber nur einmal.
 *
 * <p>Lage und Zuschnitt gelten wie beim Anlegen; die Rechtecke werden in der Reihenfolge des Hinzufügens gemalt.
 */
public final class Rechtecke extends Grafik.Element {
    private static final int FELDER = 5; // x0, y0, x1, y1, farbe
    /** Rechenfehler der Gleitkommazahlen sollen keinen zusätzlichen Streifen belegen. */
    private static final float RUNDUNG = 0.001f;

    private final GuiGraphicsExtractor g;
    private final Matrix3x2f lage;
    private final ScreenRectangle schere;
    private int[] werte;
    private int laenge;
    private int minX = Integer.MAX_VALUE;
    private int minY = Integer.MAX_VALUE;
    private int maxX = Integer.MIN_VALUE;
    private int maxY = Integer.MIN_VALUE;
    private ScreenRectangle grenzen;

    /** @param anzahl ungefähr so viele Rechtecke kommen hinein */
    public Rechtecke(GuiGraphicsExtractor g, int anzahl) {
        this.g = g;
        this.lage = new Matrix3x2f(g.pose());
        this.schere = g.scissorStack.peek();
        this.werte = new int[Math.max(1, anzahl) * FELDER];
    }

    /** Rechteck von (x0, y0) bis ausschließlich (x1, y1); leere werden weggelassen. */
    public void dazu(int x0, int y0, int x1, int y1, int farbe) {
        if (x0 >= x1 || y0 >= y1) {
            return;
        }
        if (laenge + FELDER > werte.length) {
            werte = Arrays.copyOf(werte, werte.length * 2);
        }
        werte[laenge++] = x0;
        werte[laenge++] = y0;
        werte[laenge++] = x1;
        werte[laenge++] = y1;
        werte[laenge++] = farbe;
        minX = Math.min(minX, x0);
        minY = Math.min(minY, y0);
        maxX = Math.max(maxX, x1);
        maxY = Math.max(maxY, y1);
    }

    /** Abgerundete Fläche in Pixeln; {@code r} höchstens die halbe Breite und Höhe (siehe {@link RundeEcken#radius}). */
    public void rund(int x, int y, int b, int h, int r, int farbe) {
        dazu(x, y + r, x + b, y + h - r, farbe);
        for (int i = 0; i < r; ) {
            int e = RundeEcken.einzug(r, i);
            int bis = i + 1;
            while (bis < r && RundeEcken.einzug(r, bis) == e) {
                bis++; // gleich weit eingerückte Zeilen in einem Stück
            }
            dazu(x + e, y + i, x + b - e, y + bis, farbe);
            dazu(x + e, y + h - bis, x + b - e, y + h - i, farbe);
            i = bis;
        }
    }

    /** Wie {@link #rund}, aber mit einem Farbverlauf von oben nach unten. */
    public void rundVerlauf(int x, int y, int b, int h, int r, int oben, int unten) {
        for (int i = 0; i < h; i++) {
            int e = i < r ? RundeEcken.einzug(r, i) : i >= h - r ? RundeEcken.einzug(r, h - 1 - i) : 0;
            dazu(x + e, y + i, x + b - e, y + i + 1, Bausteine.mischen(oben, unten, i / (float) h));
        }
    }

    /** Fertig: auf den Bildschirm damit. */
    public void zeichnen() {
        if (laenge == 0) {
            return;
        }
        ScreenRectangle alles = umriss();
        grenzen = schere == null ? alles : schere.intersection(alles);
        g.guiRenderState.addGuiElement(this);
    }

    /**
     * Auf dem Bildschirm belegte Fläche, nach außen gerundet: Fehlt am Rand ein Streifen, kann Minecraft ein Element, das nur
     * dort überlappt, auf die falsche Ebene legen.
     */
    private ScreenRectangle umriss() {
        float links = Float.MAX_VALUE;
        float oben = Float.MAX_VALUE;
        float rechts = -Float.MAX_VALUE;
        float unten = -Float.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            float x = (i & 1) == 0 ? minX : maxX;
            float y = (i & 2) == 0 ? minY : maxY;
            float sx = lage.m00 * x + lage.m10 * y + lage.m20;
            float sy = lage.m01 * x + lage.m11 * y + lage.m21;
            links = Math.min(links, sx);
            oben = Math.min(oben, sy);
            rechts = Math.max(rechts, sx);
            unten = Math.max(unten, sy);
        }
        int x0 = (int) Math.floor(links + RUNDUNG);
        int y0 = (int) Math.floor(oben + RUNDUNG);
        return new ScreenRectangle(x0, y0, Math.max(1, (int) Math.ceil(rechts - RUNDUNG) - x0), Math.max(1, (int) Math.ceil(unten - RUNDUNG) - y0));
    }

    @Override
    public void buildVertices(VertexConsumer v) {
        for (int i = 0; i < laenge; i += FELDER) {
            int x0 = werte[i];
            int y0 = werte[i + 1];
            int x1 = werte[i + 2];
            int y1 = werte[i + 3];
            int farbe = werte[i + 4];
            v.addVertexWith2DPose(lage, x0, y0).setColor(farbe);
            v.addVertexWith2DPose(lage, x0, y1).setColor(farbe);
            v.addVertexWith2DPose(lage, x1, y1).setColor(farbe);
            v.addVertexWith2DPose(lage, x1, y0).setColor(farbe);
        }
    }

    @Override
    protected Art art() {
        return Art.FARBE;
    }

    @Override
    public TextureSetup textureSetup() {
        return TextureSetup.noTexture();
    }

    @Override
    public ScreenRectangle scissorArea() {
        return schere;
    }

    @Override
    public ScreenRectangle bounds() {
        return grenzen;
    }
}
