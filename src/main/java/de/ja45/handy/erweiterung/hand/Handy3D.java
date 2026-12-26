package de.ja45.handy.erweiterung.hand;

import com.mojang.blaze3d.platform.Lighting;
import de.ja45.handy.mod.Grafik;
import de.ja45.handy.mod.HandyMod;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.ja45.handy.erweiterung.mixin.GameRendererZugriff;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.WindowRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Matrix3x2f;

/**
 * Zeichnet das flache Handy zuerst in ein eigenes Bild (mit einem zweiten GUI-Renderer) und zeigt dieses
 * Bild danach mit echter Perspektive auf dem Bildschirm. So bleibt der Inhalt sauber zugeschnitten, egal wie
 * schräg das Handy liegt.
 */
public final class Handy3D {
    /** Abstand zum Rand im eigenen Bild (GUI-Einheiten). */
    public static final int RAND = 2;

    private static GuiRenderState zustand;
    private static GuiRenderer renderer;
    private static TextureTarget ziel;
    private static boolean zeichnet;
    private static GuiGraphicsExtractor leinwand;
    /** Bildpunkte der Leinwand pro Bildpunkt auf dem Monitor. */
    private static int fein = 1;
    private static int skala = 1;
    /** Ab dieser Höhe auf dem Monitor (Bildpunkte) ist das Handy auch einfach gezeichnet fein genug. */
    private static final int GROSS_GENUG = 1500;

    private Handy3D() {
    }

    /** Vom Mixin gefragt: soll dieser GUI-Renderer in das Handy-Bild zeichnen? */
    public static RenderTarget aktivesZiel(GuiRenderer r) {
        return zeichnet && r == renderer ? ziel : null;
    }

    /** So viel feiner als der Monitor wird mit {@code g} gezeichnet: 1 überall außer auf der Leinwand des Handys. */
    public static int feinheit(GuiGraphicsExtractor g) {
        return g == leinwand ? fein : 1;
    }

    /** Ein leeres GuiGraphicsExtractor, das ins Handy-Bild zeichnet; darauf passt ein Handy von {@code b} mal {@code h}. */
    public static GuiGraphicsExtractor leinwand(float hb, float hh) {
        Minecraft mc = Minecraft.getInstance();
        if (zustand == null) {
            zustand = new GuiRenderState();
            renderer = new GuiRenderer(zustand, mc.gameRenderer.featureRenderDispatcher(), List.of());
        }
        int monitor = Math.max(1, mc.getWindow().getGuiScale());
        fein = HandyMod.einstellungen().feinesBild && hh * monitor < GROSS_GENUG ? 2 : 1;
        skala = monitor * fein;
        int b = (int) Math.ceil(hb + 2 * RAND) * skala;
        int h = (int) Math.ceil(hh + 2 * RAND) * skala;
        if (ziel == null) {
            ziel = Grafik.ziel("HandyMod 3D", b, h, true);
        } else if (ziel.width != b || ziel.height != h) {
            ziel.resize(b, h);
        }
        // brach das letzte Bild mittendrin ab, liegen noch Teile davon da und würden sich mit jedem Bild weiter ansammeln
        zustand.reset();
        return leinwand = new GuiGraphicsExtractor(mc, zustand, -1, -1);
    }

    /** Was auf der Leinwand liegt, jetzt ins Handy-Bild zeichnen. */
    public static void ausfuehren() {
        Minecraft mc = Minecraft.getInstance();
        GameRendererZugriff spiel = (GameRendererZugriff) mc.gameRenderer;
        // Tiefe läuft seit 26.x andersherum: 0 ist ganz hinten
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(ziel.getColorTexture(), GuiRenderer.CLEAR_COLOR, ziel.getDepthTexture(), 0.0);
        // Licht und Nebel wie bei der normalen Oberfläche, sonst sind Items im Handy dunkel
        RenderSystem.setShaderFog(spiel.handyErweiterung$nebel().getBuffer(FogRenderer.FogMode.NONE));
        mc.gameRenderer.lighting().setupFor(Lighting.Entry.ITEMS_3D);
        spiel.handyErweiterung$setOberflaechenLicht(true);
        zeichnet = true;
        // Der GUI-Renderer nimmt Größe und Skalierung vom Fenster; für die Leinwand gelten ihre eigenen
        WindowRenderState fenster = mc.gameRenderer.gameRenderState().windowRenderState;
        int fb = fenster.width;
        int fh = fenster.height;
        int fs = fenster.guiScale;
        fenster.width = ziel.width;
        fenster.height = ziel.height;
        fenster.guiScale = skala;
        try {
            renderer.render();
            renderer.endFrame();
        } finally {
            zeichnet = false;
            leinwand = null;
            fenster.width = fb;
            fenster.height = fh;
            fenster.guiScale = fs;
            spiel.handyErweiterung$setOberflaechenLicht(false);
        }
    }

