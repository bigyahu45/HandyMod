package de.ja45.handy.mod.ui;

import de.ja45.handy.mod.Tastatur;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

public final class Eingabe {
   private final int max;
   private final String platzhalter;
   private String text = "";
   private boolean fokus;

   public Eingabe(int max, String platzhalter) {
      this.max = max;
      this.platzhalter = platzhalter;
   }

   public String text() {
      return this.text;
   }

   public void setzen(String t) {
      this.text = t.length() > this.max ? t.substring(0, this.max) : t;
   }

   public void leeren() {
      this.text = "";
   }

   public boolean fokus() {
      return this.fokus;
   }

   public void fokus(boolean f) {
      this.fokus = f;
   }

   public boolean zeichen(String c) {
      StringBuilder sb = new StringBuilder();
      c.codePoints().filter(cp -> cp >= 32 && cp != 127).forEach(sb::appendCodePoint);
      if (sb.isEmpty()) {
         return false;
      }

      this.setzen(this.text + sb);
      return true;
   }

   public boolean taste(int taste, int mods) {
      boolean strg = Tastatur.strg(mods);
      if (taste == InputConstants.KEY_BACKSPACE) {
         if (this.text.isEmpty()) {
            return true;
         }

         if (strg) {
            String t = this.text.stripTrailing();
            int i = t.lastIndexOf(32);
            this.text = i < 0 ? "" : t.substring(0, i + 1);
         } else {
            this.text = this.text.substring(0, this.text.offsetByCodePoints(this.text.length(), -1));
         }

         return true;
      } else if (strg && taste == InputConstants.KEY_V) {
         String ablage = Minecraft.getInstance().keyboardHandler.getClipboard();
         if (ablage != null) {
            this.zeichen(ablage.replace('\n', ' ').replace('\r', ' '));
         }

         return true;
      } else {
         return strg && taste == InputConstants.KEY_A;
      }
   }

   public void zeichnen(Zeichner z, int x, int y, int b, int h) {
      boolean aktiv = this.fokus;
      z.klickbar(x, y, b, h, () -> this.fokus = true);
      z.rund(x, y, b, h, Math.min(h / 2, 8), -13882322);
      int innen = b - 10;
      int ty = y + (h - 9) / 2 + 1;
      if (this.text.isEmpty()) {
         z.text(z.gekuerzt(this.platzhalter, innen), x + 5, ty, -7434605);
         if (aktiv && System.currentTimeMillis() / 500L % 2L == 0L) {
            z.rechteck(x + 5, ty - 1, 1, 9, -16087809);
         }
      } else {
         String sichtbar = z.font.plainSubstrByWidth(this.text, innen - 2, true);

         z.text(sichtbar, x + 5, ty, -1);
         if (aktiv && System.currentTimeMillis() / 500L % 2L == 0L) {
            int cx = x + 5 + z.font.width(sichtbar);
            z.rechteck(cx + 1, ty - 1, 1, 9, -16087809);
         }
      }
   }
}
