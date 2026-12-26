package de.ja45.handy.mod.ui;

import java.util.UUID;

public final class Farben {
   public static final int SCHWARZ = -16777216;
   public static final int WEISS = -1;
   public static final int HINTERGRUND = -16777216;
   public static final int FLAECHE = -14935010;
   public static final int FLAECHE_HELL = -13882322;
   public static final int LINIE = -13092806;
   public static final int TEXT = -1;
   public static final int TEXT_GRAU = -7434605;
   public static final int BLAU = -16087809;
   public static final int GRUEN = -13577896;
   public static final int ROT = -47814;
   public static final int BLASE_ANDERE = -12961220;
   public static final int RAHMEN = -16053492;
   public static final int RAHMEN_KANTE = -12961218;

   private Farben() {
   }

   public static int avatar(UUID u) {
      int[] palette = new int[]{-24822, -13577896, -16087809, -4236558, -51361, -10169601, -10742, -10593050};
      return palette[Math.floorMod(u.hashCode(), palette.length)];
   }

   public static int mitAlpha(int farbe, int alpha) {
      return alpha << 24 | farbe & 16777215;
   }
}
