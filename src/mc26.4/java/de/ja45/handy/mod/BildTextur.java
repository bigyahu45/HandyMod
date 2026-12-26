package de.ja45.handy.mod;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * Ein Bild, das die Mod selbst füllt und unter einer Kennung zum Zeichnen anmeldet (nur Spiel-Thread). Diese Fassung: 26.4.
 */
public final class BildTextur {
    /** Der TextureManager gibt fremde Texturen nicht frei, das passiert hier. */
    private static final Map<Identifier, BildTextur> ALLE = new HashMap<>();
    private final NativeImage punkte;
    private final TextureResources textur;

    private BildTextur(String name, NativeImage punkte, GpuSampler sampler) {
        this.punkte = punkte;
        this.textur = TextureResources.from2dImage(() -> name, punkte, sampler);
    }

    /** Meldet ein fertiges Bild an; es gehört danach der Textur. */
    public static void anmelden(Identifier id, String name, NativeImage bild) {
        eintragen(id, new BildTextur(name, bild, RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST)));
    }

    /** Neues Bild zum laufenden Füllen; {@code weich} glättet beim Vergrößern und Verkleinern. */
    public static BildTextur neu(Identifier id, String name, int b, int h, boolean weich) {
        var sampler = RenderSystem.getSamplerCache();
        // leer (durchsichtig) anfangen: das Bild wird beim Anlegen schon einmal hochgeladen
        BildTextur t = new BildTextur(name, new NativeImage(b, h, true),
                weich ? sampler.getClampToEdge(FilterMode.LINEAR) : sampler.getRepeat(FilterMode.NEAREST));
        eintragen(id, t);
        return t;
    }

    /** Meldet ein fremdes Bild an, das nur geliehen wird: {@code quelle} wird bei jedem Zeichnen neu gefragt. */
    public static void leihen(Identifier id, Supplier<RenderTarget> quelle) {
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(new TextureHandle() {
            @Override
            public GpuTextureView textureView() {
                return quelle.get().getColorTextureView();
            }

            @Override
            public GpuSampler sampler() {
                return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            }
        }, (kennung, ordner) -> {
        }));
    }

    public static void freigeben(Identifier id) {
        Minecraft.getInstance().getTextureManager().release(id);
        BildTextur alt = ALLE.remove(id);
        if (alt != null) {
            alt.schliessen();
        }
    }

    /** Farbe einer schon geladenen oder noch zu ladenden Textur des Spiels. */
    public static GpuTextureView ansicht(Identifier id) {
        return Minecraft.getInstance().getTextureManager().getTexture(id).textureView();
    }

    private static void eintragen(Identifier id, BildTextur neu) {
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(neu.textur));
        BildTextur alt = ALLE.put(id, neu);
        if (alt != null) {
            alt.schliessen();
        }
    }

    private void schliessen() {
        punkte.close();
        textur.close();
    }

    public NativeImage punkte() {
        return punkte;
    }

    /** Bringt {@link #punkte()} auf die Grafikkarte. */
    public void hochladen() {
        punkte.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), textur.texture());
    }
}
