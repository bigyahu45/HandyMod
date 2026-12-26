package de.ja45.handy.erweiterung.mixin;

import com.mojang.renderpearl.api.textures.FilterMode;
import de.ja45.handy.erweiterung.ui.Schrift;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Die glatte Schrift des Handys wird weich vergrößert und verkleinert; alle andere Schrift bleibt, wie sie ist. */
@Mixin(GlyphRenderState.class)
public abstract class GlyphRenderStateMixin {
    @Shadow
    @Final
    private TextRenderable renderable;

    @ModifyArg(method = "textureSetup", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/SamplerCache;getClampToEdge(Lcom/mojang/renderpearl/api/textures/FilterMode;)Lcom/mojang/renderpearl/api/textures/GpuSampler;"),
            require = 0)
    private FilterMode handyErweiterung$weich(FilterMode m) {
        return Schrift.weich(renderable.textureView()) ? FilterMode.LINEAR : m;
    }
}
