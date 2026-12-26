package de.ja45.handy.erweiterung.mixin;

import de.ja45.handy.erweiterung.kamera.AnrufKamera;
import de.ja45.handy.erweiterung.kamera.KameraLive;
import de.ja45.handy.erweiterung.kamera.SelbstArm;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nimmt nach dem Zeichnen der Welt (vor allen Anzeigen) das Kamerabild ab. Ein Bild läuft im Spiel in drei Schritten:
 * {@code update} richtet die Kamera aus, {@code extract} sammelt alles ein, {@code render} zeichnet es.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererKameraMixin {
    @Shadow
    @Final
    private Camera mainCamera;
    @Shadow
    @Final
    private GlobalSettingsUniform globalSettingsUniform;
    @Shadow
    @Final
    private FogRenderer fogRenderer;
    @Shadow
    @Final
    private Lightmap lightmap;
    @Shadow
    @Final
    private LightmapRenderStateExtractor lightmapRenderStateExtractor;
    @Shadow
    @Final
    private GameRenderState gameRenderState;
    @Shadow
    @Final
    private RenderTarget mainRenderTarget;
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    public abstract void renderLevel();

    @Shadow
    private void extractCamera(DeltaTracker zeit, float teil) {
        throw new AssertionError();
    }

    /** Vor dem Ausrichten der Spielkamera. */
    @Inject(method = "update", at = @At("HEAD"))
    private void handyErweiterung$vorWelt(DeltaTracker zeit, CallbackInfo ci) {
        KameraLive.vorWelt();
    }

    /**
     * Selfie und Zoom: die Welt einmal zusätzlich aus Sicht der Handykamera einsammeln und zeichnen, bevor das Spiel für das
     * normale Bild einsammelt. Danach steht die Kamera wieder wie vorher.
     */
    @Inject(method = "extract", at = @At("HEAD"))
    private void handyErweiterung$extrabild(DeltaTracker zeit, boolean welt, CallbackInfo ci) {
        if (!welt || !minecraft.isGameLoadFinished() || !KameraLive.extraFaellig() || !mainCamera.isInitialized()) {
            return;
        }
        Throwable fehler = null;
        KameraLive.extraBeginn();
        try (var ignoriert = minecraft.levelRenderer.collectPerFrameRenderThreadGizmos()) {
            handyErweiterung$extraZeichnen(zeit);
        } catch (RuntimeException e) {
            fehler = e;
        }
        KameraLive.extraEnde(fehler);
        gameRenderState.optionsRenderState.cameraType = minecraft.options.getCameraType();
        mainCamera.update(zeit);
    }

    /** Dieselben Schritte wie im Spiel, nur ohne Anzeigen und Nachbearbeitung. */
    @Unique
    private void handyErweiterung$extraZeichnen(DeltaTracker zeit) {
        float teil = zeit.getGameTimeDeltaPartialTick(false);
        mainCamera.update(zeit);
        gameRenderState.shouldRenderLevel = true;
        gameRenderState.optionsRenderState.cameraType = minecraft.options.getCameraType();
        lightmapRenderStateExtractor.extract(gameRenderState.lightmapRenderState, 1f);
        extractCamera(zeit, teil);
        minecraft.levelExtractor.extract(zeit, mainCamera, teil);

        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(mainRenderTarget.getColorTexture(), GuiRenderer.CLEAR_COLOR,
                mainRenderTarget.getDepthTexture(), 0.0);
        var optionen = gameRenderState.optionsRenderState;
        var level = gameRenderState.levelRenderState;
        globalSettingsUniform.update(mainRenderTarget.width, mainRenderTarget.height, optionen.glintStrength, level.gameTime, level.worldPartialTicks,
                optionen.menuBackgroundBlurriness, level.cameraRenderState.pos, optionen.textureFiltering == TextureFilteringMethod.RGSS);
        lightmap.render(gameRenderState.lightmapRenderState);
        renderLevel();
        // eigene Puffer für Nebel und Wolken, damit das normale Bild diese nicht überschreibt
        fogRenderer.endFrame();
        minecraft.levelRenderer.endFrame();
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void handyErweiterung$ohneHand(CameraRenderState kamera, PlayerRenderState spieler, GpuTextureView tiefe, CallbackInfo ci) {
        if (KameraLive.zoomBild()) {
            ci.cancel();
        }
    }

    /** Alles gezeichnet, auch Anzeigen und Inventar: für „Bildschirm teilen“. */
    @Inject(method = "render", at = @At("RETURN"))
    private void handyErweiterung$bildFertig(CallbackInfo ci) {
        AnrufKamera.bildFertig();
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void handyErweiterung$weltBeginn(CallbackInfo ci) {
        SelbstArm.weltBeginn();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void handyErweiterung$nachWelt(CallbackInfo ci) {
        SelbstArm.weltEnde();
        KameraLive.nachWelt();
    }
}
