package de.ja45.handy.mod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import de.ja45.handy.mod.ui.Gehaeuse;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

public final class ModEinstellungen {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   public static final float GROESSE_MIN = 0.7F;
   public static final float GROESSE_MAX = 1.3F;
   public String adresse = "";
   public String fingerabdruck = "";
   public String hintergrundSperr = "standard_1";
   public String hintergrundStart = "standard_2";
   public boolean nichtStoeren = false;
   public float lautstaerke = 1.0F;
   public float groesse = 1.0F;
   public String modell = "insel";
   public int farbe = -14935010;
   public String position = "rechts";
   public boolean wippen = true;
   public String bedienen = "halten";
   public String tonNachricht = "glas";
   public String tonAnruf = "welle";
   /** Glatte Schrift auf dem Handy statt Minecrafts Pixelschrift. */
   public boolean glatteSchrift = true;
   /** Das Handy doppelt so fein zeichnen und dann verkleinern: glatte Kanten, kostet etwas Leistung. */
   public boolean feinesBild = true;
   private transient Path datei;

   public static ModEinstellungen laden(Path datei) {
      ModEinstellungen e = null;
      if (Files.exists(datei)) {
         try (Reader r = Files.newBufferedReader(datei, StandardCharsets.UTF_8)) {
            e = (ModEinstellungen)GSON.fromJson(r, ModEinstellungen.class);
         } catch (RuntimeException | IOException ex) {
            HandyMod.LOG.warn("[Handy] einstellungen.json ist kaputt, Standardwerte werden benutzt");
         }
      }

      if (e == null) {
         e = new ModEinstellungen();
      }

      e.datei = datei;
      e.pruefen();
      return e;
   }

   private void pruefen() {
      if (this.adresse == null) {
         this.adresse = "";
      }

      if (this.fingerabdruck == null) {
         this.fingerabdruck = "";
      }

      if (this.hintergrundSperr == null) {
         this.hintergrundSperr = "standard_1";
      }

      if (this.hintergrundStart == null) {
         this.hintergrundStart = "standard_2";
      }

      if (this.modell == null || !List.of(Gehaeuse.MODELLE).contains(this.modell)) {
         this.modell = "insel";
      }

      if (this.position == null || !List.of("rechts", "mitte", "links").contains(this.position)) {
         this.position = "rechts";
      }

      if (this.bedienen == null || !List.of("halten", "umschalten").contains(this.bedienen)) {
         this.bedienen = "halten";
      }

      if (this.tonNachricht == null || this.tonNachricht.isBlank()) {
         this.tonNachricht = "glas";
      }

      if (this.tonAnruf == null || this.tonAnruf.isBlank()) {
         this.tonAnruf = "welle";
      }

      if (this.farbe >>> 24 == 0) {
         this.farbe = -14935010;
      }

      this.lautstaerke = Math.max(0.0F, Math.min(1.0F, this.lautstaerke));
      this.groesse = Math.max(0.7F, Math.min(1.3F, this.groesse));
   }

   public void speichern() {
      this.pruefen();

      try {
         Files.createDirectories(this.datei.getParent());
         Path tmp = this.datei.resolveSibling(this.datei.getFileName() + ".tmp");
         Files.writeString(tmp, GSON.toJson(this), StandardCharsets.UTF_8);
         Files.move(tmp, this.datei, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (IOException ex) {
         HandyMod.LOG.warn("[Handy] Einstellungen konnten nicht gespeichert werden", ex);
      }
   }

   public String host() {
      int i = this.adresse.lastIndexOf(58);
      return i > 0 ? this.adresse.substring(0, i).strip() : this.adresse.strip();
   }

   public int port() {
      int i = this.adresse.lastIndexOf(58);
      if (i > 0) {
         try {
            return Integer.parseInt(this.adresse.substring(i + 1).strip());
         } catch (NumberFormatException var3) {
         }
      }

      return 25590;
   }
}
