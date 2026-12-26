package de.ja45.handy.mod.ui;

public interface Seite {
   void zeichnen(Zeichner var1, HandyAnzeige var2);

   default boolean rad(double dy, HandyAnzeige screen) {
      return false;
   }

   default boolean taste(int taste, int modifikatoren, HandyAnzeige screen) {
      return false;
   }

   default boolean zeichen(String zeichen, HandyAnzeige screen) {
      return false;
   }

   default boolean textAktiv() {
      return false;
   }

   default void fokusLoesen() {
   }

   default boolean durchsichtig() {
      return false;
   }

   default boolean tastenAbfangen() {
      return false;
   }

   default boolean dunkleStatusleiste() {
      return false;
   }
}
