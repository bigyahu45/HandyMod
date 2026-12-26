package de.ja45.handy.erweiterung.visuals.welt;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

/** Meldet die Welt-Effekte bei Fabric an. Diese Fassung: Minecraft 26.4 und 26.4.1. */
public final class WeltEreignisse {
    private WeltEreignisse() {
    }

    public static void registrieren() {
        LevelRenderEvents.COLLECT_SUBMITS.register(ctx -> Effekte3D.zeichnen(ctx.poseStack(), ctx.submitNodeCollector()));
        LevelRenderEvents.BEFORE_BLOCK_OUTLINE.register((ctx, zustand) -> Effekte3D.blockrahmen(ctx.poseStack(), ctx.submitNodeCollector(), zustand));
    }
}
