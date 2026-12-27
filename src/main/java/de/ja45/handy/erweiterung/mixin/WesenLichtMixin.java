package de.ja45.handy.erweiterung.mixin;

import de.ja45.handy.erweiterung.taschenlampe.Taschenlampe;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Taschenlampe: Wesen im Lichtkegel werden so hell wie der Boden unter ihnen. */
@Mixin(EntityRenderer.class)
public abstract class WesenLichtMixin<T extends Entity> {
    @Inject(method = "getPackedLightCoords", at = @At("RETURN"), cancellable = true)
    private void handyErweiterung$lampe(T wesen, float teil, CallbackInfoReturnable<Integer> cir) {
        if (Taschenlampe.an()) {
            cir.setReturnValue(Taschenlampe.anwenden(cir.getReturnValueI(), BlockPos.containing(wesen.getLightProbePosition(teil))));
        }
    }
}
