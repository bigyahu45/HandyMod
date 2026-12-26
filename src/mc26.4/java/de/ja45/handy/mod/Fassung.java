package de.ja45.handy.mod;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Kleine Unterschiede zwischen den Minecraft-Versionen: HUD, Bildschirme, Töne, Tasten, Bilder auslesen. Diese Fassung: 26.4. */
public final class Fassung {
    private Fassung() {
    }

    /** Zeichnet etwas ins HUD. */
    @FunctionalInterface
    public interface HudMaler {
        void zeichnen(GuiGraphicsExtractor g);
    }

    /** Zeichnet statt eines Minecraft-Elements; {@code original} zeichnet dieses. */
    @FunctionalInterface
    public interface HudErsatz {
        void zeichnen(GuiGraphicsExtractor g, Runnable original);
    }

    /** Zeichnet über einem Bildschirm; mx/my ist die Maus. */
    @FunctionalInterface
    public interface BildschirmMaler {
        void zeichnen(Screen s, GuiGraphicsExtractor g, int mx, int my);
    }

    /** Neues HUD-Element ganz oben. */
    public static void hudOben(Identifier id, HudMaler m) {
        HudElementRegistry.addLast(id, m::zeichnen);
    }

    /** Neues HUD-Element direkt unter {@code vor}. */
    public static void hudVor(Identifier vor, Identifier id, HudMaler m) {
        HudElementRegistry.attachElementBefore(vor, id, m::zeichnen);
    }

    /** Neues HUD-Element direkt über {@code nach}. */
    public static void hudNach(Identifier nach, Identifier id, HudMaler m) {
        HudElementRegistry.attachElementAfter(nach, id, m::zeichnen);
    }

    /** Ersetzt ein Minecraft-Element im HUD. */
    public static void hudErsetzen(Identifier id, HudErsatz e) {
        HudElementRegistry.replaceElement(id, alt -> new HudElement() {
            @Override
            public void update(DeltaTracker zeit) {
                alt.update(zeit);
            }

            @Override
            public void extractRenderState(GuiGraphicsExtractor g) {
                e.zeichnen(g, () -> alt.extractRenderState(g));
            }
        });
    }

    /** Nach dem Zeichnen von {@code screen}. */
    public static void nachBildschirm(Screen screen, BildschirmMaler m) {
        ScreenEvents.afterExtract(screen).register((s, g) -> m.zeichnen(s, g, g.mouseX(), g.mouseY()));
    }

    /** Ton der Oberfläche. */
    public static SoundInstance klang(SoundEvent ton, float hoehe, float laut) {
        return SimpleSoundInstance.forUI(Holder.direct(ton), hoehe, laut);
    }

    /** Hat der Server diesen Befehl für den Spieler freigegeben? {@code wort} ohne Schrägstrich. */
    public static boolean befehlBekannt(net.minecraft.client.multiplayer.ClientPacketListener c, String wort) {
        return !c.commandSuggestions().parse(wort, c.getSuggestionsProvider()).parseResults().getContext().getNodes().isEmpty();
    }

    /** Tastendruck mit SDL-Tastencode und Zusatztasten. */
    public static KeyEvent tastendruck(int taste, int mods) {
        return new KeyEvent(taste, 0, mods, false);
    }

    /**
     * Liest einen Ausschnitt von {@code bild} in {@code puffer}; {@code fertig} läuft im Spiel-Thread, sobald die Grafikkarte
     * damit durch ist.
     */
    public static void auslesen(GpuTexture bild, GpuBuffer puffer, int x, int y, int b, int h, Runnable fertig) {
        RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(bild, puffer, 0L, 0, x, y, b, h);
        RenderSystem.queueFencedTask(fertig);
    }
}