    static boolean bereit() {
        return ziel != null;
    }

    /** Das Handy-Bild (für das Handy in der Hand der Figur); gehört weiter {@link Handy3D}. */
    static com.mojang.blaze3d.pipeline.RenderTarget bild() {
        return ziel;
    }

    // ------------------------------------------------------------------ auf den Bildschirm bringen

    /** Vierecke mit Textur (Bildschirm) oder Farbe (Gehäuse), in der angegebenen Reihenfolge. */
    public static final class Flaeche extends Grafik.Element {
        private final boolean textur;
        private final TextureSetup eigeneTextur;
        private final List<float[]> ecken = new ArrayList<>(); // je 4 Ecken: x, y, u, v, farbe
        private float minX = Float.MAX_VALUE;
        private float minY = Float.MAX_VALUE;
        private float maxX = -Float.MAX_VALUE;
        private float maxY = -Float.MAX_VALUE;

        public Flaeche(boolean textur) {
            this.textur = textur;
            this.eigeneTextur = null;
        }

        /** Vierecke mit einer beliebigen Textur (z. B. dem Skin), normale Transparenz. */
        public Flaeche(TextureSetup textur) {
            this.textur = true;
            this.eigeneTextur = textur;
        }

        public void viereck(float[] a, float[] b, float[] c, float[] d) {
            // GUI-Vierecke werden je nach Umlaufsinn weggelassen – deshalb immer gleich herum ausrichten
            float flaeche = (a[0] * b[1] - b[0] * a[1]) + (b[0] * c[1] - c[0] * b[1]) + (c[0] * d[1] - d[0] * c[1]) + (d[0] * a[1] - a[0] * d[1]);
            if (flaeche > 0) {
                float[] t = b;
                b = d;
                d = t;
            }
            for (float[] p : new float[][] {a, b, c, d}) {
                ecken.add(p);
                minX = Math.min(minX, p[0]);
                minY = Math.min(minY, p[1]);
                maxX = Math.max(maxX, p[0]);
                maxY = Math.max(maxY, p[1]);
            }
        }

        public boolean leer() {
            return ecken.isEmpty();
        }

        @Override
        public void buildVertices(VertexConsumer v) {
            Matrix3x2f einheit = new Matrix3x2f();
            for (float[] p : ecken) {
                VertexConsumer c = v.addVertexWith2DPose(einheit, p[0], p[1]);
                if (textur) {
                    c.setUv(p[2], p[3]);
                }
                c.setColor((int) p[4]);
            }
        }

        @Override
        protected Art art() {
            if (eigeneTextur != null) {
                return Art.TEXTUR;
            }
            return textur ? Art.TEXTUR_FERTIG : Art.FARBE;
        }

        @Override
        public TextureSetup textureSetup() {
            if (eigeneTextur != null) {
                return eigeneTextur;
            }
            return textur ? TextureSetup.singleTexture(ziel.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR))
                    : TextureSetup.noTexture();
        }

        @Override
        public ScreenRectangle scissorArea() {
            return null;
        }

        @Override
        public ScreenRectangle bounds() {
            int x0 = (int) Math.floor(minX);
            int y0 = (int) Math.floor(minY);
            return new ScreenRectangle(x0, y0, (int) Math.ceil(maxX) - x0, (int) Math.ceil(maxY) - y0);
        }
    }

    /** Texturkoordinaten des Handy-Bildes für einen Punkt (gx, gy) in GUI-Einheiten der Leinwand. */
    public static float[] uv(float gx, float gy) {
        return new float[] {gx * skala / ziel.width, 1f - gy * skala / ziel.height};
    }
}
