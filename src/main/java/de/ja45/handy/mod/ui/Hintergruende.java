package de.ja45.handy.mod.ui;

import com.mojang.blaze3d.platform.NativeImage;
import de.ja45.handy.mod.Grafik;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.Kamera;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class Hintergruende {
   private static final List<String> STANDARD = List.of("standard_1", "standard_2", "standard_3");
   private static final int STANDARD_B = 540;
   private static final int STANDARD_H = 1170;
   private static final Map<String, Optional<Bilder.Textur>> cache = new HashMap<>();
   private static final Map<Path, Boolean> lesbar = new HashMap<>();
   private static final int VORSCHAU_SEITE = 512;
   /** Deutlich mehr, als gleichzeitig zu sehen sind. */
   private static final int VORSCHAU_MAX = 60;
   private static final Map<String, Vorschau> vorschau = new LinkedHashMap<>(16, 0.75F, true);
   private static final ExecutorService LADER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "HandyMod-Vorschau");
      t.setDaemon(true);
      return t;
   });
   private static int nummer;

   private static final class Vorschau {
      private Bilder.Textur textur;
      private boolean fertig;
      private volatile boolean weg;
   }

   private Hintergruende() {
   }

   public static Path ordner() {
      Path p = HandyMod.ordner().resolve("hintergruende");

      try {
         Files.createDirectories(p);
      } catch (IOException var2) {
      }

      return p;
   }

   public static List<String> verfuegbar() {
      List<String> l = new ArrayList<>(STANDARD);

      try (Stream<Path> s = Files.list(ordner())) {
         s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g)$"))
            .filter(Hintergruende::istLesbar)
            .map(p -> "datei:" + p.getFileName())
            .sorted()
            .forEach(l::add);
      } catch (IOException var9) {
      }

      try (Stream<Path> s = Files.list(Kamera.ordner())) {
         s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
            .map(p -> "foto:" + p.getFileName())
            .sorted(Comparator.reverseOrder())
            .forEach(l::add);
      } catch (IOException var7) {
      }

      return l;
   }

   public static String name(String id) {
      if (id.startsWith("datei:")) {
         return id.substring(6);
      }

      if (id.startsWith("foto:")) {
         return "Foto";
      }

      int i = STANDARD.indexOf(id);
      return i >= 0 ? "Standard " + (i + 1) : id;
   }

   public static void neuLaden() {
      cache.forEach((id, t) -> {
         if (!STANDARD.contains(id)) {
            t.ifPresent(x -> Bilder.freigeben(x.id()));
         }
      });
      cache.keySet().removeIf(id -> !STANDARD.contains(id));
      vorschau.values().forEach(Hintergruende::wegwerfen);
      vorschau.clear();
      lesbar.clear();
   }

   /**
    * Kleines Bild für Übersichten. Es wird nebenbei geladen, bis dahin ist die Fläche grau: Ein Dutzend Fotos auf einmal zu
    * laden hält das Spiel sonst deutlich an.
    */
   public static void vorschau(Zeichner z, String id, int x, int y, int b, int h) {
      Path p = pfad(id);
      if (p == null) {
         zeichnen(z, id, x, y, b, h);
         return;
      }

      Vorschau v = vorschau.get(id);
      if (v == null) {
         v = laden(p);
         vorschau.put(id, v);
         if (vorschau.size() > VORSCHAU_MAX) {
            Iterator<Vorschau> alte = vorschau.values().iterator();
            wegwerfen(alte.next());
            alte.remove();
         }
      }

      if (v.textur != null) {
         malen(z, v.textur, x, y, b, h);
      } else if (v.fertig) {
         zeichnen(z, STANDARD.get(0), x, y, b, h);
      } else {
         z.rechteck(x, y, b, h, -14935010);
      }
   }

   private static Vorschau laden(Path p) {
      Vorschau v = new Vorschau();
      LADER.execute(() -> {
         NativeImage bild = v.weg ? null : Bilder.lesen(p, VORSCHAU_SEITE);
         Minecraft.getInstance().execute(() -> {
            v.fertig = true;
            if (bild == null) {
               return;
            }

            if (v.weg) {
               bild.close();
            } else {
               v.textur = Bilder.anmelden("vorschau_" + ++nummer, bild);
            }
         });
      });
      return v;
   }

   private static void wegwerfen(Vorschau v) {
      v.weg = true;
      if (v.textur != null) {
         Bilder.freigeben(v.textur.id());
         v.textur = null;
      }
   }

   /** Datei zu einer Kennung oder {@code null} bei mitgelieferten Bildern. */
   private static Path pfad(String id) {
      return id.startsWith("foto:") ? Kamera.ordner().resolve(id.substring(5)) : id.startsWith("datei:") ? ordner().resolve(id.substring(6)) : null;
   }

   public static void zeichnen(Zeichner z, String id, int x, int y, int b, int h) {
      Optional<Bilder.Textur> t = textur(id);
      if (t.isEmpty() && !id.equals(STANDARD.get(0))) {
         t = textur(STANDARD.get(0));
      }

      if (t.isEmpty()) {
         z.rechteck(x, y, b, h, -15000774);
      } else {
         malen(z, t.get(), x, y, b, h);
      }
   }

   /** Breite geteilt durch Höhe des Bildes, oder {@code sonst}, wenn es sich nicht laden lässt. */
   public static float verhaeltnis(String id, float sonst) {
      return textur(id).filter(t -> t.b() > 0 && t.h() > 0).map(t -> (float)t.b() / t.h()).orElse(sonst);
   }

   /** Füllt die Fläche, Überstehendes wird gleichmäßig abgeschnitten. */
   private static void malen(Zeichner z, Bilder.Textur tex, int x, int y, int b, int h) {
      float ziel = (float)b / h;
      float quelle = (float)tex.b() / tex.h();
      int uB = tex.b();
      int vH = tex.h();
      float u = 0.0F;
      float v = 0.0F;
      if (quelle > ziel) {
         uB = Math.round(tex.h() * ziel);
         u = (tex.b() - uB) / 2.0F;
      } else {
         vH = Math.round(tex.b() / ziel);
         v = (tex.h() - vH) / 2.0F;
      }

      z.g.blit(Grafik.TEXTUR, tex.id(), x, y, u, v, b, h, uB, vH, tex.b(), tex.h());
   }

   private static Optional<Bilder.Textur> textur(String id) {
      return cache.computeIfAbsent(id, k -> {
         if (STANDARD.contains(k)) {
            Identifier tid = HandyMod.id("textures/hintergrund/" + k + ".png");
            return Optional.of(new Bilder.Textur(tid, 540, 1170));
         }

         Path p = pfad(k);
         if (p == null || !Files.exists(p)) {
            return Optional.empty();
         }

         String name = "hintergrund_" + Integer.toHexString(k.hashCode());
         return Optional.ofNullable(Bilder.laden(p, name, 1440));
      });
   }

   private static boolean istLesbar(Path p) {
      return lesbar.computeIfAbsent(p, x -> {
         try (ImageInputStream in = ImageIO.createImageInputStream(x.toFile())) {
            if (in == null) {
               return false;
            }

            Iterator<ImageReader> r = ImageIO.getImageReaders(in);
            if (!r.hasNext()) {
               return false;
            }

            ImageReader leser = r.next();

            try {
               leser.setInput(in);
               return leser.getWidth(0) > 0 && leser.getHeight(0) > 0;
            } finally {
               leser.dispose();
            }
         } catch (Exception e) {
            return false;
         }
      });
   }
}
