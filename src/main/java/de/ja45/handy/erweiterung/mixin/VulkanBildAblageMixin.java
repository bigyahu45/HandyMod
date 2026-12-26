package de.ja45.handy.erweiterung.mixin;

import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Minecraft legt Bilder für die Grafikkarte dicht an dicht in einen Zwischenspeicher. Nach einem Buchstaben einer glatten Schrift
 * (ein Byte je Punkt, beliebige Größe) beginnt das nächste Farbbild dann an einer krummen Stelle. Vulkan verbietet das, und
 * AMD-Grafikkarten hängen sich daran auf („VK_ERROR_DEVICE_LOST“). Hier beginnt deshalb jedes Bild an einer geraden Stelle.
 */
@Mixin(VulkanCommandEncoder.class)
public abstract class VulkanBildAblageMixin {
    @ModifyArg(method = "writeToTexture", at = @At(value = "INVOKE",
            target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanTransientMemory;uploadStaging(Ljava/nio/ByteBuffer;JI)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"),
            index = 1, require = 0)
    private long handyErweiterung$gerade(long ausrichtung) {
        return Math.max(ausrichtung, 16L);
    }
}
