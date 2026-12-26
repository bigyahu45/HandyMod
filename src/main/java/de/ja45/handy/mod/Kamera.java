package de.ja45.handy.mod;

import com.mojang.blaze3d.platform.NativeImage;
import de.ja45.handy.kern.Zuschnitt;
import de.ja45.handy.mod.ui.Gehaeuse;
import de.ja45.handy.mod.ui.Zeichner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

public final class Kamera {
   private static final DateTimeFormatter NAME = DateTimeFormatter.ofPattern("'foto_'yyyyMMdd_HHmmss");
   private static int phase;
   private static boolean warVersteckt;
   private static Gehaeuse.Bereich sucher;
   private static double skala;
   private static long blitz;
   private static long ausgeloest;

   private Kamera() {
   }

   public static Path ordner() {
      Path p = HandyMod.ordner().resolve("fotos");

      try {
         Files.createDirectories(p);
      } catch (IOException var2) {
      }

      return p;
   }

   public static boolean laeuft() {
      return phase != 0;
   }

   public static long blitz() {
      return blitz;
   }

   public static void ausloesen(Gehaeuse.Bereich bereich) {
      if (phase == 0 && bereich != null) {
         Minecraft mc = Minecraft.getInstance();
         sucher = bereich;
         skala = Zeichner.skala();
         warVersteckt = mc.gui.hud.isHidden();
         verstecken(mc, true);
         ausgeloest = System.currentTimeMillis();
         phase = 1;
      }
   }

   static void tick() {
      if (phase == 1) {
         phase = 2;
      } else {
         if (phase == 2 && System.currentTimeMillis() - ausgeloest >= 120L) {
            Minecraft mc = Minecraft.getInstance();

            try {
               Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), Kamera::speichern);
            } catch (Throwable t) {
               HandyMod.LOG.warn("[Handy] Foto fehlgeschlagen", t);
            }

            verstecken(mc, warVersteckt);
            phase = 0;
            blitz = System.currentTimeMillis();
            Toene.spielen("tropfen");
         }
      }
   }

   /** Alle Anzeigen aus oder an (wie F1). */
   private static void verstecken(Minecraft mc, boolean versteckt) {
      if (mc.gui.hud.isHidden() != versteckt) {
         mc.gui.hud.toggle();
      }
   }

   private static void speichern(NativeImage bild) {
      try (bild) {
         Zuschnitt z = Zuschnitt.ausSucher(sucher.x(), sucher.y(), sucher.b(), sucher.h(), skala, bild.getWidth(), bild.getHeight());

         try (NativeImage aus = new NativeImage(z.b(), z.h(), false)) {
            for (int y = 0; y < z.h(); y++) {
               for (int x = 0; x < z.b(); x++) {
                  aus.setPixel(x, y, bild.getPixel(z.x() + x, z.y() + y));
               }
            }

            Path datei = ordner().resolve(LocalDateTime.now().format(NAME) + ".png");
            aus.writeToFile(datei);
            HandyMod.LOG.info("[Handy] Foto gespeichert: {}", datei.getFileName());
         }
      } catch (Exception e) {
         HandyMod.LOG.warn("[Handy] Foto konnte nicht gespeichert werden", e);
      }
   }
}
