package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.Kamera;
import de.ja45.handy.mod.ui.Farben;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;

public final class KameraSeite implements Seite {
   @Override
   public boolean durchsichtig() {
      return true;
   }

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      z.rechteck(z.x, z.y, z.b, 14, -1728053248);
      int leiste = 34;
      int ly = z.y + z.h - leiste;
      z.rechteck(z.x, ly, z.b, leiste, -1728053248);
      z.textMitte("FOTO", z.x + z.b / 2, ly - 11, -10742);

      for (int i = 1; i < 3; i++) {
         z.rechteck(z.x + z.b * i / 3, z.y + 14, 1, ly - z.y - 14, 822083583);
         z.rechteck(z.x, z.y + 14 + (ly - z.y - 14) * i / 3, z.b, 1, 822083583);
      }

      int mx = z.x + z.b / 2;
      int my = ly + leiste / 2 - 2;
      z.kreis(mx, my, 11.0F, -1);
      z.kreis(mx, my, 9.5F, -16777216);
      z.kreis(mx, my, 8.5F, z.ueber(mx - 11, my - 11, 22, 22) ? -2236963 : -1);
      z.klickbar(mx - 11, my - 11, 22, 22, () -> Kamera.ausloesen(s.bildschirm()));
      String fotos = "Fotos";
      z.link(fotos, z.x + 8, my - 4, -1, () -> s.oeffne(new FotosSeite()));
      long seit = System.currentTimeMillis() - Kamera.blitz();
      if (seit < 250L) {
         int a = (int)(220.0F * (1.0F - (float)seit / 250.0F));
         z.rechteck(z.x, z.y, z.b, z.h, Farben.mitAlpha(16777215, a));
      }

      String hinweis = HandyMod.tasteFoto().isUnbound() ? "Auslöser anklicken" : "Foto-Taste oder Auslöser";
      z.textMitte(z.gekuerzt(hinweis, z.b - 10), z.x + z.b / 2, z.y + 18, -855638017);
   }
}
