package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ModEinstellungen;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Hintergruende;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FotoSeite implements Seite {
   private final Path foto;
   private boolean loeschenBestaetigen;
   private String meldung = "";

   public FotoSeite(Path foto) {
      this.foto = foto;
   }

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Foto", s::zurueck);
      String id = "foto:" + this.foto.getFileName();
      int knoepfe = 62;
      int bh = z.h - (y - z.y) - knoepfe;
      float form = Hintergruende.verhaeltnis(id, 0.75F);
      int bb = Math.max(1, Math.min(z.b, Math.round(bh * form)));
      int fh = Math.max(1, Math.min(bh, Math.round(bb / form)));
      Hintergruende.zeichnen(z, id, z.x + (z.b - bb) / 2, y + (bh - fh) / 2, bb, fh);
      int ky = z.y + z.h - knoepfe + 4;
      ModEinstellungen e = HandyMod.einstellungen();
      int halb = (z.b - 20) / 2;
      z.knopf(z.x + 8, ky, halb, 14, "Sperrbildschirm", -13882322, () -> {
         e.hintergrundSperr = id;
         e.speichern();
         this.meldung = "Als Sperrbildschirm gesetzt";
      });
      z.knopf(z.x + 12 + halb, ky, halb, 14, "Startbildschirm", -13882322, () -> {
         e.hintergrundStart = id;
         e.speichern();
         this.meldung = "Als Startbildschirm gesetzt";
      });
      ky += 18;
      z.knopf(z.x + 8, ky, z.b - 16, 14, this.loeschenBestaetigen ? "Wirklich löschen?" : "Löschen", -47814, () -> {
         if (!this.loeschenBestaetigen) {
            this.loeschenBestaetigen = true;
         } else {
            try {
               Files.deleteIfExists(this.foto);
            } catch (IOException ex) {
               HandyMod.LOG.warn("[Handy] Foto nicht löschbar", ex);
            }

            Hintergruende.neuLaden();
            s.zurueck();
         }
      });
      if (!this.meldung.isEmpty()) {
         z.textMitte(z.gekuerzt(this.meldung, z.b - 10), z.x + z.b / 2, ky + 18, -7434605);
      }
   }
}
