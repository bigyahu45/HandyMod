package de.ja45.handy.mod.ui;

import de.ja45.handy.mod.BildTextur;
import com.mojang.blaze3d.platform.NativeImage;
import de.ja45.handy.mod.HandyMod;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class Bilder {
   private Bilder() {
   }

   public static Bilder.Textur laden(Path datei, String name, int maxSeite) {
      NativeImage ni = lesen(datei, maxSeite);
      return ni == null ? null : anmelden(name, ni);
   }

   /** Nur im Spiel-Thread. */
   static Bilder.Textur anmelden(String name, NativeImage ni) {
      Identifier id = HandyMod.id("dynamisch/" + name);
      int b = ni.getWidth();
      int h = ni.getHeight();
      BildTextur.anmelden(id, "handymod " + name, ni);
      return new Bilder.Textur(id, b, h);
   }

   /** Liest und verkleinert ein Bild (geht in jedem Thread); {@code null}, wenn es nicht lesbar ist. */
   static NativeImage lesen(Path datei, int maxSeite) {
      try {
         BufferedImage bild = ImageIO.read(datei.toFile());
         if (bild == null) {
            return null;
         }

         int b = bild.getWidth();
         int h = bild.getHeight();
         double f = Math.min(1.0, (double)maxSeite / Math.max(b, h));
         int nb = Math.max(1, (int)Math.round(b * f));
         int nh = Math.max(1, (int)Math.round(h * f));
         BufferedImage klein = new BufferedImage(nb, nh, 2);
         Graphics2D g2 = klein.createGraphics();
         g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
         g2.drawImage(bild, 0, 0, nb, nh, null);
         g2.dispose();
         NativeImage ni = new NativeImage(nb, nh, false);

         for (int y = 0; y < nh; y++) {
            for (int x = 0; x < nb; x++) {
               ni.setPixel(x, y, klein.getRGB(x, y));
            }
         }

         return ni;
      } catch (Exception | OutOfMemoryError e) {
         HandyMod.LOG.warn("[Handy] Bild nicht lesbar: {} ({})", datei.getFileName(), e.toString());
         return null;
      }
   }

   public static void freigeben(Identifier id) {
      BildTextur.freigeben(id);
   }

   public record Textur(Identifier id, int b, int h) {
   }
}
