package de.ja45.handy.erweiterung.visuals;

import de.ja45.handy.mod.Fassung;
import de.ja45.handy.erweiterung.visuals.welt.WeltEreignisse;
import de.ja45.handy.erweiterung.visuals.hud.VisualsHud;
import de.ja45.handy.erweiterung.visuals.welt.Effekte3D;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Meldet die Visuals beim Spiel an: Tick, 3D-Effekte, HUD und Ersatz für Fadenkreuz/Hotbar/Scoreboard/Bossleisten. */
public final class VisualsStart {
    private VisualsStart() {
    }

    public static void starten(Path ordner) {
        Visuals.initialisieren(ordner);
        WeltEreignisse.registrieren();
        // unter dem Chat und damit auch unter dem Handy, das später an dieselbe Stelle kommt
        Fassung.hudVor(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("handymod_erweiterung", "visuals_hud"), VisualsHud::zeichnen);
        Fassung.hudErsetzen(VanillaHudElements.CROSSHAIR, (g, alt) -> {
            if (!sicher(() -> VisualsHud.fadenkreuz(g))) {
                alt.run();
            }
        });
        Fassung.hudErsetzen(VanillaHudElements.HOTBAR, (g, alt) -> {
            if (!sicher(() -> VisualsHud.hotbar(g))) {
                alt.run();
            }
        });
        Fassung.hudErsetzen(VanillaHudElements.MOB_EFFECTS, (g, alt) -> {
            Modul m = Visuals.modul("traenke");
            if (!(m.an() && m.schalter("vanilla"))) {
                alt.run();
            }
        });
        Fassung.hudErsetzen(VanillaHudElements.SCOREBOARD, (g, alt) -> versetzt(g, alt, "scoreboard"));
        Fassung.hudErsetzen(VanillaHudElements.BOSS_BAR, (g, alt) -> versetzt(g, alt, "bossleiste"));
    }

    private static boolean sicher(java.util.function.BooleanSupplier s) {
        try {
            return s.getAsBoolean();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Scoreboard/Bossleisten: verschoben (Versatz vom Standardplatz) und skaliert um ihren Ankerpunkt. */
    private static void versetzt(GuiGraphicsExtractor g, Runnable alt, String id) {
        Modul m = Visuals.modul(id);
        if (!m.an()) {
            alt.run();
            return;
        }
        if (id.equals("scoreboard") && m.schalter("aus")) {
            return;
        }
        Visuals.HudPos p = Visuals.hud(id);
        int w = g.guiWidth();
        int h = g.guiHeight();
        float ax = id.equals("scoreboard") ? w : w / 2f;
        float ay = id.equals("scoreboard") ? h / 2f : 0;
        float s = (float) p.skala;
        g.pose().pushMatrix();
        g.pose().translate((float) (p.x * w), (float) (p.y * h));
        g.pose().translate(ax, ay);
        g.pose().scale(s, s);
        g.pose().translate(-ax, -ay);
        alt.run();
        g.pose().popMatrix();
    }

    /** Pro Spieltick. */
    public static void tick() {
        try {
            Kampf.tick();
            Effekte3D.tick();
            Visuals.tick();
        } catch (RuntimeException e) {
            // Visuals dürfen nie das Spiel stören
        }
    }
}
