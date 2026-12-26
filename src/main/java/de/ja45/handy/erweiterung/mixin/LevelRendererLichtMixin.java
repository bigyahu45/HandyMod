package de.ja45.handy.erweiterung.mixin;

import de.ja45.handy.erweiterung.taschenlampe.Taschenlampe;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Taschenlampe: hebt das Blocklicht im Lichtkegel an (nur beim Zeichnen auf deinem Client). */
@Mixin(LightCoordsUtil.class)
public abstract class LevelRendererLichtMixin {
    @Inject(method = "getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("RETURN"), cancellable = true)
    private static void handyErweiterung$lampe(LightCoordsUtil.BrightnessGetter getter, BlockAndLightGetter level, BlockState state, BlockPos pos,
            CallbackInfoReturnable<Integer> cir) {
        if (Taschenlampe.an()) {
            cir.setReturnValue(Taschenlampe.anwenden(cir.getReturnValueI(), pos));
        }
    }
}
