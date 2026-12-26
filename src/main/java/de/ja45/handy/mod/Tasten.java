package de.ja45.handy.mod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.List;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class Tasten {
   private Tasten() {
   }

   public static List<Tasten.Eintrag> alle() {
      return List.of(
         new Tasten.Eintrag("Handy rausholen", HandyMod.taste()),
         new Tasten.Eintrag("Handy bedienen", HandyMod.tasteKlicken()),
         new Tasten.Eintrag("Foto machen", HandyMod.tasteFoto()),
         new Tasten.Eintrag("Nachrichten öffnen", HandyMod.tasteNachrichten()),
         new Tasten.Eintrag("Kamera öffnen", HandyMod.tasteKamera()),
         new Tasten.Eintrag("Hand wechseln", HandyMod.tasteHand())
      );
   }

   public static int tastenCode(KeyMapping k) {
      Key key = KeyMappingHelper.getBoundKeyOf(k);
      return key.getType() == Type.KEYBOARD && key.getValue() > 0 ? key.getValue() : Tastatur.KEINE;
   }

   public static boolean ist(KeyMapping k, int taste) {
      return taste > 0 && tastenCode(k) == taste;
   }

   public static boolean physischGedrueckt(KeyMapping k) {
      long fenster = HandyMod.fenster();
      Key key = KeyMappingHelper.getBoundKeyOf(k);
      int wert = key.getValue();
      if (fenster != 0L && wert > 0) {
         if (key.getType() == Type.KEYBOARD) {
            return Tastatur.unten(wert);
         } else {
            return key.getType() == Type.MOUSE ? Tastatur.mausUnten(wert) : k.isDown();
         }
      } else {
         return k.isDown();
      }
   }

   public static String anzeige(KeyMapping k) {
      return k.isUnbound() ? "—" : k.getTranslatedKeyMessage().getString();
   }

   public static boolean konflikt(KeyMapping k) {
      if (k.isUnbound()) {
         return false;
      }

      for (KeyMapping andere : Minecraft.getInstance().options.keyMappings) {
         if (andere != k && andere.same(k) && !nurMitF3(andere.getName())) {
            return true;
         }
      }

      return false;
   }

   /** F3+H und Ähnliches: Minecraft führt sie als eigene Tasten, sie wirken aber nur zusammen mit F3. */
   static boolean nurMitF3(String name) {
      return name.startsWith("key.debug.") && !name.equals("key.debug.modifier") && !name.equals("key.debug.overlay");
   }

   public static void setzen(KeyMapping k, int taste) {
      k.setKey(taste <= 0 ? InputConstants.UNKNOWN : Type.KEYBOARD.getOrCreate(taste));
      KeyMapping.resetMapping();
      Minecraft.getInstance().options.save();
   }

   public static void standard(KeyMapping k) {
      k.setKey(k.getDefaultKey());
      KeyMapping.resetMapping();
      Minecraft.getInstance().options.save();
   }

   public record Eintrag(String name, KeyMapping mapping) {
   }
}
