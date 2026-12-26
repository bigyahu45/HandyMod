package de.ja45.handy.mod.ui.seiten;

import de.ja45.handy.mod.Tastatur;
import de.ja45.handy.kern.ChatEintrag;
import de.ja45.handy.kern.HandyZustand;
import de.ja45.handy.kern.ChatEintrag.Zustand;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.Eingabe;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Texte;
import de.ja45.handy.mod.ui.Zeichner;
import de.ja45.handy.protokoll.Gruppe;
import de.ja45.handy.protokoll.KontaktStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.util.FormattedCharSequence;

public final class ChatSeite implements Seite {
   private static final long TRENNER_MS = 900000L;
   private final UUID chat;
   private final Eingabe eingabe = new Eingabe(1000, "Nachricht");
   private int scroll;

   public ChatSeite(UUID chat) {
      this.chat = chat;
   }

   public UUID chat() {
      return this.chat;
   }

   @Override
   public void zeichnen(Zeichner z, HandyAnzeige s) {
      HandyZustand zu = HandyMod.zustand();
      if (zu.ungelesen(this.chat) > 0) {
         zu.gelesen(this.chat);
      }

      z.rechteck(z.x, z.y, z.b, z.h, -16777216);
      Optional<Gruppe> gruppe = zu.gruppe(this.chat);
      int oben = z.y + 17;
      z.link("‹", z.x + 6, oben + 3, -16087809, s::zurueck);
      String name = zu.chatName(this.chat);
      String unter;
      if (gruppe.isPresent()) {
         unter = gruppe.get().mitglieder().size() + " Mitglieder ›";
      } else {
         unter = zu.kontakte().stream().filter(k -> k.uuid().equals(this.chat)).findFirst().map(k -> k.online() ? "online" : "offline").orElse("");
      }

      int mitte = z.x + z.b / 2;
      z.textMitte(z.gekuerzt(name, z.b - 40), mitte, oben, -1);
      z.textMitte(unter, mitte, oben + 10, unter.equals("online") ? -13577896 : -7434605);
      if (gruppe.isPresent()) {
         z.klickbar(z.x + 20, oben - 2, z.b - 40, 22, () -> s.oeffne(new GruppenInfoSeite(this.chat)));
      }

      int kopfUnten = oben + 22;
      z.rechteck(z.x, kopfUnten - 1, z.b, 1, -13092806);
      boolean darf = this.darfSchreiben(zu, gruppe);
      int eingabeH = 15;
      int eingabeY = z.y + z.h - 12 - eingabeH;
      if (darf) {
         this.eingabe.zeichnen(z, z.x + 6, eingabeY, z.b - 30, eingabeH);
         boolean bereit = !this.eingabe.text().isBlank();
         int kx = z.x + z.b - 14;
         int ky = eingabeY + eingabeH / 2;
         z.kreis(kx, ky, 7.0F, bereit ? -16087809 : -13882322);
         z.textMitte("↑", kx, ky - 9 / 2 + 1, -1);
         z.klickbar(kx - 7, ky - 7, 14, 14, this::senden);
      } else {
         String hinweis = !gruppe.isPresent() && !zu.istGruppe(this.chat) && !zu.chat(this.chat).stream().anyMatch(e -> e.ereignis() != null)
            ? "Ihr seid keine gegenseitigen Kontakte"
            : "Du bist nicht mehr in dieser Gruppe";
         z.textMitte(z.gekuerzt(hinweis, z.b - 10), mitte, eingabeY + 4, -7434605);
      }

      int bereichOben = kopfUnten + 2;
      int bereichUnten = eingabeY - 4;
      List<ChatSeite.Block> bloecke = this.bloecke(z, zu, gruppe.isPresent());
      int gesamt = bloecke.stream().mapToInt(ChatSeite.Block::hoehe).sum();
      int platz = bereichUnten - bereichOben;
      this.scroll = Math.max(0, Math.min(this.scroll, Math.max(0, gesamt - platz)));
      int y = gesamt <= platz ? bereichOben : bereichUnten - gesamt + this.scroll;
      z.schere(z.x, bereichOben, z.x + z.b, bereichUnten);

      for (ChatSeite.Block b : bloecke) {
         if (y + b.hoehe() >= bereichOben && y <= bereichUnten) {
            b.zeichnen(z, y);
         }

         y += b.hoehe();
      }

      z.schereAus();
   }

   private boolean darfSchreiben(HandyZustand zu, Optional<Gruppe> gruppe) {
      return gruppe.isPresent() ? true : zu.kontakte().stream().anyMatch(k -> k.uuid().equals(this.chat) && k.status() == KontaktStatus.GEGENSEITIG);
   }

