package de.ja45.handy.erweiterung.mixin;

import de.ja45.handy.erweiterung.kamera.KameraLive;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gehört zu {@link SelfieGitterMixin}: Welche Chunks zu sehen sind, rechnet Minecraft nicht für jedes Selfie-Bild neu aus. */
@Mixin(SectionOcclusionGraph.class)
public abstract class SelfieSichtMixin {
    @Inject(method = "invalidateIfNeeded", at = @At("HEAD"), cancellable = true, require = 0)
    private void handyErweiterung$sichtBleibt(CameraRenderState kamera, int fov, CallbackInfo ci) {
        if (KameraLive.selfieBild()) {
            ci.cancel();
        }
    }
}
