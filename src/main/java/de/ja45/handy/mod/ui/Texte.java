package de.ja45.handy.mod.ui;

import de.ja45.handy.kern.ChatEintrag;
import de.ja45.handy.kern.HandyZustand;
import de.ja45.handy.kern.Verbindungsstatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Texte {
   private static final DateTimeFormatter UHR = DateTimeFormatter.ofPattern("HH:mm");
   private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.");
   private static final DateTimeFormatter TAG = DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMAN);

   private Texte() {
   }

   public static String ereignis(HandyZustand z, ChatEintrag e) {
      boolean ich = z.ich().map(u -> u.equals(e.von())).orElse(false);
      String wer = ich ? "Du" : z.name(e.von());
      String hat = ich ? "hast" : "hat";

      return switch (e.ereignis()) {
         case "erstellt" -> wer + " " + hat + " die Gruppe „" + e.text() + "“ erstellt";
         case "hinzugefuegt" -> wer + " " + hat + " " + e.text() + " hinzugefügt";
         case "entfernt" -> wer + " " + hat + " " + e.text() + " entfernt";
         case "ausgetreten" -> (ich ? "Du bist" : e.text() + " ist") + " ausgetreten";
         case "umbenannt" -> wer + " " + hat + " die Gruppe in „" + e.text() + "“ umbenannt";
         default -> e.text();
      };
   }

   public static String vorschau(HandyZustand z, ChatEintrag e, boolean gruppe) {
      if (e.ereignis() != null) {
         return ereignis(z, e);
      } else {
         String t = e.text().replace('\n', ' ');
         if (e.eigen()) {
            return "Du: " + t;
         } else {
            return gruppe ? z.name(e.von()) + ": " + t : t;
         }
      }
   }

   public static String zeitKurz(long millis) {
      ZonedDateTime dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault());
      return dt.toLocalDate().equals(LocalDate.now()) ? dt.format(UHR) : dt.format(DATUM);
   }

   public static String zeitTrenner(long millis) {
      ZonedDateTime dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault());
      String tag = dt.toLocalDate().equals(LocalDate.now()) ? "Heute" : dt.format(DATUM);
      return tag + " " + dt.format(UHR);
   }

   public static String status(Verbindungsstatus s) {
      return switch (s) {
         case VERBUNDEN -> "Verbunden";
         case VERBINDET -> "Verbindet …";
         case KEIN_NETZ -> "Kein Netz";
         case NICHT_FREIGESCHALTET -> "Nicht freigeschaltet";
         case ANMELDUNG_FEHLGESCHLAGEN -> "Anmeldung fehlgeschlagen";
         case ZERTIFIKAT_FALSCH -> "Falscher Server";
         case VERSION_FALSCH -> "Version passt nicht";
         case ANDERSWO_ANGEMELDET -> "Woanders angemeldet";
         default -> throw new MatchException(null, null);
      };
   }

   public static String statusLang(Verbindungsstatus s) {
      return switch (s) {
         case VERBUNDEN -> "Verbunden.";
         case VERBINDET -> "Verbinde …";
         case KEIN_NETZ -> "Kein Netz – der Handy-Server ist nicht erreichbar. Läuft er, und bist du im richtigen Netz?";
         case NICHT_FREIGESCHALTET -> "Nicht freigeschaltet – frag den Server-Besitzer, dich in freigeschaltet.txt einzutragen.";
         case ANMELDUNG_FEHLGESCHLAGEN -> "Anmeldung bei Mojang fehlgeschlagen. Starte Minecraft neu.";
         case ZERTIFIKAT_FALSCH -> "Achtung: Das ist ein anderer Server als beim letzten Mal. Adresse prüfen; wenn alles stimmt, Adresse neu speichern.";
         case VERSION_FALSCH -> "Deine Mod-Version passt nicht zum Handy-Server. Hol dir die neue Mod.";
         case ANDERSWO_ANGEMELDET -> "Du bist mit diesem Konto auf einem anderen PC angemeldet. Tippe auf „Erneut verbinden“, um es hier zu benutzen.";
         default -> throw new MatchException(null, null);
      };
   }

   public static String datumLang() {
      return LocalDate.now().format(TAG);
   }
}
