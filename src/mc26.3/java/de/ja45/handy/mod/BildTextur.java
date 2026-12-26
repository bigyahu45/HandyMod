package de.ja45.handy.mod;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Ein Bild, das die Mod selbst füllt und unter einer Kennung zum Zeichnen anmeldet (nur Spiel-Thread). Diese Fassung: 26.3.
 */
public final class BildTextur {
    private final DynamicTexture textur;

    private BildTextur(DynamicTexture textur) {
        this.textur = textur;
    }

    /** Meldet ein fertiges Bild an; es gehört danach der Textur. */
    public static void anmelden(Identifier id, String name, NativeImage bild) {
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> name, bild));
    }

    /** Neues Bild zum laufenden Füllen; {@code weich} glättet beim Vergrößern und Verkleinern. */
    public static BildTextur neu(Identifier id, String name, int b, int h, boolean weich) {
        DynamicTexture t = weich ? new Weich(name, b, h) : new DynamicTexture(() -> name, b, h, false);
        Minecraft.getInstance().getTextureManager().register(id, t);
        return new BildTextur(t);
    }

    /** Meldet ein fremdes Bild an, das nur geliehen wird: {@code quelle} wird bei jedem Zeichnen neu gefragt. */
    public static void leihen(Identifier id, Supplier<RenderTarget> quelle) {
        Minecraft.getInstance().getTextureManager().register(id, new Geliehen(quelle));
    }

    public static void freigeben(Identifier id) {
        Minecraft.getInstance().getTextureManager().release(id);
    }

    /** Farbe einer schon geladenen oder noch zu ladenden Textur des Spiels. */
    public static GpuTextureView ansicht(Identifier id) {
        return Minecraft.getInstance().getTextureManager().getTexture(id).getTextureView();
    }

    public NativeImage punkte() {
        return textur.getPixels();
    }

    /** Bringt {@link #punkte()} auf die Grafikkarte. */
    public void hochladen() {
        textur.upload();
    }

    private static final class Weich extends DynamicTexture {
        Weich(String name, int b, int h) {
            super(() -> name, b, h, false);
        }

        @Override
        public GpuSampler getSampler() {
            return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
    }

    private static final class Geliehen extends AbstractTexture {
        private final Supplier<RenderTarget> quelle;

        Geliehen(Supplier<RenderTarget> quelle) {
            this.quelle = quelle;
        }

        @Override
        public GpuTexture getTexture() {
            return quelle.get().getColorTexture();
        }

        @Override
        public GpuTextureView getTextureView() {
            return quelle.get().getColorTextureView();
        }

        @Override
        public GpuSampler getSampler() {
            return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }

        @Override
        public void close() {
            // das Bild ist nur geliehen
        }
    }
}
