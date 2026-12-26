package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.Tastatur;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.Eingabe;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import de.ja45.handy.protokoll.Kontakt;
import de.ja45.handy.protokoll.KontaktStatus;
import de.ja45.handy.protokoll.Paket;
import de.ja45.handy.protokoll.Paket.KontaktEntfernen;
import de.ja45.handy.protokoll.Paket.KontaktHinzufuegen;
import java.util.List;
import java.util.UUID;
import net.minecraft.util.FormattedCharSequence;

public final class KontakteSeite implements Seite {
   private final Eingabe name = new Eingabe(16, "Minecraft-Name");
   private final Liste liste = new Liste();
   private String meldung = "";
   private int meldungFarbe = -7434605;
   private UUID entfernenBestaetigen;

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      HandyMod.zustand().nimmFehler().ifPresent(this::fehler);
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Kontakte", s::zurueck) + 6;
      this.name.zeichnen(z, z.x + 8, y, z.b - 40, 15);
      z.knopf(z.x + z.b - 28, y, 20, 15, "+", -16087809, this::hinzufuegen);
      y += 19;
      if (!this.meldung.isEmpty()) {
         for (FormattedCharSequence zeile : z.umbrechen(this.meldung, z.b - 16)) {
            z.zeile(zeile, z.x + 8, y, this.meldungFarbe);
            y += 10;
         }
      }

      y += 2;
      List<Kontakt> alle = HandyMod.zustand().kontakte();
      int zy = this.liste.beginnen(z, y, z.y + z.h - 12);
      zy = this.abschnitt(z, zy, "Anfragen", alle, KontaktStatus.ANFRAGE);
      zy = this.abschnitt(z, zy, "Kontakte", alle, KontaktStatus.GEGENSEITIG);
      zy = this.abschnitt(z, zy, "Gesendet", alle, KontaktStatus.ANGEFRAGT);
      this.liste.beenden(z, zy);
   }

   private int abschnitt(Zeichner z, int y, String titel, List<Kontakt> alle, KontaktStatus status) {
      List<Kontakt> l = alle.stream().filter(kx -> kx.status() == status).toList();
      if (l.isEmpty()) {
         return y;
      }

      z.text(titel, z.x + 8, y + 2, -7434605);
      y += 13;

      for (Kontakt k : l) {
         if (this.liste.sichtbar(y, 22)) {
            this.zeile(z, y, k);
         }

         y += 22;
      }

      return y + 4;
   }

   private void zeile(Zeichner z, int y, Kontakt k) {
      z.avatar(k.uuid(), k.name(), z.x + 16, y + 11, 8);
      int rechts = z.x + z.b - 8;
      switch (k.status()) {
         case ANFRAGE:
            z.knopf(rechts - 30, y + 4, 30, 14, "Nein", -13882322, () -> this.senden(new KontaktEntfernen(k.uuid()), ""));
            z.knopf(rechts - 64, y + 4, 32, 14, "Ja", -13577896, () -> this.senden(new KontaktHinzufuegen(k.name()), ""));
            z.text(z.gekuerzt(k.name(), z.b - 110), z.x + 30, y + 7, -1);
            break;
         case GEGENSEITIG: {
            z.text(z.gekuerzt(k.name(), z.b - 100), z.x + 30, y + 7, -1);
            if (k.online()) {
               z.kreis(z.x + 34 + z.font.width(z.gekuerzt(k.name(), z.b - 100)), y + 11, 2.0F, -13577896);
            }

            boolean sicher = k.uuid().equals(this.entfernenBestaetigen);
            String t = sicher ? "Sicher?" : "Entfernen";
            z.link(t, rechts - z.font.width(t), y + 7, -47814, () -> {
               if (sicher) {
                  this.senden(new KontaktEntfernen(k.uuid()), "");
                  this.entfernenBestaetigen = null;
               } else {
                  this.entfernenBestaetigen = k.uuid();
               }
            });
            break;
         }
         case ANGEFRAGT: {
            z.text(z.gekuerzt(k.name(), z.b - 110), z.x + 30, y + 7, -7434605);
            String t = "Zurückziehen";
            z.link(t, rechts - z.font.width(t), y + 7, -7434605, () -> this.senden(new KontaktEntfernen(k.uuid()), ""));
         }
      }
   }

   private void hinzufuegen() {
      String n = this.name.text().strip();
      if (!n.isEmpty()) {
         if (this.senden(new KontaktHinzufuegen(n), "Anfrage an " + n + " gesendet. Sobald " + n + " dich auch hinzufügt, könnt ihr schreiben.")) {
            this.name.leeren();
         }
      }
   }

   private boolean senden(Paket p, String erfolg) {
      if (!HandyMod.senden(p)) {
         this.meldung = "Kein Netz – der Handy-Server ist gerade nicht erreichbar.";
         this.meldungFarbe = -47814;
         return false;
      } else {
         this.meldung = erfolg;
         this.meldungFarbe = -7434605;
         return true;
      }
   }

   private void fehler(String grund) {
      this.meldungFarbe = -47814;

      this.meldung = switch (grund) {
         case "unbekannt" -> "Diesen Spieler gibt es auf dem Handy-Server noch nicht. Er muss die Mod einmal benutzt haben.";
         case "selbst" -> "Das bist du selbst.";
         default -> "Das hat nicht geklappt (" + grund + ").";
      };
   }

   @Override
   public boolean taste(int taste, int mods, HandyAnzeige s) {
      if (!Tastatur.enter(taste)) {
         return this.name.taste(taste, mods);
      }

      this.hinzufuegen();
      return true;
   }

   @Override
   public boolean zeichen(String c, HandyAnzeige s) {
      return this.name.fokus() && this.name.zeichen(c.replaceAll("[^A-Za-z0-9_]", ""));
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
