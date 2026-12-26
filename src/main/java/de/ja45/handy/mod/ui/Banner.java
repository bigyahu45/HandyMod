package de.ja45.handy.mod.ui;

import de.ja45.handy.kern.Benachrichtigung;
import de.ja45.handy.mod.HandyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Banner {
   private static final long DAUER = 4000L;
   private static final long REIN = 200L;
   private static final long RAUS = 300L;
   private static Benachrichtigung aktuell;
   private static long seit;

   private Banner() {
   }

   public static void zeigen(Benachrichtigung b) {
      aktuell = b;
      seit = System.currentTimeMillis();
   }

   public static void zeichnen(GuiGraphicsExtractor g) {
      Benachrichtigung b = aktuell;
      if (b != null) {
         Minecraft mc = Minecraft.getInstance();
         long alter = System.currentTimeMillis() - seit;
         if (alter <= 4000L && !HandyMod.anzeige().offen() && !mc.gui.hud.isHidden()) {
            float sicht = alter < 200L ? (float)alter / 200.0F : (alter > 3700L ? (float)(4000L - alter) / 300.0F : 1.0F);
            int b0 = Math.min(220, g.guiWidth() - 20);
            int h = 30;
            int x = (g.guiWidth() - b0) / 2;
            int y = Math.round(-h + (h + 6) * sicht);
            Zeichner z = new Zeichner(g, x, y, b0, h, -1, -1);
            z.rund(x, y, b0, h, 8.0F, -434365410);
            z.avatar(b.chat(), b.name(), x + 15, y + h / 2, 9);
            int tx = x + 30;
            z.text(z.gekuerzt(b.name(), b0 - 40), tx, y + 6, -1);
            z.text(z.gekuerzt(b.vorschau(), b0 - 40), tx, y + 17, -3684404);
         } else {
            if (alter > 4000L) {
               aktuell = null;
            }
         }
      }
   }
}
