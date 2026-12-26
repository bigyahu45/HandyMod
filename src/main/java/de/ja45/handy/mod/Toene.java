package de.ja45.handy.mod;

import de.ja45.handy.kern.Tonliste;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import org.lwjgl.openal.AL10;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;

public final class Toene {
   public static final List<String> MITGELIEFERT = List.of("glas", "puls", "tropfen", "welle");
   private static final List<int[]> laufend = new ArrayList<>();

   private Toene() {
   }

   public static Path ordner() {
      Path p = HandyMod.ordner().resolve("toene");

      try {
         Files.createDirectories(p);
      } catch (IOException var2) {
      }

      return p;
   }

   public static List<String> liste() {
      return Tonliste.liste(MITGELIEFERT, ordner());
   }

   public static void nachricht() {
      spielen(HandyMod.einstellungen().tonNachricht);
   }

   public static void spielen(String id) {
      float lautstaerke = HandyMod.einstellungen().lautstaerke;
      if (!(lautstaerke <= 0.0F)) {
         try {
            byte[] daten = laden(id);
            if (daten == null) {
               daten = laden(MITGELIEFERT.get(0));
            }

            if (daten == null) {
               return;
            }

            openAl(daten, lautstaerke);
         } catch (Throwable t) {
            HandyMod.LOG.warn("[Handy] Ton über OpenAL nicht abspielbar ({}), nehme Minecraft-Sound", t.toString());
            String fallback = MITGELIEFERT.contains(id) ? id : MITGELIEFERT.get(0);
            SoundEvent e = SoundEvent.createVariableRangeEvent(HandyMod.id("toene." + fallback));
            Minecraft.getInstance().getSoundManager().play(Fassung.klang(e, 1.0F, lautstaerke));
         }
      }
   }

   static void aufraeumen() {
      if (!laufend.isEmpty()) {
         laufend.removeIf(q -> {
            if (AL10.alGetSourcei(q[0], 4112) == 4114) {
               return false;
            }

            AL10.alDeleteSources(q[0]);
            AL10.alDeleteBuffers(q[1]);
            return true;
         });
      }
   }

   private static byte[] laden(String id) throws IOException {
      if (id.startsWith("datei:")) {
         Path p = ordner().resolve(id.substring(6));
         return Files.isRegularFile(p) ? Files.readAllBytes(p) : null;
      }

      try (InputStream in = Toene.class.getResourceAsStream("/assets/handymod/sounds/toene/" + id + ".ogg")) {
         return in == null ? null : in.readAllBytes();
      }
   }

   private static void openAl(byte[] daten, float lautstaerke) {
      ByteBuffer puffer = MemoryUtil.memAlloc(daten.length);

      try {
         MemoryStack stack = MemoryStack.stackPush();

         try {
            puffer.put(daten).flip();
            IntBuffer kanaele = stack.mallocInt(1);
            IntBuffer rate = stack.mallocInt(1);
            AL10.alGetError();
            ShortBuffer pcm = STBVorbis.stb_vorbis_decode_memory(puffer, kanaele, rate);
            if (pcm == null) {
               throw new IllegalStateException("keine gültige OGG-Datei");
            }

            try {
               int format = kanaele.get(0) == 1 ? 4353 : 4355;
               int buffer = AL10.alGenBuffers();
               AL10.alBufferData(buffer, format, pcm, rate.get(0));
               int quelle = AL10.alGenSources();
               laufend.add(new int[]{quelle, buffer});
               AL10.alSourcei(quelle, 4105, buffer);
               AL10.alSourcei(quelle, 514, 1);
               AL10.alSource3f(quelle, 4100, 0.0F, 0.0F, 0.0F);
               AL10.alSourcef(quelle, 4106, lautstaerke);
               AL10.alSourcePlay(quelle);
               if (AL10.alGetError() != 0) {
                  throw new IllegalStateException("OpenAL-Fehler");
               }
            } finally {
               LibCStdlib.free(pcm);
            }
         } catch (Throwable var22) {
            if (stack != null) {
               try {
                  stack.close();
               } catch (Throwable var20) {
                  var22.addSuppressed(var20);
               }
            }

            throw var22;
         }

         if (stack != null) {
            stack.close();
         }
      } finally {
         MemoryUtil.memFree(puffer);
      }
   }
}
