package de.ja45.handy.mod;

import java.io.InputStream;
import java.util.Properties;

final class Standard {
   private Standard() {
   }

   static void ergaenzen(ModEinstellungen e) {
      Properties p = new Properties();

      try (InputStream in = Standard.class.getResourceAsStream("/handymod-standard.properties")) {
         if (in != null) {
            p.load(in);
         }
      } catch (Exception ex) {
         HandyMod.LOG.warn("[Handy] Standardwerte nicht lesbar", ex);
      }

      boolean geaendert = false;
      if (e.adresse.isBlank()) {
         e.adresse = p.getProperty("adresse", "").strip();
         e.fingerabdruck = p.getProperty("fingerabdruck", "").strip();
         geaendert = true;
      }

      if (geaendert) {
         e.speichern();
      }
   }
}
