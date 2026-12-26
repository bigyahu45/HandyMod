package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.Tastatur;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.Eingabe;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import de.ja45.handy.protokoll.Kontakt;
import de.ja45.handy.protokoll.KontaktStatus;
import de.ja45.handy.protokoll.Paket.GruppeErstellen;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class NeueGruppeSeite implements Seite {
   private final Eingabe name = new Eingabe(40, "Gruppenname");
   private final Set<UUID> gewaehlt = new LinkedHashSet<>();
   private final Liste liste = new Liste();
   private String meldung = "";

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Neue Gruppe", s::zurueck) + 6;
      this.name.zeichnen(z, z.x + 8, y, z.b - 16, 15);
      y += 21;
      int max = 9;
      z.text("Mitglieder " + this.gewaehlt.size() + "/" + max, z.x + 8, y, -7434605);
      boolean bereit = !this.name.text().isBlank() && !this.gewaehlt.isEmpty();
      int kb = z.font.width("Erstellen") + 14;
      z.knopf(z.x + z.b - 8 - kb, y - 3, kb, 14, "Erstellen", bereit ? -16087809 : -13882322, () -> this.erstellen(s));
      y += 14;
      if (!this.meldung.isEmpty()) {
         z.text(z.gekuerzt(this.meldung, z.b - 16), z.x + 8, y, -47814);
         y += 11;
      }

      int zy = this.liste.beginnen(z, y, z.y + z.h - 12);

      for (Kontakt k : HandyMod.zustand().kontakte()) {
         if (k.status() == KontaktStatus.GEGENSEITIG) {
            if (this.liste.sichtbar(zy, 22)) {
               boolean an = this.gewaehlt.contains(k.uuid());
               if (z.ueber(z.x, zy, z.b, 22)) {
                  z.rechteck(z.x, zy, z.b, 22, -14935010);
               }

               z.avatar(k.uuid(), k.name(), z.x + 16, zy + 11, 8);
               z.text(z.gekuerzt(k.name(), z.b - 50), z.x + 30, zy + 7, -1);
               z.kreis(z.x + z.b - 12, zy + 11, 5.0F, an ? -16087809 : -13092806);
               if (!an) {
                  z.kreis(z.x + z.b - 12, zy + 11, 4.0F, -16777216);
               }

               z.klickbar(z.x, zy, z.b, 22, () -> {
                  if (!this.gewaehlt.remove(k.uuid())) {
                     if (this.gewaehlt.size() < max) {
                        this.gewaehlt.add(k.uuid());
                     } else {
                        this.meldung = "Höchstens 10 Leute pro Gruppe";
                     }
                  }
               });
            }

            zy += 22;
         }
      }

      this.liste.beenden(z, zy);
   }

   private void erstellen(HandyAnzeige s) {
      if (this.name.text().isBlank()) {
         this.meldung = "Gib der Gruppe einen Namen";
      } else if (this.gewaehlt.isEmpty()) {
         this.meldung = "Wähle mindestens einen Kontakt";
      } else {
         UUID id = UUID.randomUUID();
         if (!HandyMod.senden(new GruppeErstellen(id, this.name.text().strip(), List.copyOf(this.gewaehlt)))) {
            this.meldung = "Kein Netz – versuch es gleich nochmal";
         } else {
            s.home();
            s.oeffne(new ChatListeSeite());
            s.oeffne(new ChatSeite(id));
         }
      }
   }

   @Override
   public boolean taste(int taste, int mods, HandyAnzeige s) {
      if (!Tastatur.enter(taste)) {
         return this.name.taste(taste, mods);
      }

      this.erstellen(s);
      return true;
   }

   @Override
   public boolean zeichen(String c, HandyAnzeige s) {
      return this.name.fokus() && this.name.zeichen(c);
   }

   @Override
   public boolean textAktiv() {
      return this.name.fokus();
   }

   @Override
   public void fokusLoesen() {
      this.name.fokus(false);
   }

   @Override
   public boolean rad(double dy, HandyAnzeige s) {
      this.liste.rad(dy);
      return true;
   }
}
