package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.Tastatur;
import de.ja45.handy.kern.HandyZustand;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.Eingabe;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import de.ja45.handy.protokoll.Gruppe;
import de.ja45.handy.protokoll.Mitglied;
import de.ja45.handy.protokoll.Paket;
import de.ja45.handy.protokoll.Paket.GruppeEntfernen;
import de.ja45.handy.protokoll.Paket.GruppeHinzufuegen;
import de.ja45.handy.protokoll.Paket.GruppeUmbenennen;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GruppenInfoSeite implements Seite {
   private final UUID gruppe;
   private final Eingabe neuerName = new Eingabe(40, "Neuer Name");
   private final Liste liste = new Liste();
   private boolean umbenennen;
   private UUID entfernenBestaetigen;
   private boolean verlassenBestaetigen;
   private String meldung = "";

   public GruppenInfoSeite(UUID gruppe) {
      this.gruppe = gruppe;
   }

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      HandyZustand zu = HandyMod.zustand();
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Gruppeninfo", s::zurueck) + 6;
      Optional<Gruppe> og = zu.gruppe(this.gruppe);
      if (og.isEmpty()) {
         z.textMitte(z.gekuerzt("Du bist nicht mehr in dieser Gruppe", z.b - 10), z.x + z.b / 2, y + 20, -7434605);
      } else {
         Gruppe g = og.get();
         UUID ich = (UUID)zu.ich().orElse(null);
         boolean binErsteller = g.ersteller().equals(ich);
         int mitte = z.x + z.b / 2;
         if (this.umbenennen) {
            this.neuerName.zeichnen(z, z.x + 8, y, z.b - 60, 15);
            z.knopf(z.x + z.b - 48, y, 40, 15, "OK", -16087809, this::umbenennenSenden);
            y += 22;
         } else {
            z.textMitte(z.gekuerzt(g.name(), z.b - 16), mitte, y + 2, -1);
            y += 13;
            String link = "Umbenennen";
            z.link(link, mitte - z.font.width(link) / 2, y, -16087809, () -> {
               this.umbenennen = true;
               this.neuerName.setzen(g.name());
               this.neuerName.fokus(true);
            });
            y += 14;
         }

         if (!this.meldung.isEmpty()) {
            z.textMitte(z.gekuerzt(this.meldung, z.b - 10), mitte, y, -47814);
            y += 11;
         }

         z.text("Mitglieder " + g.mitglieder().size() + "/10", z.x + 8, y, -7434605);
         y += 11;
         int zy = this.liste.beginnen(z, y, z.y + z.h - 12);

         for (Mitglied m : g.mitglieder()) {
            if (this.liste.sichtbar(zy, 22)) {
               z.avatar(m.uuid(), m.name(), z.x + 16, zy + 11, 8);
               String n = m.uuid().equals(ich) ? m.name() + " (du)" : m.name();
               int platzName = z.b - 30 - 8 - (binErsteller && !m.uuid().equals(ich) ? z.font.width("Entfernen") + 6 : 0);
               z.text(z.gekuerzt(n, platzName), z.x + 30, zy + 3, -1);
               if (m.uuid().equals(g.ersteller())) {
                  z.text("Ersteller", z.x + 30, zy + 12, -7434605);
               }

               if (binErsteller && !m.uuid().equals(ich)) {
                  boolean sicher = m.uuid().equals(this.entfernenBestaetigen);
                  String t = sicher ? "Sicher?" : "Entfernen";
                  z.link(t, z.x + z.b - 8 - z.font.width(t), zy + 3, -47814, () -> {
                     if (sicher) {
                        this.senden(new GruppeEntfernen(this.gruppe, m.uuid()));
                        this.entfernenBestaetigen = null;
                     } else {
                        this.entfernenBestaetigen = m.uuid();
                     }
                  });
               }
            }

            zy += 22;
         }

         zy += 6;
         if (g.mitglieder().size() < 10) {
            Set<UUID> drin = new HashSet<>();
            g.mitglieder().forEach(mx -> drin.add(mx.uuid()));
            z.link(
               "+ Mitglied hinzufügen",
               z.x + 8,
               zy,
               -16087809,
               () -> s.oeffne(new KontaktAuswahlSeite("Hinzufügen", drin, u -> this.senden(new GruppeHinzufuegen(this.gruppe, u))))
            );
            zy += 16;
         }

         String verlassen = this.verlassenBestaetigen ? "Wirklich verlassen?" : "Gruppe verlassen";
         z.link(verlassen, z.x + 8, zy, -47814, () -> {
            if (this.verlassenBestaetigen && ich != null) {
               if (this.senden(new GruppeEntfernen(this.gruppe, ich))) {
                  s.zurueck();
               }
            } else {
               this.verlassenBestaetigen = true;
            }
         });
         zy += 16;
         this.liste.beenden(z, zy);
      }
   }

   private boolean senden(Paket p) {
      boolean ok = HandyMod.senden(p);
      this.meldung = ok ? "" : "Kein Netz";
      return ok;
   }

   private void umbenennenSenden() {
      if (!this.neuerName.text().isBlank()) {
         if (this.senden(new GruppeUmbenennen(this.gruppe, this.neuerName.text().strip()))) {
            this.umbenennen = false;
         }
      }
   }

   @Override
   public boolean taste(int taste, int mods, HandyAnzeige s) {
      if (!this.umbenennen) {
         return false;
      }

      if (!Tastatur.enter(taste)) {
         return this.neuerName.taste(taste, mods);
      }

      this.umbenennenSenden();
      return true;
   }

   @Override
   public boolean zeichen(String c, HandyAnzeige s) {
      return this.umbenennen && this.neuerName.zeichen(c);
   }

   @Override
   public boolean textAktiv() {
      return this.umbenennen && this.neuerName.fokus();
   }

   @Override
   public void fokusLoesen() {
      this.neuerName.fokus(false);
   }

   @Override
   public boolean rad(double dy, HandyAnzeige s) {
      this.liste.rad(dy);
      return true;
   }
}
