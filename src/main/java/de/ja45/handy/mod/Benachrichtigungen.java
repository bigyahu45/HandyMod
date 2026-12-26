package de.ja45.handy.mod;

import de.ja45.handy.kern.Benachrichtigung;
import de.ja45.handy.mod.ui.Banner;
import de.ja45.handy.mod.ui.HandyAnzeige;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.SystemToast.SystemToastId;
import net.minecraft.network.chat.Component;

final class Benachrichtigungen {
   private Benachrichtigungen() {
   }

   static void einrichten() {
      HandyMod.zustand().beiBenachrichtigung(b -> Minecraft.getInstance().execute(() -> behandeln(b)));
      Fassung.hudOben(HandyMod.id("handy"), g -> HandyMod.anzeige().zeichnenHud(g));
      Fassung.hudOben(HandyMod.id("banner"), Banner::zeichnen);
   }

   private static void behandeln(Benachrichtigung b) {
      if (!HandyMod.einstellungen().nichtStoeren) {
         Minecraft mc = Minecraft.getInstance();
         HandyAnzeige handy = HandyMod.anzeige();
         if (handy.offen()) {
            if (handy.zeigtChat(b.chat())) {
               HandyMod.zustand().gelesen(b.chat());
            } else {
               Toene.nachricht();
            }
         } else {
            if (mc.player != null && mc.level != null) {
               Banner.zeigen(b);
            } else {
               SystemToast.addOrUpdate(
                  mc.gui.toastManager(), SystemToastId.PERIODIC_NOTIFICATION, Component.literal("Handy: " + b.name()), Component.literal(b.vorschau())
               );
            }

            Toene.nachricht();
         }
      }
   }
}
