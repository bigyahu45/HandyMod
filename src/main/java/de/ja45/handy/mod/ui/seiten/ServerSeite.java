package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.Tastatur;
import de.ja45.handy.kern.HandyZustand;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ModEinstellungen;
import de.ja45.handy.mod.ui.Eingabe;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Texte;
import de.ja45.handy.mod.ui.Zeichner;
import net.minecraft.util.FormattedCharSequence;

public final class ServerSeite implements Seite {
   private final Eingabe adresse = new Eingabe(120, "host:25590");
   private String meldung = "";

   public ServerSeite() {
      this.adresse.setzen(HandyMod.einstellungen().adresse);
   }

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      ModEinstellungen e = HandyMod.einstellungen();
      HandyZustand zu = HandyMod.zustand();
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Handy-Server", s::zurueck) + 8;
      z.text("Adresse", z.x + 8, y, -7434605);
      y += 11;
      this.adresse.zeichnen(z, z.x + 8, y, z.b - 16, 15);
      y += 19;
      z.knopf(z.x + 8, y, z.b - 16, 14, "Speichern & verbinden", -16087809, this::speichern);
      y += 20;
      if (!this.meldung.isEmpty()) {
         z.text(z.gekuerzt(this.meldung, z.b - 16), z.x + 8, y, -7434605);
         y += 12;
      }

      z.text("Status", z.x + 8, y, -7434605);
      y += 11;

      for (FormattedCharSequence zeile : z.umbrechen(Texte.statusLang(zu.status()), z.b - 16)) {
         z.zeile(zeile, z.x + 8, y, -1);
         y += 10;
      }

      y += 4;
      if (!zu.meinName().isEmpty()) {
         z.text(z.gekuerzt("Angemeldet als " + zu.meinName(), z.b - 16), z.x + 8, y, -1);
         y += 12;
      }

      z.link("Erneut verbinden", z.x + 8, y, -16087809, () -> {
         HandyMod.neuVerbinden();
         this.meldung = "Verbinde neu …";
      });
      y += 16;
      if (!e.fingerabdruck.isBlank()) {
         z.text("Fingerabdruck", z.x + 8, y, -7434605);
         y += 10;

         for (FormattedCharSequence zeile : z.umbrechen(e.fingerabdruck, z.b - 16)) {
            z.zeile(zeile, z.x + 8, y, -7434605);
            y += 10;
         }
      }
   }

   private void speichern() {
      ModEinstellungen e = HandyMod.einstellungen();
      String neu = this.adresse.text().strip();
      if (!neu.equals(e.adresse)) {
         e.adresse = neu;
         e.fingerabdruck = "";
         e.speichern();
      }

      HandyMod.neuVerbinden();
      this.meldung = "Gespeichert – verbinde …";
   }

   @Override
   public boolean taste(int taste, int mods, HandyAnzeige s) {
      if (!Tastatur.enter(taste)) {
         return this.adresse.taste(taste, mods);
      }

      this.speichern();
      return true;
   }

   @Override
   public boolean zeichen(String c, HandyAnzeige s) {
      return this.adresse.fokus() && this.adresse.zeichen(c);
   }

   @Override
   public boolean textAktiv() {
      return this.adresse.fokus();
   }

   @Override
   public void fokusLoesen() {
      this.adresse.fokus(false);
   }
}
