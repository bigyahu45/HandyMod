package de.ja45.handy.mod.ui.seiten;

import com.mojang.blaze3d.Blaze3D;
import de.ja45.handy.kern.Tonliste;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ModEinstellungen;
import de.ja45.handy.mod.Toene;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.util.FormattedCharSequence;

public final class ToeneSeite implements Seite {
   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      ModEinstellungen e = HandyMod.einstellungen();
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Töne", s::zurueck) + 8;
      y = auswahl(z, y, "Nachrichtenton", e.tonNachricht, id -> e.tonNachricht = id);
      y = auswahl(z, y, "Klingelton", e.tonAnruf, id -> e.tonAnruf = id);
      int rechts = z.x + z.b - 8;
      z.text("Lautstärke", z.x + 8, y + 3, -1);
      int wertB = z.font.width("100 %") + 6;
      z.knopf(rechts - 16, y, 16, 14, "+", -13882322, () -> lautstaerke(e, 0.1F));
      z.textMitte(Math.round(e.lautstaerke * 100.0F) + " %", rechts - 16 - wertB / 2, y + 3, -7434605);
      z.knopf(rechts - 16 - wertB - 16, y, 16, 14, "−", -13882322, () -> lautstaerke(e, -0.1F));
      y += 22;
      z.text("Nicht stören", z.x + 8, y + 2, -1);
      z.schalter(z.x + z.b - 28, y, e.nichtStoeren, () -> {
         e.nichtStoeren = !e.nichtStoeren;
         e.speichern();
      });
      y += 20;

      for (FormattedCharSequence zeile : z.umbrechen("Eigene Töne: .ogg-Dateien in den Ordner legen.", z.b - 16)) {
         z.zeile(zeile, z.x + 8, y, -7434605);
         y += 10;
      }

      z.link("Ordner öffnen", z.x + 8, y + 2, -16087809, () -> Blaze3D.openPath(Toene.ordner()));
   }

   private static int auswahl(Zeichner z, int y, String titel, String aktuell, Consumer<String> setzen) {
      z.text(titel, z.x + 8, y, -7434605);
      y += 11;
      List<String> liste = Toene.liste();
      int i = Math.max(0, liste.indexOf(aktuell));
      int x = z.x + 8;
      int b = z.b - 16;
      z.rund(x, y, b, 15.0F, 5.0F, -14935010);
      z.textMitte(z.gekuerzt(Tonliste.anzeigename(liste.get(i)), b - 30), x + b / 2, y + 4, -1);
      int vor = Math.floorMod(i - 1, liste.size());
      int nach = Math.floorMod(i + 1, liste.size());
      z.link("‹", x + 5, y + 4, -16087809, () -> waehlen(setzen, liste.get(vor)));
      z.link("›", x + b - 9, y + 4, -16087809, () -> waehlen(setzen, liste.get(nach)));
      return y + 22;
   }

   private static void waehlen(Consumer<String> setzen, String id) {
      setzen.accept(id);
      HandyMod.einstellungen().speichern();
      Toene.spielen(id);
   }

   private static void lautstaerke(ModEinstellungen e, float d) {
      e.lautstaerke = Math.round((e.lautstaerke + d) * 10.0F) / 10.0F;
      e.speichern();
   }
}
