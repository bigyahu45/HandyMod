package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.Kamera;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Hintergruende;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class FotosSeite implements Seite {
   private final Liste liste = new Liste();
   private List<Path> fotos = List.of();
   private FileTime stand;
   private long gelesen;

   /** Die Liste wird nur neu gelesen, wenn sich im Ordner etwas getan hat (und zur Sicherheit jede Sekunde). */
   private List<Path> aktuelle() {
      FileTime jetzt = null;

      try {
         jetzt = Files.getLastModifiedTime(Kamera.ordner());
      } catch (IOException e) {
      }

      long zeit = System.currentTimeMillis();
      if (jetzt == null || !jetzt.equals(this.stand) || zeit - this.gelesen > 1000L) {
         this.stand = jetzt;
         this.gelesen = zeit;
         this.fotos = fotos();
      }

      return this.fotos;
   }

   static List<Path> fotos() {
      try (Stream<Path> s = Files.list(Kamera.ordner())) {
         return s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
            .sorted(Comparator.<Path, String>comparing(p -> p.getFileName().toString()).reversed())
            .toList();
      } catch (IOException e) {
         return List.of();
      }
   }

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int y = z.y + z.kopf("Fotos", s::zurueck) + 4;
      List<Path> fotos = this.aktuelle();
      if (fotos.isEmpty()) {
         z.textMitte(z.gekuerzt("Noch keine Fotos", z.b - 10), z.x + z.b / 2, y + 30, -7434605);
      } else {
         int spalten = 3;
         int abstand = 2;
         int kb = (z.b - (spalten - 1) * abstand) / spalten;
         int kh = Math.round(kb * 4.0F / 3.0F);
         int zy = this.liste.beginnen(z, y, z.y + z.h - 10);

         for (int i = 0; i < fotos.size(); i++) {
            Path p = fotos.get(i);
            int fx = z.x + i % spalten * (kb + abstand);
            int fy = zy + i / spalten * (kh + abstand);
            if (this.liste.sichtbar(fy, kh)) {
               Hintergruende.vorschau(z, "foto:" + p.getFileName(), fx, fy, kb, kh);
               z.klickbar(fx, fy, kb, kh, () -> s.oeffne(new FotoSeite(p)));
            }
         }

         this.liste.beenden(z, zy + (fotos.size() + spalten - 1) / spalten * (kh + abstand));
      }
   }

   @Override
   public boolean rad(double dy, HandyAnzeige s) {
      this.liste.rad(dy);
      return true;
   }
}
