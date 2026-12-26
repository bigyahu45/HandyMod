package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.ui.Zeichner;

final class Liste {
   int scroll;
   private int oben;
   private int unten;
   private int inhalt;

   int beginnen(Zeichner z, int oben, int unten) {
      this.oben = oben;
      this.unten = unten;
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, this.inhalt - (unten - oben))));
      z.schere(z.x, oben, z.x + z.b, unten);
      return oben - this.scroll;
   }

   boolean sichtbar(int y, int h) {
      return y + h >= this.oben && y <= this.unten;
   }

   void beenden(Zeichner z, int yEnde) {
      this.inhalt = yEnde + this.scroll - this.oben;
      z.schereAus();
   }

   void rad(double dy) {
      this.scroll = this.scroll - (int)Math.round(dy * 14.0);
   }
}
