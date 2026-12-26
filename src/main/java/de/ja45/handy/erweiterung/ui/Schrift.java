package de.ja45.handy.erweiterung.ui;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import de.ja45.handy.erweiterung.mixin.FontZugriff;
import de.ja45.handy.mod.HandyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GlyphSource;
import net.minecraft.client.gui.font.glyphs.EffectGlyph;
import net.minecraft.network.chat.FontDescription;

/**
 * Die Schrift auf dem Handy: glatt (Inter) statt Minecrafts Pixelschrift. Das Handy ist selten genau ein Vielfaches so groß wie
 * gezeichnet, dabei werden die Pixel der Pixelschrift ungleich breit und kleine Texte unleserlich. Zeichen, die Inter nicht hat
 * (Emojis, andere Schriften), kommen weiter von Minecraft. In den Einstellungen des Handys abschaltbar.
 */
public final class Schrift {
    private static final String ORDNER = "handymod:handy";
    private static final FontDescription NORMAL = new FontDescription.Resource(HandyMod.id("handy"));
    private static final FontDescription GROSS = new FontDescription.Resource(HandyMod.id("handy_gross"));

    private static Font vorlage;
    private static Font normal;
    private static Font gross;

    private Schrift() {
    }

    public static boolean glatt() {
        return HandyMod.einstellungen() != null && HandyMod.einstellungen().glatteSchrift;
    }

    /** Für alles auf dem Handy. */
    public static Font handy() {
        Font mc = Minecraft.getInstance().font;
        return glatt() ? holen(mc, false) : mc;
    }

    /** Dieselbe Schrift, feiner gerastert, für stark vergrößerten Text wie die Uhr auf dem Sperrbildschirm. */
    public static Font gross(Font sonst) {
        Font mc = Minecraft.getInstance().font;
        return sonst != mc && sonst == normal ? holen(mc, true) : sonst;
    }

    private static Font holen(Font mc, boolean g) {
        if (vorlage != mc) {
            Font.Provider p = ((FontZugriff) mc).handyErweiterung$quelle();
            normal = new Font(new Quelle(p, NORMAL));
            gross = new Font(new Quelle(p, GROSS));
            vorlage = mc;
        }
        return g ? gross : normal;
    }

    /** Glatte Schrift braucht weiche Übergänge, die Pixelschrift nicht. Erkannt an der Textur der Buchstaben. */
    public static boolean weich(GpuTextureView textur) {
        return textur != null && textur.texture().getLabel().startsWith(ORDNER);
    }

    private record Quelle(Font.Provider mc, FontDescription schrift) implements Font.Provider {
        @Override
        public GlyphSource glyphs(FontDescription d) {
            return mc.glyphs(FontDescription.DEFAULT.equals(d) ? schrift : d);
        }

        @Override
        public EffectGlyph effect() {
            return mc.effect();
        }
    }
}
