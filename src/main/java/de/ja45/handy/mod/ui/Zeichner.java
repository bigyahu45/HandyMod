package de.ja45.handy.mod.ui;

import de.ja45.handy.erweiterung.hand.Handy3D;
import de.ja45.handy.erweiterung.ui.Rechtecke;
import de.ja45.handy.erweiterung.ui.Schrift;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2fStack;

public final class Zeichner {
   public final GuiGraphicsExtractor g;
   public final Font font;
   public final int x;
   public final int y;
   public final int b;
   public final int h;
   public final int mausX;
   public final int mausY;
   public final float faktor;
   private final List<Zeichner.Ziel> ziele;

   public Zeichner(GuiGraphicsExtractor g, int x, int y, int b, int h, int mausX, int mausY) {
      this(g, x, y, b, h, mausX, mausY, 1.0F, new ArrayList<>());
   }

   public Zeichner(GuiGraphicsExtractor g, int x, int y, int b, int h, int mausX, int mausY, float faktor, List<Zeichner.Ziel> ziele) {
      this.g = g;
      this.faktor = faktor;
      this.ziele = ziele;
      this.font = Schrift.handy();
      this.x = x;
      this.y = y;
      this.b = b;
      this.h = h;
      this.mausX = mausX;
      this.mausY = mausY;
   }

   public List<Zeichner.Ziel> ziele() {
      return this.ziele;
   }

   public void klickbar(int x, int y, int b, int h, Runnable aktion) {
      this.ziele.add(new Zeichner.Ziel(x, y, b, h, aktion));
   }

   public boolean ueber(int x, int y, int b, int h) {
      return this.mausX >= x && this.mausX < x + b && this.mausY >= y && this.mausY < y + h;
   }

   public void rechteck(int x, int y, int b, int h, int farbe) {
      if (b > 0 && h > 0) {
         this.g.fill(x, y, x + b, y + h, farbe);
      }
   }

   public static double skala() {
      return Math.max(1.0, Minecraft.getInstance().getWindow().getGuiScale());
   }

   /** Bildpunkte pro Einheit dort, wo gerade gezeichnet wird. Das Handy entsteht oft doppelt so fein, wie es zu sehen ist. */
   public double nativ() {
      return this.sichtbar() * Handy3D.feinheit(this.g);
   }

   /** Bildpunkte auf dem Monitor pro Einheit, für Bilder und Webseiten, die genau in dieser Größe geholt werden. */
   public double sichtbar() {
      return skala() * this.faktor;
   }

   public void schere(int x0, int y0, int x1, int y1) {
      Matrix3x2fStack m = this.g.pose();
      float ax = m.m00() * x0 + m.m10() * y0 + m.m20();
      float ay = m.m01() * x0 + m.m11() * y0 + m.m21();
      float bx = m.m00() * x1 + m.m10() * y1 + m.m20();
      float by = m.m01() * x1 + m.m11() * y1 + m.m21();
      m.pushMatrix();
      m.identity();
      this.g
         .enableScissor(
            (int)Math.floor(Math.min(ax, bx)), (int)Math.floor(Math.min(ay, by)), (int)Math.ceil(Math.max(ax, bx)), (int)Math.ceil(Math.max(ay, by))
         );
      m.popMatrix();
   }

   public void schereAus() {
      this.g.disableScissor();
   }

   public void rund(float x, float y, float b, float h, float r, int farbe) {
      double s = this.nativ();
      int px = (int)Math.round(x * s);
      int py = (int)Math.round(y * s);
      int pb = (int)Math.round(b * s);
      int ph = (int)Math.round(h * s);
      int pr = (int)Math.round(Math.min(r, Math.min(b, h) / 2.0F) * s);
      if (pb > 0 && ph > 0) {
         this.g.pose().pushMatrix();
         this.g.pose().scale((float)(1.0 / s), (float)(1.0 / s));
         if (pr <= 0) {
            this.g.fill(px, py, px + pb, py + ph, farbe);
         } else {
            this.g.fill(px, py + pr, px + pb, py + ph - pr, farbe);

            for (int i = 0; i < pr; i++) {
               int e = einzug(pr, i);
               this.g.fill(px + e, py + i, px + pb - e, py + i + 1, farbe);
               this.g.fill(px + e, py + ph - 1 - i, px + pb - e, py + ph - i, farbe);
            }
         }

         this.g.pose().popMatrix();
      }
   }

   public void eckenMaske(float x, float y, float b, float h, float r, int farbe) {
      double s = this.nativ();
      int px = (int)Math.round(x * s);
      int py = (int)Math.round(y * s);
      int pb = (int)Math.round(b * s);
      int ph = (int)Math.round(h * s);
      int pr = (int)Math.round(r * s);
      this.g.pose().pushMatrix();
      this.g.pose().scale((float)(1.0 / s), (float)(1.0 / s));

      // je Ecke ein Element: Zusammen würden sie den ganzen Bildschirm verdecken
      Rechtecke[] ecken = new Rechtecke[4];
      for (int k = 0; k < 4; k++) {
         ecken[k] = new Rechtecke(this.g, Math.max(1, pr));
      }

      for (int i = 0; i < pr; i++) {
         int e = einzug(pr, i);
         ecken[0].dazu(px, py + i, px + e, py + i + 1, farbe);
         ecken[1].dazu(px + pb - e, py + i, px + pb, py + i + 1, farbe);
         ecken[2].dazu(px, py + ph - 1 - i, px + e, py + ph - i, farbe);
         ecken[3].dazu(px + pb - e, py + ph - 1 - i, px + pb, py + ph - i, farbe);
      }

      for (Rechtecke ecke : ecken) {
         ecke.zeichnen();
      }

      this.g.pose().popMatrix();
   }

