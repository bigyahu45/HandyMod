package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import de.ja45.handy.protokoll.Kontakt;
import de.ja45.handy.protokoll.KontaktStatus;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

public final class KontaktAuswahlSeite implements Seite {
   private final String titel;
   private final Set<UUID> ausser;
   private final Consumer<UUID> gewaehlt;
   private final Liste liste = new Liste();

   public KontaktAuswahlSeite(String titel, Set<UUID> ausser, Consumer<UUID> gewaehlt) {
      this.titel = titel;
      this.ausser = ausser;
      this.gewaehlt = gewaehlt;
   }

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf(this.titel, s::zurueck) + 4;
      int zy = this.liste.beginnen(z, y, z.y + z.h - 12);
      boolean leer = true;

      for (Kontakt k : HandyMod.zustand().kontakte()) {
         if (k.status() == KontaktStatus.GEGENSEITIG && !this.ausser.contains(k.uuid())) {
            leer = false;
            if (this.liste.sichtbar(zy, 22)) {
               if (z.ueber(z.x, zy, z.b, 22)) {
                  z.rechteck(z.x, zy, z.b, 22, -14935010);
               }

               z.avatar(k.uuid(), k.name(), z.x + 16, zy + 11, 8);
               z.text(z.gekuerzt(k.name(), z.b - 40), z.x + 30, zy + 7, -1);
               z.klickbar(z.x, zy, z.b, 22, () -> {
                  this.gewaehlt.accept(k.uuid());
                  s.zurueck();
               });
            }

            zy += 22;
         }
      }

      if (leer) {
         z.text(z.gekuerzt("Keine passenden Kontakte", z.b - 16), z.x + 8, zy + 4, -7434605);
      }

      this.liste.beenden(z, zy);
   }

   @Override
   public boolean rad(double dy, HandyAnzeige s) {
      this.liste.rad(dy);
      return true;
   }
}
