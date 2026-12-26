package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ModEinstellungen;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;

public final class GroesseSeite implements Seite {
   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      ModEinstellungen e = HandyMod.einstellungen();
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Handy-Größe", s::zurueck) + 14;
      int mitte = z.x + z.b / 2;
      z.knopf(mitte - 50, y, 22, 16, "−", -13882322, () -> aendern(e, -0.05F));
      z.textMitte(Math.round(e.groesse * 100.0F) + " %", mitte, y + 4, -1);
      z.knopf(mitte + 28, y, 22, 16, "+", -13882322, () -> aendern(e, 0.05F));
      y += 26;
      z.link("Zurücksetzen", mitte - z.font.width("Zurücksetzen") / 2, y, -16087809, () -> {
         e.groesse = 1.0F;
         e.speichern();
      });
   }

   private static void aendern(ModEinstellungen e, float d) {
      e.groesse = Math.round((e.groesse + d) * 20.0F) / 20.0F;
      e.speichern();
   }
}
