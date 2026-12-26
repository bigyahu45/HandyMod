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
      int y = z.y + z.kopf("Größe & Bild", s::zurueck) + 14;
      int mitte = z.x + z.b / 2;
      z.knopf(mitte - 50, y, 22, 16, "−", -13882322, () -> aendern(e, -0.05F));
      z.textMitte(Math.round(e.groesse * 100.0F) + " %", mitte, y + 4, -1);
      z.knopf(mitte + 28, y, 22, 16, "+", -13882322, () -> aendern(e, 0.05F));
      y += 26;
      z.link("Zurücksetzen", mitte - z.font.width("Zurücksetzen") / 2, y, -16087809, () -> {
         e.groesse = 1.0F;
         e.speichern();
      });
      y += 20;
      y = schalter(z, y, "Glatte Schrift", "Aus: Minecrafts Pixelschrift", e.glatteSchrift, () -> e.glatteSchrift = !e.glatteSchrift, e);
      schalter(z, y, "Feines Bild", "Glatte Kanten. Ausschalten hilft nur auf sehr langsamen Grafikkarten", e.feinesBild, () -> e.feinesBild = !e.feinesBild, e);
   }

   private static int schalter(Zeichner z, int y, String name, String wozu, boolean an, Runnable um, ModEinstellungen e) {
      int x = z.x + 6;
      int b = z.b - 12;
      var zeilen = z.umbrechen(wozu, Math.round((b - 12) / 0.8F));
      int h = 22 + 8 * zeilen.size();
      z.rund(x, y, b, h, 5.0F, -14935010);
      z.text(name, x + 6, y + 6, -1);
      z.schalter(x + b - 26, y + 5, an, () -> {
         um.run();
         e.speichern();
      });
      for (int i = 0; i < zeilen.size(); i++) {
         z.g.pose().pushMatrix();
         z.g.pose().translate(x + 6, y + 19 + i * 8);
         z.g.pose().scale(0.8F, 0.8F);
         z.zeile(zeilen.get(i), 0, 0, -7434605);
         z.g.pose().popMatrix();
      }
      return y + h + 4;
   }

   private static void aendern(ModEinstellungen e, float d) {
      e.groesse = Math.round((e.groesse + d) * 20.0F) / 20.0F;
      e.speichern();
   }
}
