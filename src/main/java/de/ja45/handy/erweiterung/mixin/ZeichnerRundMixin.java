package de.ja45.handy.erweiterung.mixin;

import de.ja45.handy.erweiterung.ui.Rechtecke;
import de.ja45.handy.erweiterung.ui.RundeEcken;
import de.ja45.handy.mod.ui.Zeichner;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runde Flächen ohne doppelt gemalte Mittelzeile: Bei krummen Pixelgrößen war der Radius größer als die halbe Höhe,
 * durchsichtige Pillen bekamen dadurch einen hellen Strich quer durch die Mitte. Außerdem ist jede Fläche nur noch ein
 * Element statt eines pro Pixelzeile (siehe {@link Rechtecke}).
 */
@Mixin(value = Zeichner.class, remap = false)
public abstract class ZeichnerRundMixin {
    @Inject(method = "rund", at = @At("HEAD"), cancellable = true)
    private void handyErweiterung$rund(float x, float y, float b, float h, float r, int farbe, CallbackInfo ci) {
        Zeichner z = (Zeichner) (Object) this;
        ci.cancel();
        double s = z.nativ();
        int px = (int) Math.round(x * s);
        int py = (int) Math.round(y * s);
        int pb = (int) Math.round(b * s);
        int ph = (int) Math.round(h * s);
        if (pb <= 0 || ph <= 0) {
            return;
        }
        int pr = RundeEcken.radius(r, b, h, s, pb, ph);
        GuiGraphicsExtractor g = z.g;
        g.pose().pushMatrix();
        g.pose().scale((float) (1.0 / s), (float) (1.0 / s));
        if (pr <= 0) {
            g.fill(px, py, px + pb, py + ph, farbe);
        } else {
            Rechtecke flaeche = new Rechtecke(g, 2 * pr + 1);
            flaeche.rund(px, py, pb, ph, pr, farbe);
            flaeche.zeichnen();
        }
        g.pose().popMatrix();
    }
}
