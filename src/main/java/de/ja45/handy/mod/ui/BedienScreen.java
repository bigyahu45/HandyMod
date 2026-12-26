package de.ja45.handy.mod.ui;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.Kamera;
import de.ja45.handy.mod.Tasten;
import de.ja45.handy.mod.ui.seiten.KameraSeite;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class BedienScreen extends Bildschirm {
   private final HandyAnzeige handy;
   private final Set<Integer> unten = new HashSet<>();

   public BedienScreen(HandyAnzeige handy) {
      super(Component.literal("Handy"));
      this.handy = handy;
   }

   @Override
   protected void init() {
      KeyMapping.setAll();
      int klick = Tasten.tastenCode(HandyMod.tasteKlicken());
      if (klick >= 0) {
         this.unten.add(klick);
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent ev, boolean doppelt) {
      if (ev.button() == InputConstants.MOUSE_BUTTON_LEFT) {
         this.handy.klick(ev.x(), ev.y());
      } else if (ev.button() == InputConstants.MOUSE_BUTTON_RIGHT && !this.handy.tippt()) {
         this.handy.rechtsklick();
      }

      return true;
   }

   @Override
   public boolean mouseScrolled(double x, double y, double dx, double dy) {
      this.handy.rad(dy);
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent ev) {
      int t = ev.key();
      boolean wiederholt = !this.unten.add(t);
      if (this.handy.tippt() || this.handy.faengtTaste()) {
         this.handy.taste(t, ev.modifiers(), wiederholt);
         return true;
      } else if (t == InputConstants.KEY_ESCAPE) {
         this.onClose();
         return true;
      } else if (Tasten.ist(HandyMod.tasteKlicken(), t)) {
         return true;
      } else if (!wiederholt && Tasten.ist(HandyMod.taste(), t)) {
         this.handy.schliessen();
         return true;
      } else if (!wiederholt && Tasten.ist(HandyMod.tasteFoto(), t) && this.handy.aktuelle() instanceof KameraSeite) {
         Kamera.ausloesen(this.handy.bildschirm());
         return true;
      } else {
         KeyMapping.set(Type.KEYBOARD.getOrCreate(t), true);
         return true;
      }
   }

   @Override
   public boolean keyReleased(KeyEvent ev) {
      this.unten.remove(ev.key());
      KeyMapping.set(Type.KEYBOARD.getOrCreate(ev.key()), false);
      return true;
   }

   @Override
   public boolean charTyped(CharacterEvent ev) {
      if (this.handy.tippt()) {
         this.handy.zeichen(Character.toString(ev.codepoint()));
      }

      return true;
   }

   @Override
   public void onClose() {
      this.minecraft.gui.setScreen(null);
   }
}
