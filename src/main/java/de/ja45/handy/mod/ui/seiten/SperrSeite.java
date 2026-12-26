package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.kern.Benachrichtigung;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Hintergruende;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Texte;
import de.ja45.handy.mod.ui.Zeichner;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

public final class SperrSeite implements Seite {
   private static final DateTimeFormatter UHR = DateTimeFormatter.ofPattern("HH:mm");

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      Hintergruende.zeichnen(z, HandyMod.einstellungen().hintergrundSperr, z.x, z.y, z.b, z.h);
      z.klickbar(z.x, z.y, z.b, z.h, s::home);
      z.rechteck(z.x, z.y, z.b, z.h, 570425344);
      int mitte = z.x + z.b / 2;
      z.textMitte(z.gekuerzt(Texte.datumLang(), z.b - 10), mitte, z.y + 22, -1118482);
      float faktor = Math.max(2.0F, z.b / 45.0F);
      z.textGross(LocalTime.now().format(UHR), mitte, z.y + 33, faktor, -1);
      int y = z.y + 33 + Math.round(9.0F * faktor) + 12;
      int unten = z.y + z.h - 28;
      List<Benachrichtigung> liste = HandyMod.zustand().benachrichtigungen();
      int kartenB = z.b - 16;
      int kartenH = 26;
      int gezeigt = 0;

      for (Benachrichtigung b : liste) {
         if (y + kartenH > unten) {
            break;
         }

         int kx = z.x + 8;
         z.rund(kx, y, kartenB, kartenH, 6.0F, z.ueber(kx, y, kartenB, kartenH) ? -801885128 : -1071636444);
         String zeit = Texte.zeitKurz(b.zeit());
         z.text(z.gekuerzt(b.name(), kartenB - 16 - z.font.width(zeit)), kx + 6, y + 4, -1);
         z.textRechts(zeit, kx + kartenB - 6, y + 4, -7434605);
         z.text(z.gekuerzt(b.vorschau(), kartenB - 12), kx + 6, y + 15, -3092272);
         UUID chat = b.chat();
         z.klickbar(kx, y, kartenB, kartenH, () -> {
            s.home();
            s.oeffne(new ChatListeSeite());
            s.oeffne(new ChatSeite(chat));
         });
         y += kartenH + 4;
         gezeigt++;
      }

      if (gezeigt < liste.size()) {
         z.textMitte("+" + (liste.size() - gezeigt) + " weitere", mitte, y, -2236963);
      }

      z.textMitte(z.gekuerzt("Klicken zum Entsperren", z.b - 10), mitte, z.y + z.h - 20, -855638017);
   }

   @Override
   public boolean rad(double dy, HandyAnzeige s) {
      if (dy > 0.0) {
         s.home();
         return true;
      } else {
         return false;
      }
   }
}
