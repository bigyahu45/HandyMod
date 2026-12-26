package de.ja45.handy.mod.ui;

public final class Gehaeuse {
   public static final String[] MODELLE = new String[]{"insel", "notch", "klassisch", "gross", "mini"};
   public static final String[] MODELL_NAMEN = new String[]{"Insel", "Notch", "Klassisch", "Groß", "Mini"};
   public static final int[] FARBEN = new int[]{-14935010, -1447444, -4604733, -2505568, -12821112, -7635969};
   public static final String[] FARB_NAMEN = new String[]{"Schwarz", "Weiß", "Silber", "Gold", "Blau", "Lila"};

   private Gehaeuse() {
   }

   public static float faktor(String modell) {
      return switch (modell) {
         case "gross" -> 1.12F;
         case "mini" -> 0.86F;
         default -> 1.0F;
      };
   }

   public static float verhaeltnis(String modell) {
      return modell.equals("klassisch") ? 2.0F : 2.1666667F;
   }

   public static Gehaeuse.Bereich rahmen(Zeichner z, String modell, int farbe, int x, int y, int b, int h) {
      float radius = b * (modell.equals("klassisch") ? 0.12F : 0.15F);
      z.rund(x - 0.5F, y - 0.5F, b + 1, h + 1, radius + 0.5F, Zeichner.heller(farbe));
      z.rund(x, y, b, h, radius, farbe);
      float kante = Math.max(1.5F, b * 0.018F);
      z.rund(x + kante, y + kante, b - 2.0F * kante, h - 2.0F * kante, radius - kante, -16053492);
      int rand = Math.max(2, Math.round(b * 0.035F));
      if (modell.equals("klassisch")) {
         int oben = Math.round(h * 0.11F);
         int unten = Math.round(h * 0.11F);
         int sx = x + rand;
         int sy = y + oben;
         int sb = b - 2 * rand;
         int sh = h - oben - unten;
         z.rund(x + b / 2.0F - b * 0.12F, y + oben * 0.45F, b * 0.24F, Math.max(1.5F, b * 0.02F), 1.0F, -14013907);
         Gehaeuse.Kreis k = homeKnopf(modell, x, y, b, h);
         z.kreis(k.x(), k.y(), k.r(), -14013907);
         z.kreis(k.x(), k.y(), k.r() - 1.5F, -16053492);
         return new Gehaeuse.Bereich(sx, sy, sb, sh, 1.5F);
      } else {
         return new Gehaeuse.Bereich(x + rand, y + rand, b - 2 * rand, h - 2 * rand, Math.max(2.0F, radius - rand));
      }
   }

   public static boolean hatHomeKnopf(String modell) {
      return modell.equals("klassisch");
   }

   public static Gehaeuse.Kreis homeKnopf(String modell, int x, int y, int b, int h) {
      if (!hatHomeKnopf(modell)) {
         return null;
      }

      float unten = h * 0.11F;
      return new Gehaeuse.Kreis(x + b / 2.0F, y + h - unten / 2.0F, unten * 0.34F);
   }

   public static void oben(Zeichner z, String modell, Gehaeuse.Bereich s) {
      z.eckenMaske(s.x(), s.y(), s.b(), s.h(), s.radius(), -16053492);
      switch (modell) {
         case "notch":
            float nb = s.b() * 0.4F;
            float nh = 13.0F;
            float nx = s.x() + (s.b() - nb) / 2.0F;
            z.rund(nx, s.y() - nh, nb, nh * 2.0F, 6.0F, -16053492);
            break;
         case "insel":
         case "gross":
         case "mini":
            float ib = s.b() * 0.3F;
            float ih = 9.0F;
            z.rund(s.x() + (s.b() - ib) / 2.0F, s.y() + 3.5F, ib, ih, ih / 2.0F, -16777216);
      }
   }

   public static int farbIndex(int farbe) {
      for (int i = 0; i < FARBEN.length; i++) {
         if (FARBEN[i] == farbe) {
            return i;
         }
      }

      return 0;
   }

   public record Bereich(int x, int y, int b, int h, float radius) {
   }

   public record Kreis(float x, float y, float r) {
   }
}
