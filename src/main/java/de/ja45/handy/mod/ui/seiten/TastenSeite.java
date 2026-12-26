package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.Tastatur;
import com.mojang.blaze3d.platform.InputConstants;
import de.ja45.handy.mod.Tasten;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import net.minecraft.client.KeyMapping;
import net.minecraft.util.FormattedCharSequence;

public final class TastenSeite implements Seite {
   private KeyMapping wartet;

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Tasten", s::zurueck) + 6;

      for (Tasten.Eintrag e : Tasten.alle()) {
         KeyMapping k = e.mapping();
         z.text(z.gekuerzt(e.name(), z.b - 58), z.x + 8, y + 4, -1);
         int platz = z.b - 30 - Math.min(z.font.width(e.name()), z.b - 58);
         String wert = k == this.wartet ? de.ja45.handy.erweiterung.ui.Bausteine.passend(z, platz, "drücken …", "Taste?") : z.gekuerzt(Tasten.anzeige(k), platz);
         int farbe = k == this.wartet ? -16087809 : (Tasten.konflikt(k) ? -47814 : -13882322);
         int kb = Math.max(36, z.font.width(wert) + 10);
         z.knopf(z.x + z.b - 8 - kb, y, kb, 14, wert, farbe, () -> this.wartet = k);
         y += 19;
      }

      y += 4;

      for (FormattedCharSequence zeile : z.umbrechen("Rot = Taste ist doppelt belegt. Esc beim Drücken = keine Taste.", z.b - 16)) {
         z.zeile(zeile, z.x + 8, y, -7434605);
         y += 10;
      }

      z.link("Alle zurücksetzen", z.x + 8, y + 4, -16087809, () -> Tasten.alle().forEach(e -> Tasten.standard(e.mapping())));
   }

   @Override
   public boolean tastenAbfangen() {
      return this.wartet != null;
   }

   @Override
   public boolean taste(int taste, int mods, HandyAnzeige s) {
      if (this.wartet == null) {
         return false;
      }

      Tasten.setzen(this.wartet, taste == InputConstants.KEY_ESCAPE ? Tastatur.KEINE : taste);
      this.wartet = null;
      return true;
   }

   @Override
   public void fokusLoesen() {
      this.wartet = null;
   }
}
