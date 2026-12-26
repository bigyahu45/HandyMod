package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.kern.ChatEintrag;
import de.ja45.handy.kern.HandyZustand;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Texte;
import de.ja45.handy.mod.ui.Zeichner;
import de.ja45.handy.protokoll.Gruppe;
import de.ja45.handy.protokoll.Mitglied;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class ChatListeSeite implements Seite {
   private static final int ZEILE = 28;
   private int scroll;

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      HandyZustand zu = HandyMod.zustand();
      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      int oben = z.y + 17;
      z.textGross("Nachrichten", z.x + 8 + Math.round(z.font.width("Nachrichten") * 0.75F), oben, 1.5F, -1);
      int plusX = z.x + z.b - 20;
      z.kreis(plusX + 6, oben + 6, 7.0F, z.ueber(plusX - 1, oben - 1, 14, 14) ? -13882322 : -14935010);
      z.textMitte("+", plusX + 6, oben + 2, -16087809);
      z.klickbar(plusX - 1, oben - 1, 14, 14, () -> s.oeffne(new NeuSeite()));
      int listeOben = oben + 20;
      int listeUnten = z.y + z.h - 12;
      List<UUID> chats = zu.chatsNeuesteZuerst();
      int hoehe = chats.size() * 28;
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, hoehe - (listeUnten - listeOben))));
      if (chats.isEmpty()) {
         z.textMitte(z.gekuerzt("Noch keine Chats.", z.b - 10), z.x + z.b / 2, listeOben + 30, -7434605);
         z.textMitte(z.gekuerzt("Tippe oben auf +", z.b - 10), z.x + z.b / 2, listeOben + 42, -7434605);
      } else {
         z.schere(z.x, listeOben, z.x + z.b, listeUnten);
         int y = listeOben - this.scroll;

         for (UUID chat : chats) {
            if (y + 28 >= listeOben && y < listeUnten) {
               this.zeile(z, s, zu, chat, y);
            }

            y += 28;
         }

         z.schereAus();
      }
   }

   private void zeile(Zeichner z, HandyAnzeige s, HandyZustand zu, UUID chat, int y) {
      if (z.ueber(z.x, y, z.b, 28)) {
         z.rechteck(z.x, y, z.b, 28, -14935010);
      }

      Optional<Gruppe> gruppe = zu.gruppe(chat);
      int ax = z.x + 16;
      int ay = y + 14;
      if (gruppe.isPresent()) {
         z.gruppenAvatar(gruppe.get().mitglieder().stream().<UUID>map(Mitglied::uuid).toList(), ax, ay, 10);
      } else {
         z.avatar(chat, zu.chatName(chat), ax, ay, 10);
      }

      List<ChatEintrag> eintraege = zu.chat(chat);
      ChatEintrag letzter = eintraege.get(eintraege.size() - 1);
      String zeit = Texte.zeitKurz(letzter.zeit());
      int tx = z.x + 31;
      int rechts = z.x + z.b - 6;
      boolean ungelesen = zu.ungelesen(chat) > 0;
      z.text(z.gekuerzt(zu.chatName(chat), rechts - tx - z.font.width(zeit) - 6), tx, y + 5, -1);
      z.textRechts(zeit, rechts, y + 5, -7434605);
      String vorschau = Texte.vorschau(zu, letzter, gruppe.isPresent());
      z.text(z.gekuerzt(vorschau, rechts - tx - (ungelesen ? 10 : 0)), tx, y + 16, -7434605);
      if (ungelesen) {
         z.kreis(rechts - 3, y + 20, 3.0F, -16087809);
      }

      z.rechteck(tx, y + 28 - 1, z.b - (tx - z.x), 1, -13092806);
      z.klickbar(z.x, y, z.b, 28, () -> s.oeffne(new ChatSeite(chat)));
   }

   @Override
   public boolean rad(double dy, HandyAnzeige s) {
      this.scroll = this.scroll - (int)Math.round(dy * 14.0);
      return true;
   }
}
