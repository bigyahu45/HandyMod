package de.ja45.handy.mod;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;

/** Alles, was sich an der Grafik zwischen den Minecraft-Versionen unterscheidet. Diese Fassung: 26.3. */
public final class Grafik {
    /** Bilder und Texturen auf dem Bildschirm. */
    public static final RenderPipeline TEXTUR = RenderPipelines.GUI_TEXTURED;
    private static final int FILTER = 10;
    private static final RenderPipeline[] SNAPFILTER = new RenderPipeline[FILTER];
    private static final Map<String, RenderPipeline> VOLLBILD = new HashMap<>();

    private Grafik() {
    }

    /** Ein eigenes Bild zum Hineinzeichnen. */
    public static TextureTarget ziel(String name, int breite, int hoehe, boolean tiefe) {
        return new TextureTarget(name, breite, hoehe, GpuFormat.RGBA8_UNORM, tiefe ? GpuFormat.D32_FLOAT : null);
    }

    /**
     * Kamerafilter des Messengers (snapfilter.fsh); 0 = normales Bild. Auch das nimmt den eigenen Shader: Das Weltbild ist am
     * Horizont teils durchsichtig, mit der normalen Minecraft-Pipeline wäre dort ein schwarzer Streifen.
     */
    public static RenderPipeline filter(int nr) {
        if (SNAPFILTER[nr] == null) {
            SNAPFILTER[nr] = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
                    .withLocation(HandyMod.id("pipeline/snapfilter_" + nr))
                    .withFragmentShader(HandyMod.id("core/snapfilter"))
                    .withShaderDefine("FILTER", nr)
                    .build());
        }
        return SNAPFILTER[nr];
    }

    /** Zeichnet {@code quelle} mit dem Shader core/{@code shader} über das ganze Bild {@code ziel}. */
    public static void vollbild(String shader, RenderTarget quelle, TextureTarget ziel) {
        RenderPipeline p = VOLLBILD.computeIfAbsent(shader, s -> RenderPipelines.register(RenderPipeline.builder()
                .withLocation(HandyMod.id("pipeline/" + s))
                .withVertexShader("core/screenquad")
                .withFragmentShader(HandyMod.id("core/" + s))
                .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withColorTargetState(ColorTargetState.DEFAULT)
                .build()));
        try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "HandyMod " + shader, ziel.getColorTextureView(),
                Optional.empty())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(p));
            pass.setUniform("InSampler", quelle.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(3, 1, 0, 0);
        }
    }

    /** Eigenes Element der Benutzeroberfläche; {@link #art()} wählt, womit es gezeichnet wird. */
    public abstract static class Element implements GuiElementRenderState {
        /** Farbe, Textur oder Textur mit schon eingerechneter Transparenz. */
        public enum Art {
            FARBE, TEXTUR, TEXTUR_FERTIG
        }

        protected abstract Art art();

        @Override
        public final RenderPipeline pipeline() {
            return switch (art()) {
                case FARBE -> RenderPipelines.GUI;
                case TEXTUR -> RenderPipelines.GUI_TEXTURED;
                case TEXTUR_FERTIG -> RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA;
            };
        }
    }
}
