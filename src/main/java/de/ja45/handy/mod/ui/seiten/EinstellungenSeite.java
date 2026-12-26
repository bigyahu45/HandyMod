package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ModEinstellungen;
import de.ja45.handy.mod.ui.AnpassenScreen;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Texte;
import de.ja45.handy.mod.ui.Zeichner;
import de.ja45.handy.protokoll.KontaktStatus;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;

public final class EinstellungenSeite implements Seite {
   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Einstellungen", s::zurueck) + 8;
      long anfragen = HandyMod.zustand().kontakte().stream().filter(k -> k.status() == KontaktStatus.ANFRAGE).count();
      y = zeile(z, s, y, "Kontakte", anfragen > 0L ? anfragen + " neu" : "", KontakteSeite::new);
      y = zeile(z, s, y, "Hintergrund", "", HintergrundSeite::new);
      y = zeile(z, s, y, "Tasten", "", TastenSeite::new);
      ModEinstellungen e = HandyMod.einstellungen();
      y = schalt(z, y, "Bedienen", "umschalten".equals(e.bedienen) ? "Einmal drücken" : "Halten", () -> {
         e.bedienen = "umschalten".equals(e.bedienen) ? "halten" : "umschalten";
         e.speichern();
      });

      y = schalt(z, y, "Hand", switch (e.position) {
         case "links" -> "Links";
         case "mitte" -> "Mitte";
         default -> "Rechts";
      }, () -> {
         e.position = switch (e.position) {
            case "rechts" -> "links";
            case "links" -> "mitte";
            default -> "rechts";
         };
         e.speichern();
      });
      y = zeile(z, s, y, "Töne", HandyMod.einstellungen().nichtStoeren ? "Nicht stören" : "", ToeneSeite::new);
      y = zeile(z, s, y, "Größe & Bild", Math.round(HandyMod.einstellungen().groesse * 100.0F) + " %", GroesseSeite::new);
      y = zeile(z, s, y, "Handy-Server", Texte.status(HandyMod.zustand().status()), ServerSeite::new);
      y += 4;
      z.link("Modell, Farbe & mehr …", z.x + 12, y, -16087809, () -> Minecraft.getInstance().gui.setScreen(new AnpassenScreen(null)));
   }

   private static int schalt(Zeichner z, int y, String name, String wert, Runnable umschalten) {
      int h = 20;
      int x = z.x + 6;
      int b = z.b - 12;
      z.rund(x, y, b, h, 5.0F, z.ueber(x, y, b, h) ? -13882322 : -14935010);
      z.text(name, x + 6, y + 6, -1);
      z.textRechts(z.gekuerzt(wert, b / 2), x + b - 6, y + 6, -16087809);
      z.klickbar(x, y, b, h, umschalten);
      return y + h + 4;
   }

   private static int zeile(Zeichner z, HandyAnzeige s, int y, String name, String wert, Supplier<Seite> ziel) {
      int h = 20;
      int x = z.x + 6;
      int b = z.b - 12;
      z.rund(x, y, b, h, 5.0F, z.ueber(x, y, b, h) ? -13882322 : -14935010);
      z.text(name, x + 6, y + 6, -1);
      String rechts = z.gekuerzt(wert, b / 2) + " ›";
      z.textRechts(rechts, x + b - 6, y + 6, wert.endsWith("neu") ? -47814 : -7434605);
      z.klickbar(x, y, b, h, () -> s.oeffne(ziel.get()));
      return y + h + 4;
   }
}
