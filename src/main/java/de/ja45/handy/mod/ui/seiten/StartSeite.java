package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.Grafik;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Hintergruende;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.Identifier;

public final class StartSeite implements Seite {
   public static Supplier<List<StartSeite.App>> zusatzApps = List::of;
   private static final List<StartSeite.App> APPS = List.of(
      new StartSeite.App("Nachrichten", "app_nachrichten", ChatListeSeite::new),
      new StartSeite.App("Kamera", "app_kamera", KameraSeite::new),
      new StartSeite.App("Fotos", "app_fotos", FotosSeite::new),
      new StartSeite.App("Einstellungen", "app_einstellungen", EinstellungenSeite::new)
   );

   public static List<StartSeite.App> apps() {
      List<StartSeite.App> zusatz = zusatzApps.get();
      if (zusatz.isEmpty()) {
         return APPS;
      }

      List<StartSeite.App> alle = new ArrayList<>(APPS);
      alle.addAll(zusatz);
      return alle;
   }

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      Hintergruende.zeichnen(z, HandyMod.einstellungen().hintergrundStart, z.x, z.y, z.b, z.h);
      int spalten = 3;
      int rand = 14;
      int abstand = 14;
      int groesse = (z.b - 2 * rand - (spalten - 1) * abstand) / spalten;
      int y = z.y + 28;
      List<StartSeite.App> apps = apps();

      for (int i = 0; i < apps.size(); i++) {
         StartSeite.App app = apps.get(i);
         int x = z.x + rand + i % spalten * (groesse + abstand);
         int ay = y + i / spalten * (groesse + 20);
         Identifier tex = HandyMod.id("textures/gui/" + app.symbol() + ".png");
         z.g.blit(Grafik.TEXTUR, tex, x, ay, 0.0F, 0.0F, groesse, groesse, 64, 64, 64, 64);
         if (z.ueber(x, ay, groesse, groesse)) {
            z.rund(x, ay, groesse, groesse, groesse / 4, 822083583);
         }

         int platz = groesse + abstand - 2;
         float klein = Math.max(0.68F, Math.min(0.8F, (float)platz / Math.max(1, z.font.width(app.name()))));
         String name = z.gekuerzt(app.name(), Math.round(platz / klein));
         z.textKleinMitte(name, x + groesse / 2, ay + groesse + 3, klein, -1);
         if (app.symbol().equals("app_nachrichten")) {
            int n = HandyMod.zustand().ungelesenGesamt();
            if (n > 0) {
               String t = n > 99 ? "99+" : String.valueOf(n);
               int r = Math.max(5, (z.font.width(t) + 4) / 2);
               z.kreis(x + groesse - 2, ay + 2, r, -47814);
               z.textMitte(t, x + groesse - 2, ay + 2 - 9 / 2 + 1, -1);
            }
         }

         z.klickbar(x, ay, groesse, groesse, () -> s.oeffne(app.seite().get()));
      }
   }

   public record App(String name, String symbol, Supplier<Seite> seite) {
   }
}