   private static int einzug(int r, int zeile) {
      double dy = r - zeile - 0.5;
      return (int)Math.round(r - Math.sqrt(Math.max(0.0, (double)r * r - dy * dy)));
   }

   public void kreis(float mx, float my, float r, int farbe) {
      this.rund(mx - r, my - r, 2.0F * r, 2.0F * r, r, farbe);
   }

   public void avatar(UUID wer, String name, int mx, int my, int r) {
      this.kreis(mx, my, r, Farben.avatar(wer));
      String a = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
      this.textMitte(a, mx, my - 9 / 2 + 1, -1);
   }

   public void gruppenAvatar(List<UUID> mitglieder, int mx, int my, int r) {
      this.kreis(mx, my, r, -13882322);
      int k = Math.max(2, r / 2);
      int[][] pos = new int[][]{{-k / 2 - 1, -k / 2}, {k / 2 + 1, -k / 2}, {0, k / 2 + 1}};

      for (int i = 0; i < Math.min(3, mitglieder.size()); i++) {
         this.kreis(mx + pos[i][0], my + pos[i][1], k, Farben.avatar(mitglieder.get(i)));
      }
   }

   public void text(String s, int x, int y, int farbe) {
      this.g.text(this.font, s, x, y, farbe, false);
   }

   public void textMitte(String s, int mitteX, int y, int farbe) {
      this.text(s, mitteX - this.font.width(s) / 2, y, farbe);
   }

   public void textRechts(String s, int rechts, int y, int farbe) {
      this.text(s, rechts - this.font.width(s), y, farbe);
   }

   public void textKleinMitte(String s, int mitteX, int y, float faktor, int farbe) {
      this.g.pose().pushMatrix();
      this.g.pose().translate(mitteX - this.font.width(s) * faktor / 2.0F, y);
      this.g.pose().scale(faktor, faktor);
      this.g.text(this.font, s, 0, 0, farbe, false);
      this.g.pose().popMatrix();
   }

   public void textGross(String s, int mitteX, int y, float faktor, int farbe) {
      Font f = faktor > 1.7F ? Schrift.gross(this.font) : this.font;
      this.g.pose().pushMatrix();
      this.g.pose().translate(mitteX - f.width(s) * faktor / 2.0F, y);
      this.g.pose().scale(faktor, faktor);
      this.g.text(f, s, 0, 0, farbe, false);
      this.g.pose().popMatrix();
   }

   public String gekuerzt(String s, int maxBreite) {
      if (this.font.width(s) <= maxBreite) {
         return s;
      }

      String kurz = this.font.plainSubstrByWidth(s, Math.max(0, maxBreite - this.font.width("…")));
      return kurz + "…";
   }

   public List<FormattedCharSequence> umbrechen(String s, int breite) {
      return this.font.split(Component.literal(s), Math.max(10, breite));
   }

   public void zeile(FormattedCharSequence z, int x, int y, int farbe) {
      this.g.text(this.font, z, x, y, farbe, false);
   }

   public void knopf(int x, int y, int b, int h, String text, int farbe, Runnable aktion) {
      int f = this.ueber(x, y, b, h) ? heller(farbe) : farbe;
      this.rund(x, y, b, h, h / 2, f);
      this.textMitte(this.gekuerzt(text, b - 6), x + b / 2, y + (h - 9) / 2 + 1, -1);
      this.klickbar(x, y, b, h, aktion);
   }

   public void link(String text, int x, int y, int farbe, Runnable aktion) {
      this.text(text, x, y, this.ueber(x, y - 2, this.font.width(text), 9 + 4) ? heller(farbe) : farbe);
      this.klickbar(x, y - 2, this.font.width(text), 9 + 4, aktion);
   }

   public int kopf(String titel, Runnable zurueck) {
      int oben = this.y + 17;
      int titelB = this.font.width(titel);
      if (zurueck != null) {
         String zur = titelB + 2 * (this.font.width("‹ Zurück") + 12) <= this.b ? "‹ Zurück" : "‹";
         int zb = this.font.width(zur);
         this.text(zur, this.x + 7, oben + 2, this.ueber(this.x, oben - 2, zb + 14, 9 + 6) ? heller(-16087809) : -16087809);
         this.klickbar(this.x, oben - 2, zb + 14, 9 + 6, zurueck);
         int platz = this.b - 2 * (zb + 12);
         this.textMitte(this.gekuerzt(titel, platz), this.x + this.b / 2, oben + 2, -1);
      } else {
         this.textMitte(this.gekuerzt(titel, this.b - 16), this.x + this.b / 2, oben + 2, -1);
      }

      this.rechteck(this.x, oben + 14, this.b, 1, -13092806);
      return oben + 15 - this.y;
   }

   public void schalter(int x, int y, boolean an, Runnable umschalten) {
      int b = 20;
      int h = 11;
      this.rund(x, y, b, h, h / 2, an ? -13577896 : -13882322);
      this.kreis(an ? x + b - h / 2 - 1 : x + h / 2 + 1, y + h / 2, h / 2 - 1, -1);
      this.klickbar(x, y, b, h, umschalten);
   }

   public static int heller(int farbe) {
      int a = farbe >>> 24;
      int r = farbe >> 16 & 0xFF;
      int gr = farbe >> 8 & 0xFF;
      int bl = farbe & 0xFF;
      r = Math.min(255, r + 25);
      gr = Math.min(255, gr + 25);
      bl = Math.min(255, bl + 25);
      return a << 24 | r << 16 | gr << 8 | bl;
   }

   public record Ziel(int x, int y, int b, int h, Runnable aktion) {
      public boolean trifft(double mx, double my) {
         return mx >= this.x && mx < this.x + this.b && my >= this.y && my < this.y + this.h;
      }
   }
}
