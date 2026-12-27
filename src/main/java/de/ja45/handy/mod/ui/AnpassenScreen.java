package de.ja45.handy.mod.ui;

import com.mojang.blaze3d.Blaze3D;
import de.ja45.handy.erweiterung.hand.Schirmecken;
import de.ja45.handy.erweiterung.ui.Bausteine;
import de.ja45.handy.mod.Tastatur;
import com.mojang.blaze3d.platform.InputConstants;
import de.ja45.handy.kern.Tonliste;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ModEinstellungen;
import de.ja45.handy.mod.Tasten;
import de.ja45.handy.mod.Toene;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class AnpassenScreen extends Bildschirm {
   private static final int AKZENT = -7635969;
   private static final int PANEL = -233433575;
   private static final int KARTE = -14540249;
   private static final int KARTE_HELL = -13750731;
   private static final int GRAU = -6645082;
   private static final String[] REITER = new String[]{"Aussehen", "Töne", "Tasten", "Server"};
   private final Screen zurueck;
   private final HandyAnzeige vorschau = new HandyAnzeige();
   private final Eingabe adresse = new Eingabe(120, "host:25590");
   private int reiter;
   private int rollen;
   private int rollenMax;
   private KeyMapping wartet;
   private String meldung = "";
   private List<Zeichner.Ziel> ziele = List.of();

   public AnpassenScreen(Screen zurueck) {
      super(Component.literal("Handy anpassen"));
      this.zurueck = zurueck;
      this.vorschau.home();
      this.adresse.setzen(HandyMod.einstellungen().adresse);
   }

   @Override
   public void onClose() {
      HandyMod.einstellungen().speichern();
      this.minecraft.gui.setScreen(this.zurueck);
   }

   @Override
   protected void hintergrund(GuiGraphicsExtractor g) {
      g.fill(0, 0, this.width, this.height, -1610612736);
   }

   @Override
   protected void inhalt(GuiGraphicsExtractor g, int mx, int my) {
      ModEinstellungen e = HandyMod.einstellungen();
      int pb = Math.min(this.width - 20, 430);
      int ph = Math.min(this.height - (this.height < 280 ? 8 : 20), 260);
      int px = (this.width - pb) / 2;
      int py = (this.height - ph) / 2;
      Zeichner z = new Zeichner(g, 0, 0, this.width, this.height, mx, my);
      z.rund(px, py, pb, ph, 10.0F, -233433575);
      z.rund(px + 0.5F, py + 0.5F, pb - 1, 1.0F, 0.5F, 587202559);
      z.text("Handy anpassen", px + 12, py + 10, -1);
      z.link("Fertig", px + pb - 12 - this.font.width("Fertig"), py + 10, -7635969, this::onClose);
      int vh = ph - 40;
      float faktor = Gehaeuse.faktor(e.modell);
      int hh = Math.round(vh * Math.min(1.0F, faktor));
      int hb = Math.round(hh / Gehaeuse.verhaeltnis(e.modell));
      int vx = px + 14 + (110 - hb) / 2;
      int vy = py + 28 + (vh - hh) / 2;
      z.rund(px + 10, py + 26, 118.0F, vh + 4, 8.0F, -14540249);
      Schirmecken.dahinter = -14540249;
      this.vorschau.zeichnen(g, e, vx, vy, hb, -1, -1);
      Schirmecken.dahinter = 0;
      int rx = px + 138;
      int ry = py + 28;
      int rb = pb - 150;
      int x = rx;

      for (int i = 0; i < REITER.length; i++) {
         int b = this.font.width(REITER[i]) + 14;
         int nr = i;
         boolean an = i == this.reiter;
         z.rund(x, ry, b, 15.0F, 7.5F, an ? -7635969 : (z.ueber(x, ry, b, 15) ? -13750731 : -14540249));
         z.textMitte(REITER[i], x + b / 2, ry + 4, an ? -1 : -6645082);
         z.klickbar(x, ry, b, 15, () -> {
            this.reiter = nr;
            this.wartet = null;
            this.rollen = 0;
            this.adresse.fokus(false);
         });
         x += b + 4;
      }

      // Der Inhalt rollt, wenn er nicht in das Fenster passt
      int oben = ry + 20;
      int unten = py + ph - (this.meldung.isEmpty() ? 5 : 18);
      int erstes = z.ziele().size();
      z.schere(rx - 2, oben, rx + rb + 2, unten);
      int y = ry + 24 - this.rollen;
      int ende = this.rollen + switch (this.reiter) {
         case 0 -> this.aussehen(z, e, rx, y, rb);
         case 1 -> this.toene(z, e, rx, y, rb);
         case 2 -> this.tasten(z, rx, y, rb);
         default -> this.server(z, e, rx, y, rb);
      };
      z.schereAus();
      List<Zeichner.Ziel> inhalt = z.ziele().subList(erstes, z.ziele().size());
      inhalt.removeIf(k -> k.y() + k.h() / 2 < oben || k.y() + k.h() / 2 >= unten);
      this.rollenMax = Math.max(0, ende - unten);
      this.rollen = Math.min(this.rollen, this.rollenMax);
      if (this.rollenMax > 0) {
         float sichtbar = unten - oben;
         float balken = sichtbar * sichtbar / (sichtbar + this.rollenMax);
         z.rund(px + pb - 6, oben + (sichtbar - balken) * this.rollen / this.rollenMax, 2.0F, balken, 1.0F, 1627389951);
      }

      if (!this.meldung.isEmpty()) {
         z.text(z.gekuerzt(this.meldung, rb), rx, py + ph - 14, -6645082);
      }

      this.ziele = z.ziele();
   }

   private int aussehen(Zeichner z, ModEinstellungen e, int x, int y, int b) {
      y = this.titel(z, "Modell", x, y);
      int cx = x;

      for (int i = 0; i < Gehaeuse.MODELLE.length; i++) {
         String id = Gehaeuse.MODELLE[i];
         cx = this.chip(z, cx, y, Gehaeuse.MODELL_NAMEN[i], id.equals(e.modell), () -> e.modell = id) + 4;
      }

      y += 22;
      y = this.titel(z, "Farbe", x, y);

      for (int i = 0; i < Gehaeuse.FARBEN.length; i++) {
         int f = Gehaeuse.FARBEN[i];
         float mx = x + 8 + i * 20;
         float my = y + 7;
         if (f == e.farbe) {
            z.kreis(mx, my, 8.5F, -7635969);
         }

         z.kreis(mx, my, 7.5F, f == e.farbe ? f : 0xFF5A5A62); // sonst ist Schwarz auf dem dunklen Grund nicht zu sehen
         z.kreis(mx, my, 7.0F, f);
         z.klickbar(Math.round(mx) - 8, Math.round(my) - 8, 16, 16, () -> e.farbe = f);
      }

      int fi = Gehaeuse.farbIndex(e.farbe);
      z.text(Gehaeuse.FARB_NAMEN[fi], x + 8 + Gehaeuse.FARBEN.length * 20, y + 3, -6645082);
      y += 22;
      y = this.titel(z, "Größe", x, y);
      y = this.regler(z, x, y, b, Math.round(e.groesse * 100.0F) + " %", () -> groesse(e, -0.05F), () -> groesse(e, 0.05F));
      y = this.titel(z, "In welcher Hand", x, y);
      cx = x;
      String[][] pos = new String[][]{{"links", "Links"}, {"mitte", "Mitte"}, {"rechts", "Rechts"}};

      for (String[] p : pos) {
         cx = this.chip(z, cx, y, p[1], p[0].equals(e.position), () -> e.position = p[0]) + 4;
      }

      String wippen = Bausteine.passend(z, x + b - cx - 34, "Wippen beim Laufen", "Wippen");
      z.text(wippen, cx + 10, y + 4, -1);
      z.schalter(cx + 14 + this.font.width(wippen), y + 2, e.wippen, () -> e.wippen = !e.wippen);
      y += 22;
      y = this.titel(z, "Hintergrund", x, y);
      List<String> hg = Hintergruende.verfuegbar();
      int halb = (b - 6) / 2;
      this.auswahl(z, x, y, halb, "Sperr: ", hg, e.hintergrundSperr, Hintergruende::name, id -> e.hintergrundSperr = id);
      this.auswahl(z, x + halb + 6, y, halb, "Start: ", hg, e.hintergrundStart, Hintergruende::name, id -> e.hintergrundStart = id);
      y += 20;
      z.link("Ordner für eigene Bilder öffnen", x, y + 2, -7635969, () -> Blaze3D.openPath(Hintergruende.ordner()));
      return y + 14;
   }

   private int toene(Zeichner z, ModEinstellungen e, int x, int y, int b) {
      List<String> liste = Toene.liste();
      y = this.titel(z, "Nachrichtenton", x, y);
      this.auswahl(z, x, y, b, "", liste, e.tonNachricht, Tonliste::anzeigename, id -> {
         e.tonNachricht = id;
         Toene.spielen(id);
      });
      y += 22;
      y = this.titel(z, "Klingelton (für Anrufe)", x, y);
      this.auswahl(z, x, y, b, "", liste, e.tonAnruf, Tonliste::anzeigename, id -> {
         e.tonAnruf = id;
         Toene.spielen(id);
      });
      y += 22;
      y = this.titel(z, "Lautstärke", x, y);
      y = this.regler(z, x, y, b, Math.round(e.lautstaerke * 100.0F) + " %", () -> lautstaerke(e, -0.1F), () -> lautstaerke(e, 0.1F));
      z.text("Nicht stören", x, y + 2, -1);
      z.schalter(x + this.font.width("Nicht stören") + 8, y, e.nichtStoeren, () -> e.nichtStoeren = !e.nichtStoeren);
      y += 20;

      for (FormattedCharSequence zeile : z.umbrechen("Eigene Töne: .ogg-Dateien in den Ordner legen, dann hier auswählen.", b)) {
         z.zeile(zeile, x, y, -6645082);
         y += 10;
      }

      z.link("Ordner öffnen", x, y + 3, -7635969, () -> Blaze3D.openPath(Toene.ordner()));
      return y + 15;
   }

   private int tasten(Zeichner z, int x, int y, int b) {
      ModEinstellungen ein = HandyMod.einstellungen();
      y = this.titel(z, "Klick-Taste (Maus frei fürs Handy)", x, y);
      int cx = this.chip(z, x, y, "Gedrückt halten", "halten".equals(ein.bedienen), () -> ein.bedienen = "halten") + 4;
      this.chip(z, cx, y, "Einmal drücken (an/aus)", "umschalten".equals(ein.bedienen), () -> ein.bedienen = "umschalten");
      y += 22;

      for (Tasten.Eintrag e : Tasten.alle()) {
         KeyMapping k = e.mapping();
         z.rund(x, y, b, 17.0F, 5.0F, -14540249);
         z.text(e.name(), x + 7, y + 5, -1);
         String wert = k == this.wartet ? "Taste drücken …" : Tasten.anzeige(k);
         int kb = Math.max(46, this.font.width(wert) + 12);
         boolean konflikt = Tasten.konflikt(k);
         int f = k == this.wartet ? -7635969 : (konflikt ? -7721426 : -13750731);
         int kx = x + b - kb - 3;
         z.rund(kx, y + 2, kb, 13.0F, 6.5F, z.ueber(kx, y + 2, kb, 13) ? Zeichner.heller(f) : f);
         z.textMitte(wert, kx + kb / 2, y + 5, -1);
         z.klickbar(kx, y + 2, kb, 13, () -> this.wartet = k);
         y += 20;
      }

      for (FormattedCharSequence zeile : z.umbrechen("Klick auf eine Taste, dann die neue drücken. Esc = keine Taste. Rot = doppelt belegt.", b)) {
         z.zeile(zeile, x, y + 2, -6645082);
         y += 10;
      }

      z.link("Alle zurücksetzen", x, y + 6, -7635969, () -> {
         Tasten.alle().forEach(t -> Tasten.standard(t.mapping()));
         this.wartet = null;
      });
      return y + 18;
   }

   private int server(Zeichner z, ModEinstellungen e, int x, int y, int b) {
      y = this.titel(z, "Adresse des Handy-Servers", x, y);
      this.adresse.zeichnen(z, x, y, b, 15);
      y += 20;
      z.rund(x, y, 130.0F, 15.0F, 7.5F, z.ueber(x, y, 130, 15) ? Zeichner.heller(-7635969) : -7635969);
      z.textMitte("Speichern & verbinden", x + 65, y + 4, -1);
      z.klickbar(x, y, 130, 15, this::adresseSpeichern);
      y += 24;
      y = this.titel(z, "Status", x, y);

      for (FormattedCharSequence zeile : z.umbrechen(Texte.statusLang(HandyMod.zustand().status()), b)) {
         z.zeile(zeile, x, y, -1);
         y += 10;
      }

      String name = HandyMod.zustand().meinName();
      if (!name.isEmpty()) {
         z.text("Angemeldet als " + name, x, y + 4, -6645082);
         y += 14;
      }

      return y;
   }

   private int titel(Zeichner z, String t, int x, int y) {
      z.text(t, x, y, -6645082);
      return y + 11;
   }

   private int chip(Zeichner z, int x, int y, String text, boolean an, Runnable aktion) {
      int b = this.font.width(text) + 14;
      z.rund(x, y, b, 15.0F, 7.5F, an ? -7635969 : (z.ueber(x, y, b, 15) ? -13750731 : -14540249));
      z.textMitte(text, x + b / 2, y + 4, an ? -1 : -6645082);
      z.klickbar(x, y, b, 15, aktion);
      return x + b;
   }

   private int regler(Zeichner z, int x, int y, int b, String wert, Runnable weniger, Runnable mehr) {
      z.rund(x, y, 120.0F, 15.0F, 7.5F, -14540249);
      this.chip(z, x, y, "−", false, weniger);
      z.textMitte(wert, x + 60, y + 4, -1);
      int pb = this.font.width("+") + 14;
      this.chip(z, x + 120 - pb, y, "+", false, mehr);
      return y + 22;
   }

   private void auswahl(Zeichner z, int x, int y, int b, String vor, List<String> liste, String aktuell, Function<String, String> name, Consumer<String> setzen) {
      int i = Math.max(0, liste.indexOf(aktuell));
      z.rund(x, y, b, 15.0F, 7.5F, -14540249);
      z.textMitte(z.gekuerzt(vor + name.apply(liste.get(i)), b - 30), x + b / 2, y + 4, -1);
      String vorher = liste.get(Math.floorMod(i - 1, liste.size()));
      String nachher = liste.get(Math.floorMod(i + 1, liste.size()));
      z.link("‹", x + 6, y + 4, -7635969, () -> setzen.accept(vorher));
      z.link("›", x + b - 10, y + 4, -7635969, () -> setzen.accept(nachher));
   }

   private static void groesse(ModEinstellungen e, float d) {
      e.groesse = Math.max(0.7F, Math.min(1.3F, Math.round((e.groesse + d) * 100.0F) / 100.0F));
   }

   private static void lautstaerke(ModEinstellungen e, float d) {
      e.lautstaerke = Math.max(0.0F, Math.min(1.0F, Math.round((e.lautstaerke + d) * 10.0F) / 10.0F));
   }

   /** Wird gerade die Adresse getippt? Dann braucht das Spiel die Texteingabe. */
   public boolean schreibt() {
      return this.adresse.fokus();
   }

   private void adresseSpeichern() {
      ModEinstellungen e = HandyMod.einstellungen();
      String neu = this.adresse.text().strip();
      if (!neu.equals(e.adresse)) {
         e.adresse = neu;
         e.fingerabdruck = "";
      }

      e.speichern();
      HandyMod.neuVerbinden();
      this.meldung = "Gespeichert – verbinde …";
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent ev, boolean doppelt) {
      if (ev.button() == InputConstants.MOUSE_BUTTON_LEFT) {
         this.adresse.fokus(false);
         if (this.wartet != null) {
            this.wartet = null;
         }

         for (int i = this.ziele.size() - 1; i >= 0; i--) {
            Zeichner.Ziel ziel = this.ziele.get(i);
            if (ziel.trifft(ev.x(), ev.y())) {
               ziel.aktion().run();
               HandyMod.einstellungen().speichern();
               return true;
            }
         }
      }

      return super.mouseClicked(ev, doppelt);
   }

   @Override
   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      this.rollen = Math.max(0, Math.min(this.rollenMax, this.rollen - (int)Math.round(sy * 14)));
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent ev) {
      if (this.wartet != null) {
         Tasten.setzen(this.wartet, ev.key() == InputConstants.KEY_ESCAPE ? Tastatur.KEINE : ev.key());
         this.wartet = null;
         return true;
      }

      if (this.adresse.fokus()) {
         if (Tastatur.enter(ev.key())) {
            this.adresseSpeichern();
            this.adresse.fokus(false);
            return true;
         }

         if (ev.key() == InputConstants.KEY_ESCAPE) {
            this.adresse.fokus(false);
            return true;
         }

         if (this.adresse.taste(ev.key(), ev.modifiers())) {
            return true;
         }
      }

      return super.keyPressed(ev);
   }

   @Override
   public boolean charTyped(CharacterEvent ev) {
      return this.adresse.fokus() && this.adresse.zeichen(Character.toString(ev.codepoint())) ? true : super.charTyped(ev);
   }
}
