package de.ja45.handy.mod.ui;

import de.ja45.handy.mod.Tastatur;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

public final class Eingabe {
   private final int max;
   private final String platzhalter;
   private String text = "";
   private boolean fokus;
   /** Alles markiert: Das nächste Zeichen ersetzt den ganzen Text. */
   private boolean markiert;

   public Eingabe(int max, String platzhalter) {
      this.max = max;
      this.platzhalter = platzhalter;
   }

   public String text() {
      return this.text;
   }

   public void setzen(String t) {
      this.markiert = false;
      this.text = t.length() > this.max ? t.substring(0, this.max) : t;
   }

   public void leeren() {
      this.markiert = false;
      this.text = "";
   }

   public boolean fokus() {
      return this.fokus;
   }

   public void fokus(boolean f) {
      this.fokus = f;
      this.markiert &= f;
   }

   /** Zum Tippen bereit und alles markiert, wie in der Adresszeile eines Browsers. */
   public void fokusAlles() {
      this.fokus = true;
      this.markiert = !this.text.isEmpty();
   }

   public boolean zeichen(String c) {
      StringBuilder sb = new StringBuilder();
      c.codePoints().filter(cp -> cp >= 32 && cp != 127).forEach(sb::appendCodePoint);
      if (sb.isEmpty()) {
         return false;
      }

      this.setzen(this.markiert ? sb.toString() : this.text + sb);
      return true;
   }

   public boolean taste(int taste, int mods) {
      boolean strg = Tastatur.strg(mods);
      if (taste == InputConstants.KEY_BACKSPACE) {
         if (this.text.isEmpty()) {
            return true;
         }

         if (this.markiert) {
            this.leeren();
         } else if (strg) {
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
      } else if (strg && taste == InputConstants.KEY_A) {
         this.markiert = !this.text.isEmpty();
         return true;
      } else if (strg && (taste == InputConstants.KEY_C || taste == InputConstants.KEY_X)) {
         if (this.markiert) {
            Minecraft.getInstance().keyboardHandler.setClipboard(this.text);
            if (taste == InputConstants.KEY_X) {
               this.leeren();
            }
         }

         return true;
      } else {
         if (taste == InputConstants.KEY_LEFT || taste == InputConstants.KEY_RIGHT || taste == InputConstants.KEY_HOME || taste == InputConstants.KEY_END) {
            this.markiert = false;
         }

         return false;
      }
   }

   public void zeichnen(Zeichner z, int x, int y, int b, int h) {
      boolean aktiv = this.fokus;
      z.klickbar(x, y, b, h, () -> {
         this.fokus = true;
         this.markiert = false;
      });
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

         if (aktiv && this.markiert) {
            z.rechteck(x + 4, ty - 1, z.font.width(sichtbar) + 2, 10, 0xFF2F6FDE);
         }

         z.text(sichtbar, x + 5, ty, -1);
         if (aktiv && !this.markiert && System.currentTimeMillis() / 500L % 2L == 0L) {
            int cx = x + 5 + z.font.width(sichtbar);
            z.rechteck(cx + 1, ty - 1, 1, 9, -16087809);
         }
      }
   }
}
