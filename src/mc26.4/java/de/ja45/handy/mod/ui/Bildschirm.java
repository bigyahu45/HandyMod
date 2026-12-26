package de.ja45.handy.mod.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Grundlage der eigenen Bildschirme; gleicht unterschiedliche Zeichenmethoden der Minecraft-Versionen aus. Diese Fassung: 26.4. */
public abstract class Bildschirm extends Screen {
    protected Bildschirm(Component titel) {
        super(titel);
    }

    /** Hintergrund; ohne eigene Fassung bleibt das Spiel dahinter unverändert zu sehen. */
    protected void hintergrund(GuiGraphicsExtractor g) {
    }

    /** Inhalt; mx/my ist die Maus. */
    protected void inhalt(GuiGraphicsExtractor g, int mx, int my) {
    }

    @Override
    public final void extractBackground(GuiGraphicsExtractor g) {
        hintergrund(g);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        inhalt(g, g.mouseX(), g.mouseY());
    }
}
