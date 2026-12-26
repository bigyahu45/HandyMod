package de.ja45.handy.erweiterung.mixin;

import de.ja45.handy.erweiterung.kamera.KameraLive;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gehört zu {@link SelfieGitterMixin}: Auch die Liste der Chunks, die neu gebaut werden müssen, bleibt beim Spieler. */
@Mixin(SectionUpdateTracker.class)
public abstract class SelfieAbschnitteMixin {
    @Inject(method = "repositionCamera", at = @At("HEAD"), cancellable = true, require = 0)
    private void handyErweiterung$abschnitteBleiben(SectionPos mitte, CallbackInfo ci) {
        if (KameraLive.selfieBild()) {
            ci.cancel();
        }
    }
}
