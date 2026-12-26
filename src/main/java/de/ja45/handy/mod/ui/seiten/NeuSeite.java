package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import de.ja45.handy.protokoll.Kontakt;
import de.ja45.handy.protokoll.KontaktStatus;

public final class NeuSeite implements Seite {
   private final Liste liste = new Liste();

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Neue Nachricht", s::zurueck) + 6;
      z.knopf(z.x + 8, y, z.b - 16, 16, "Neue Gruppe", -16087809, () -> s.oeffne(new NeueGruppeSeite()));
      y += 24;
      z.text("Kontakte", z.x + 8, y, -7434605);
      y += 12;
      int zy = this.liste.beginnen(z, y, z.y + z.h - 12);
      boolean leer = true;

      for (Kontakt k : HandyMod.zustand().kontakte()) {
         if (k.status() == KontaktStatus.GEGENSEITIG) {
            leer = false;
            if (this.liste.sichtbar(zy, 22)) {
               if (z.ueber(z.x, zy, z.b, 22)) {
                  z.rechteck(z.x, zy, z.b, 22, -14935010);
               }

               z.avatar(k.uuid(), k.name(), z.x + 16, zy + 11, 8);
               z.text(z.gekuerzt(k.name(), z.b - 40), z.x + 30, zy + 7, -1);
               if (k.online()) {
                  z.kreis(z.x + z.b - 10, zy + 11, 3.0F, -13577896);
               }

               z.klickbar(z.x, zy, z.b, 22, () -> {
                  s.zurueck();
                  s.oeffne(new ChatSeite(k.uuid()));
               });
            }

            zy += 22;
         }
      }

      if (leer) {
         z.text(z.gekuerzt("Noch keine Kontakte – Einstellungen › Kontakte", z.b - 16), z.x + 8, zy + 4, -7434605);
      }

      this.liste.beenden(z, zy);
   }

   @Override
   public boolean rad(double dy, HandyAnzeige s) {
      this.liste.rad(dy);
      return true;
   }
}
