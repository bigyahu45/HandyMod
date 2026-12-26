package de.ja45.handy.mod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import de.ja45.handy.kern.ChatSpeicher;
import de.ja45.handy.kern.HandyKlient;
import de.ja45.handy.kern.HandyZustand;
import de.ja45.handy.kern.Verbindungsstatus;
import de.ja45.handy.kern.Wartezeiten;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.seiten.ChatListeSeite;
import de.ja45.handy.mod.ui.seiten.KameraSeite;
import de.ja45.handy.protokoll.Paket;
import java.nio.file.Path;
import java.time.Clock;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStarted;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HandyMod implements ClientModInitializer {
   public static final String ID = "handymod";
   public static final Logger LOG = LoggerFactory.getLogger("Handy");
   private static Path ordner;
   private static ModEinstellungen einstellungen;
   private static HandyZustand zustand;
   private static HandyKlient klient;
   private static KeyMapping taste;
   private static KeyMapping tasteKlicken;
   private static KeyMapping tasteFoto;
   private static KeyMapping tasteNachrichten;
   private static KeyMapping tasteKamera;
   private static KeyMapping tasteHand;
   private static long fenster;
   private static HandyAnzeige anzeige;
   private static Verbindungsstatus letzterStatus;

   public void onInitializeClient() {
      ordner = FabricLoader.getInstance().getConfigDir().resolve("handymod");
      einstellungen = ModEinstellungen.laden(ordner.resolve("einstellungen.json"));
      Standard.ergaenzen(einstellungen);
      zustand = new HandyZustand(new ChatSpeicher(ordner.resolve("chats")), Clock.systemDefaultZone());
      zustand.beobachten(HandyMod::statusLoggen);
      Category kategorie = Category.register(id("handy"));
      taste = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.handymod.oeffnen", Type.KEYBOARD, InputConstants.KEY_H, kategorie));
      tasteKlicken = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.handymod.klicken", Type.KEYBOARD, InputConstants.KEY_LALT, kategorie));
      tasteFoto = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.handymod.foto", Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), kategorie));
      tasteNachrichten = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.handymod.nachrichten", Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), kategorie));
      tasteKamera = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.handymod.kamera", Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), kategorie));
      tasteHand = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.handymod.hand", Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), kategorie));
      anzeige = new HandyAnzeige();
      ClientTickEvents.END_CLIENT_TICK.register(HandyMod::tick);
      ClientLifecycleEvents.CLIENT_STARTED.register((ClientStarted)mc -> {
         fenster = mc.getWindow().handle();
         verbindungStarten();
      });
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)mc -> {
         if (klient != null) {
            klient.stoppen();
         }
      });
      Benachrichtigungen.einrichten();
   }

   public static Identifier id(String pfad) {
      return Identifier.fromNamespaceAndPath("handymod", pfad);
   }

   public static Path ordner() {
      return ordner;
   }

   public static ModEinstellungen einstellungen() {
      return einstellungen;
   }

   public static HandyZustand zustand() {
      return zustand;
   }

   public static HandyKlient klient() {
      return klient;
   }

   public static KeyMapping taste() {
      return taste;
   }

   public static KeyMapping tasteKlicken() {
      return tasteKlicken;
   }

   public static KeyMapping tasteFoto() {
      return tasteFoto;
   }

   public static KeyMapping tasteNachrichten() {
      return tasteNachrichten;
   }

   public static KeyMapping tasteKamera() {
      return tasteKamera;
   }

   public static HandyAnzeige anzeige() {
      return anzeige;
   }

   public static KeyMapping tasteHand() {
      return tasteHand;
   }

   public static long fenster() {
      return fenster;
   }

   public static void neuVerbinden() {
      if (klient == null) {
         verbindungStarten();
      } else {
         klient.neuVerbinden(einstellungen.host(), einstellungen.port(), einstellungen.fingerabdruck);
      }
   }

   public static boolean senden(Paket p) {
      if (klient != null && zustand.status() == Verbindungsstatus.VERBUNDEN) {
         klient.senden(p);
         return true;
      } else {
         return false;
      }
   }

   public static void schreiben(UUID chat, String text) {
      if (klient != null) {
         klient.schreiben(chat, text);
      } else {
         zustand.schreiben(chat, text);
      }
   }

   private static void verbindungStarten() {
      if (einstellungen.adresse.isBlank()) {
         LOG.warn("[Handy] Keine Adresse für den Handy-Server eingetragen");
         zustand.status(Verbindungsstatus.KEIN_NETZ);
      } else {
         klient = new HandyKlient(einstellungen.host(), einstellungen.port(), einstellungen.fingerabdruck, new MinecraftSitzung(), zustand, fp -> {
            einstellungen.fingerabdruck = fp;
            einstellungen.speichern();
            LOG.info("[Handy] Fingerabdruck des Handy-Servers gemerkt: {}", fp);
         }, Wartezeiten.STANDARD);
         klient.starten();
      }
   }

   private static void tick(Minecraft mc) {
      Kamera.tick();
      Toene.aufraeumen();
      anzeige.tastenPruefen();
      Texteingabe.tick(mc);

      while (tasteHand.consumeClick()) {
         einstellungen.position = "links".equals(einstellungen.position) ? "rechts" : "links";
         einstellungen.speichern();
      }

      boolean frei = mc.player != null && mc.gui.screen() == null;

      while (taste.consumeClick()) {
         if (frei) {
            anzeige.umschalten();
         }
      }

      while (tasteNachrichten.consumeClick()) {
         if (frei) {
            anzeige.appOeffnen(new ChatListeSeite());
         }
      }

      while (tasteKamera.consumeClick()) {
         if (frei) {
            anzeige.appOeffnen(new KameraSeite());
         }
      }

      while (tasteFoto.consumeClick()) {
         if (frei && anzeige.offen() && anzeige.aktuelle() instanceof KameraSeite) {
            Kamera.ausloesen(anzeige.bildschirm());
         }
      }

      if (mc.player == null && anzeige.offen()) {
         anzeige.schliessen();
      }
   }

   private static void statusLoggen() {
      Verbindungsstatus s = zustand.status();
      if (s != letzterStatus) {
         letzterStatus = s;
         if (s == Verbindungsstatus.VERBUNDEN) {
            LOG.info("[Handy] verbunden als {}", zustand.meinName());
         } else if (s != Verbindungsstatus.VERBINDET) {
            LOG.info("[Handy] {}", s);
         }
      }
   }
}
