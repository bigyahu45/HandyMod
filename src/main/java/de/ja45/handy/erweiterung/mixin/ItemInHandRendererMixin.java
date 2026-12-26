package de.ja45.handy.erweiterung.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.ja45.handy.erweiterung.hand.HandHalter;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Die Hand, die das Handy hält, zeigt kein Item (sonst ragt z. B. das Totem durch das Handy). */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class ItemInHandRendererMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void handyErweiterung$handBelegt(PlayerRenderState spieler, FirstPersonHandsAndItemsRenderState zustand, float partialTick, float pitch, InteractionHand hand,
            float swing, ItemStack item, float equip, PoseStack pose, SubmitNodeCollector sammler, int licht, CallbackInfo ci) {
        HumanoidArm haupt = spieler.avatarRenderState == null ? HumanoidArm.RIGHT : spieler.avatarRenderState.mainArm;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? haupt : haupt.getOpposite();
        if (HandHalter.haeltHandy(arm == HumanoidArm.LEFT)) {
            ci.cancel();
            return;
        }
        // Visuals: Hand-Position und -Größe (wird bei RETURN wieder zurückgenommen)
        pose.pushPose();
        de.ja45.handy.erweiterung.visuals.HandAnsicht.anwenden(pose, arm == HumanoidArm.RIGHT);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    private void handyErweiterung$handZurueck(PlayerRenderState spieler, FirstPersonHandsAndItemsRenderState zustand, float partialTick, float pitch, InteractionHand hand,
            float swing, ItemStack item, float equip, PoseStack pose, SubmitNodeCollector sammler, int licht, CallbackInfo ci) {
        pose.popPose();
    }

    @Inject(method = "applyItemArmAttackTransform", at = @At("HEAD"), cancellable = true)
    private void handyErweiterung$schwung(PoseStack pose, HumanoidArm arm, float fortschritt, CallbackInfo ci) {
        if (de.ja45.handy.erweiterung.visuals.HandAnsicht.schwung(pose, arm == HumanoidArm.RIGHT, fortschritt)) {
            ci.cancel();
        }
    }
}