   private List<ChatSeite.Block> bloecke(Zeichner z, HandyZustand zu, boolean istGruppe) {
      List<ChatEintrag> eintraege = zu.chat(this.chat);
      List<ChatSeite.Block> l = new ArrayList<>();
      int maxB = Math.round(z.b * 0.72F) - 8;
      final int zeilenH = 9 + 1;
      int letzterEigener = -1;

      for (int i = 0; i < eintraege.size(); i++) {
         if (eintraege.get(i).eigen() && eintraege.get(i).ereignis() == null) {
            letzterEigener = i;
         }
      }

      long vorherZeit = 0L;
      UUID vorherVon = null;

      for (int i = 0; i < eintraege.size(); i++) {
         final ChatEintrag e = eintraege.get(i);
         if (i == 0 || e.zeit() - vorherZeit > 900000L) {
            final String t = Texte.zeitTrenner(e.zeit());
            l.add(new ChatSeite.Block() {
               @Override
               public int hoehe() {
                  return 14;
               }

               @Override
               public void zeichnen(Zeichner z2, int y) {
                  z2.textMitte(t, z2.x + z2.b / 2, y + 3, -7434605);
               }
            });
            vorherVon = null;
         }

         vorherZeit = e.zeit();
         if (e.ereignis() != null) {
            final List<FormattedCharSequence> zeilen = z.umbrechen(Texte.ereignis(zu, e), z.b - 20);
            l.add(new ChatSeite.Block() {
               @Override
               public int hoehe() {
                  return zeilen.size() * zeilenH + 6;
               }

               @Override
               public void zeichnen(Zeichner z2, int y) {
                  for (int k = 0; k < zeilen.size(); k++) {
                     int w = z2.font.width(zeilen.get(k));
                     z2.zeile(zeilen.get(k), z2.x + (z2.b - w) / 2, y + 3 + k * zeilenH, -7434605);
                  }
               }
            });
            vorherVon = null;
         } else {
            final boolean nameZeigen = istGruppe && !e.eigen() && !e.von().equals(vorherVon);
            vorherVon = e.von();
            final List<FormattedCharSequence> zeilen = z.umbrechen(e.text(), maxB);
            final int breite = zeilen.stream().mapToInt(z.font::width).max().orElse(0) + 10;
            final int blaseH = zeilen.size() * zeilenH + 6;
            final String absender = zu.name(e.von());
            final String status = i == letzterEigener ? statusText(e.zustand()) : null;
            final int statusFarbe = e.zustand() == Zustand.FEHLGESCHLAGEN ? -47814 : -7434605;
            l.add(new ChatSeite.Block() {
               @Override
               public int hoehe() {
                  return (nameZeigen ? 10 : 0) + blaseH + 3 + (status != null ? 10 : 0);
               }

               @Override
               public void zeichnen(Zeichner z2, int y) {
                  int by = y;
                  if (nameZeigen) {
                     z2.text(z2.gekuerzt(absender, z2.b - 20), z2.x + 10, by, -7434605);
                     by += 10;
                  }

                  int bx = e.eigen() ? z2.x + z2.b - 6 - breite : z2.x + 6;
                  z2.rund(bx, by, breite, blaseH, 6.0F, e.eigen() ? -16087809 : -12961220);

                  for (int k = 0; k < zeilen.size(); k++) {
                     z2.zeile(zeilen.get(k), bx + 5, by + 4 + k * zeilenH, -1);
                  }

                  if (status != null) {
                     z2.textRechts(status, z2.x + z2.b - 8, by + blaseH + 2, statusFarbe);
                  }
               }
            });
         }
      }

      return l;
   }

   private static String statusText(Zustand z) {
      return switch (z) {
         case WARTET -> "Wird gesendet …";
         case GESENDET -> "Gesendet";
         case ZUGESTELLT -> "Zugestellt";
         case FEHLGESCHLAGEN -> "Nicht zugestellt";
         case EMPFANGEN -> null;
         default -> throw new MatchException(null, null);
      };
   }

   private void senden() {
      String t = this.eingabe.text().strip();
      if (!t.isEmpty()) {
         HandyMod.schreiben(this.chat, t);
         this.eingabe.leeren();
         this.scroll = 0;
      }
   }

   @Override
   public boolean taste(int taste, int mods, HandyAnzeige s) {
      if (!Tastatur.enter(taste)) {
         return this.eingabe.taste(taste, mods);
      }

      if (this.darfSchreiben(HandyMod.zustand(), HandyMod.zustand().gruppe(this.chat))) {
         this.senden();
      }

      return true;
   }

   @Override
   public boolean zeichen(String c, HandyAnzeige s) {
      return this.eingabe.fokus() && this.eingabe.zeichen(c);
   }

   @Override
   public boolean textAktiv() {
      return this.eingabe.fokus();
   }

   @Override
   public void fokusLoesen() {
      this.eingabe.fokus(false);
   }

   @Override
   public boolean rad(double dy, HandyAnzeige s) {
      this.scroll = this.scroll + (int)Math.round(dy * 14.0);
      return true;
   }

   private interface Block {
      int hoehe();

      void zeichnen(Zeichner var1, int var2);
   }
}
