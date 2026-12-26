package de.ja45.handy.mod.ui.seiten;

import com.mojang.blaze3d.Blaze3D;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ModEinstellungen;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Hintergruende;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import java.util.List;

public final class HintergrundSeite implements Seite {
   private final Liste liste = new Liste();
   private boolean sperr = true;
   private List<String> verfuegbar = Hintergruende.verfuegbar();

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      ModEinstellungen e = HandyMod.einstellungen();
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Hintergrund", s::zurueck) + 6;
      int halb = (z.b - 20) / 2;
      z.knopf(z.x + 8, y, halb, 14, "Sperrbild", this.sperr ? -16087809 : -13882322, () -> this.sperr = true);
      z.knopf(z.x + 12 + halb, y, halb, 14, "Startbild", !this.sperr ? -16087809 : -13882322, () -> this.sperr = false);
      y += 18;
      z.link("Ordner öffnen", z.x + 8, y, -16087809, () -> Blaze3D.openPath(Hintergruende.ordner()));
      String neu = "Neu laden";
      z.link(neu, z.x + z.b - 8 - z.font.width(neu), y, -16087809, () -> {
         Hintergruende.neuLaden();
         this.verfuegbar = Hintergruende.verfuegbar();
      });
      y += 13;
      String aktiv = this.sperr ? e.hintergrundSperr : e.hintergrundStart;
      int spalten = 3;
      int abstand = 6;
      int tb = (z.b - 16 - (spalten - 1) * abstand) / spalten;
      int th = Math.round(tb * 19.5F / 9.0F);
      int zy = this.liste.beginnen(z, y, z.y + z.h - 12);

      for (int i = 0; i < this.verfuegbar.size(); i++) {
         String id = this.verfuegbar.get(i);
         int tx = z.x + 8 + i % spalten * (tb + abstand);
         int ty = zy + i / spalten * (th + 14);
         if (this.liste.sichtbar(ty, th + 12)) {
            if (id.equals(aktiv)) {
               z.rund(tx - 2, ty - 2, tb + 4, th + 4, 5.0F, -16087809);
            }

            Hintergruende.vorschau(z, id, tx, ty, tb, th);
            z.textMitte(z.gekuerzt(Hintergruende.name(id), tb + abstand), tx + tb / 2, ty + th + 3, -7434605);
            z.klickbar(tx, ty, tb, th, () -> {
               if (this.sperr) {
                  e.hintergrundSperr = id;
               } else {
                  e.hintergrundStart = id;
               }

               e.speichern();
            });
         }
      }

      int zeilen = (this.verfuegbar.size() + spalten - 1) / spalten;
      this.liste.beenden(z, zy + zeilen * (th + 14));
   }

   @Override
   public boolean rad(double dy, HandyAnzeige s) {
      this.liste.rad(dy);
      return true;
   }
}
