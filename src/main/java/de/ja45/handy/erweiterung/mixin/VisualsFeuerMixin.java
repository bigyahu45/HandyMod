package de.ja45.handy.erweiterung.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.ja45.handy.erweiterung.visuals.Modul;
import de.ja45.handy.erweiterung.visuals.Visuals;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Visuals „Kein Feuer“: Feuer am Bildschirm tiefer und durchsichtiger. */
@Mixin(ScreenEffectRenderer.class)
public abstract class VisualsFeuerMixin {
    @Inject(method = "submitFire", at = @At("HEAD"))
    private static void handyErweiterung$feuerTiefer(PoseStack pose, SubmitNodeCollector q, TextureAtlasSprite s, CallbackInfo ci) {
        pose.pushPose();
        Modul m = Visuals.modul("keinfeuer");
        if (m.an()) {
            pose.translate(0, -m.f("tiefer"), 0);
        }
    }

    @Inject(method = "submitFire", at = @At("RETURN"))
    private static void handyErweiterung$feuerZurueck(PoseStack pose, SubmitNodeCollector q, TextureAtlasSprite s, CallbackInfo ci) {
        pose.popPose();
    }

    /** Farbe des Feuers: Weiß mit 90 % Deckkraft (0xE5FFFFFF). */
    @ModifyConstant(method = "buildFireQuad", constant = @Constant(intValue = 0xE5FFFFFF))
    private static int handyErweiterung$feuerAlpha(int alt) {
        Modul m = Visuals.modul("keinfeuer");
        return m.an() ? Math.round((alt >>> 24) * m.f("deckkraft")) << 24 | alt & 0xFFFFFF : alt;
    }
}
