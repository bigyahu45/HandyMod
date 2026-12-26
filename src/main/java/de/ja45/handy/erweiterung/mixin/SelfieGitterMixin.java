package de.ja45.handy.erweiterung.mixin;

import de.ja45.handy.erweiterung.kamera.KameraLive;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Die Selfie-Kamera steht gut einen Block vor dem Spieler. Liegt dazwischen eine Chunkgrenze, würde Minecraft sein
 * Chunkgitter für jedes Kamerabild hin- und herschieben und dabei Chunks am Rand jedes Mal neu bauen. Für das Selfie
 * bleibt das Gitter deshalb beim Spieler. Mit Sodium gibt es diese Stelle so nicht, darum {@code require = 0}.
 */
@Mixin(ViewArea.class)
public abstract class SelfieGitterMixin {
    @Inject(method = "repositionCamera", at = @At("HEAD"), cancellable = true, require = 0)
    private void handyErweiterung$gitterBleibt(SectionPos mitte, CallbackInfoReturnable<Boolean> cir) {
        if (KameraLive.selfieBild()) {
            cir.setReturnValue(false);
        }
    }
}
