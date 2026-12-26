package de.ja45.handy.erweiterung.mixin;

import de.ja45.handy.erweiterung.kamera.SelbstArm;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Seit 26.x sammelt das Spiel erst alles ein und zeichnet dann. Die Armhaltung mit dem Handy gilt in beiden Schritten der Welt,
 * aber nicht für die Figur im Inventar, die dazwischen eingesammelt wird.
 */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorArmMixin {
    @Inject(method = "extract", at = @At("HEAD"))
    private void handyErweiterung$weltBeginn(DeltaTracker zeit, Camera kamera, float teil, CallbackInfo ci) {
        SelbstArm.weltBeginn();
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void handyErweiterung$weltEnde(DeltaTracker zeit, Camera kamera, float teil, CallbackInfo ci) {
        SelbstArm.weltEnde();
    }
}
