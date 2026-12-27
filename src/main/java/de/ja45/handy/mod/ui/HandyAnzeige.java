package de.ja45.handy.mod.ui;

import com.mojang.blaze3d.platform.InputConstants;
import de.ja45.handy.kern.Verbindungsstatus;
import de.ja45.handy.erweiterung.mitteilungen.Zentrale;
import de.ja45.handy.erweiterung.ui.AppWechsel;
import de.ja45.handy.erweiterung.ui.NeueStartSeite;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.Kamera;
import de.ja45.handy.mod.ModEinstellungen;
import de.ja45.handy.mod.Tasten;
import de.ja45.handy.mod.ui.seiten.ChatSeite;
import de.ja45.handy.mod.ui.seiten.KameraSeite;
import de.ja45.handy.mod.ui.seiten.SperrSeite;
import de.ja45.handy.mod.ui.seiten.StartSeite;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;

public final class HandyAnzeige {
   private static final DateTimeFormatter UHR = DateTimeFormatter.ofPattern("HH:mm");
   private static final long GLEITEN_MS = 160L;
   public static final int EINHEITEN_B = 180;
   private final Deque<Seite> stapel = new ArrayDeque<>();
   private boolean offen;
   private long letztesHome;
   private long umgeschaltet;
   private boolean klickTasteVorher;
   private float ursprungX;
   private float ursprungY;
   private float faktor = 1.0F;
   private float wippen;
   private List<Zeichner.Ziel> ziele = List.of();
   private Gehaeuse.Bereich bildschirm;

   public HandyAnzeige() {
      this.stapel.push(new SperrSeite());
   }

   public boolean offen() {
      return this.offen;
   }

   public boolean tippt() {
      return this.offen && this.aktuelle().textAktiv();
   }

   public boolean faengtTaste() {
      return this.offen && this.aktuelle().tastenAbfangen();
   }

   public Gehaeuse.Bereich bildschirm() {
      return this.bildschirm;
   }

   public void oeffnen(Seite start) {
      if (!this.offen) {
         this.offen = true;
         this.umgeschaltet = System.currentTimeMillis();
      }

      this.stapel.clear();
      this.stapel.push(start);
   }

   public void appOeffnen(Seite app) {
      this.oeffnen(new StartSeite());
      this.stapel.push(app);
   }

   public void umschalten() {
      if (this.offen) {
         this.schliessen();
      } else {
         this.oeffnen(new SperrSeite());
      }
   }

   public void schliessen() {
      if (this.offen) {
         Zentrale.schliessen(); // sonst läge sie beim nächsten Mal über dem Sperrbildschirm
         this.aktuelle().fokusLoesen();
         this.offen = false;
         this.umgeschaltet = System.currentTimeMillis();
         this.bedienenBeenden();
      }
   }

   public void oeffne(Seite s) {
      this.aktuelle().fokusLoesen();
      this.stapel.push(s);
   }

   public void zurueck() {
      this.aktuelle().fokusLoesen();
      if (this.stapel.size() > 1) {
         this.stapel.pop();
      }
   }

   public void home() {
      this.aktuelle().fokusLoesen();
      this.stapel.clear();
      this.stapel.push(new StartSeite());
   }

   public Seite aktuelle() {
      return this.stapel.peek();
   }

   public boolean zeigtChat(UUID chat) {
      return this.offen && this.aktuelle() instanceof ChatSeite c && c.chat().equals(chat);
   }

   public boolean bedient() {
      return Minecraft.getInstance().gui.screen() instanceof BedienScreen;
   }

   public void tastenPruefen() {
      Minecraft mc = Minecraft.getInstance();
      boolean unten = Tasten.physischGedrueckt(HandyMod.tasteKlicken());
      boolean neu = unten && !this.klickTasteVorher;
      this.klickTasteVorher = unten;
      boolean umschalten = "umschalten".equals(HandyMod.einstellungen().bedienen);
      boolean beschaeftigt = this.tippt() || this.faengtTaste();
      if (neu) {
         if (this.bedient()) {
            if (umschalten && !beschaeftigt) {
               this.bedienenBeenden();
            }
         } else if (this.offen && mc.gui.screen() == null && mc.player != null) {
            mc.gui.setScreen(new BedienScreen(this));
         }
      }

      if (!umschalten && !unten && !beschaeftigt && this.bedient()) {
         this.bedienenBeenden();
      }
   }

   public void bedienenBeenden() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.gui.screen() instanceof BedienScreen) {
         mc.gui.setScreen(null);
      }
   }

   public void klick(double guiX, double guiY) {
      this.aktuelle().fokusLoesen();
      double lx = (guiX - this.ursprungX) / this.faktor;
      double ly = (guiY - this.ursprungY) / this.faktor;

      for (int i = this.ziele.size() - 1; i >= 0; i--) {
         Zeichner.Ziel z = this.ziele.get(i);
         if (z.trifft(lx, ly)) {
            z.aktion().run();
            return;
         }
      }
   }

   /** Rechtsklick geht eine Seite zurück, außer die Seite braucht ihn selbst (Fahne in Minesweeper). */
   public void rechtsklick() {
      if (Zentrale.ebene() != Zentrale.Ebene.KEINE || !this.aktuelle().rechtsklick(this)) {
         this.zurueck();
      }
   }

   public void rad(double dy) {
      this.aktuelle().rad(dy, this);
   }

   public void taste(int taste, int mods, boolean wiederholt) {
      Seite s = this.aktuelle();
      if (!s.tastenAbfangen() || !wiederholt) {
         if (!s.taste(taste, mods, this)) {
            if (taste == InputConstants.KEY_ESCAPE) {
               s.fokusLoesen();
            }
         }
      }
   }

   public void zeichen(String c) {
      this.aktuelle().zeichen(c, this);
   }

   /** Höhe des Handys nach Modell und eingestellter Größe, bei {@code sh} GUI-Einheiten Bildschirmhöhe. */
   public static int hoehe(int sh, ModEinstellungen e) {
      return Math.min(sh - 8, Math.max(120, Math.round(sh * 0.74F * e.groesse * Gehaeuse.faktor(e.modell))));
   }

   public void zeichnenHud(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      this.tastenPruefen();
      long seit = System.currentTimeMillis() - this.umgeschaltet;
      float t = Math.min(1.0F, (float)seit / 160.0F);
      float sichtbar = this.offen ? 1.0F - (1.0F - t) * (1.0F - t) : 1.0F - t * t;
      if (!(sichtbar <= 0.0F) && !Kamera.laeuft()) {
         ModEinstellungen e = HandyMod.einstellungen();
         int sw = g.guiWidth();
         int sh = g.guiHeight();
         float verh = Gehaeuse.verhaeltnis(e.modell);
         int h = hoehe(sh, e);
         int b = Math.round(h / verh);
         h = Math.round(b * verh);

         float mitte = switch (e.position) {
            case "links" -> 0.26F;
            case "mitte" -> 0.5F;
            default -> 0.74F;
         };
         int x = Math.round(sw * mitte - b / 2.0F);
         int y = sh - h - 6;
         float wx = 0.0F;
         float wy = 0.0F;
         if (e.wippen && mc.player != null && !this.bedient() && !(this.aktuelle() instanceof KameraSeite)) {
            Vec3 v = mc.player.getDeltaMovement();
            float ziel = v.horizontalDistance() > 0.03 && mc.player.onGround() ? 1.0F : 0.0F;
            this.wippen = this.wippen + (ziel - this.wippen) * 0.08F;
            double zeit = System.currentTimeMillis() / 160.0;
            float richtung = "links".equals(e.position) ? -1.0F : 1.0F;
            wx = (float)(Math.sin(zeit) * 2.2 * this.wippen) * richtung;
            wy = (float)(Math.abs(Math.cos(zeit)) * 2.5 * this.wippen);
         }

         x += Math.round(wx);
         y += Math.round(wy + (1.0F - sichtbar) * (h + 12));
         int mausX = -1;
         int mausY = -1;
         if (this.bedient()) {
            mausX = (int)mc.mouseHandler.getScaledXPos(mc.getWindow());
            mausY = (int)mc.mouseHandler.getScaledYPos(mc.getWindow());
         }

         this.zeichnen(g, e, x, y, b, mausX, mausY);
         if (!this.offen) {
            this.ziele = List.of();
         }
      } else {
         this.ziele = List.of();
      }
   }

   public void zeichnen(GuiGraphicsExtractor g, ModEinstellungen e, int x, int y, int b, int mausGuiX, int mausGuiY) {
      int lb = 180;
      int lh = Math.round(180.0F * Gehaeuse.verhaeltnis(e.modell));
      float f = (float)b / lb;
      this.ursprungX = x;
      this.ursprungY = y;
      this.faktor = f;
      int mx = mausGuiX < 0 ? -1 : (int)Math.floor((mausGuiX - x) / f);
      int my = mausGuiY < 0 ? -1 : (int)Math.floor((mausGuiY - y) / f);
      g.nextStratum();
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(f, f);
      List<Zeichner.Ziel> neueZiele = new ArrayList<>();
      Zeichner aussen = new Zeichner(g, 0, 0, lb, lh, mx, my, f, neueZiele);
      Gehaeuse.Bereich s = Gehaeuse.rahmen(aussen, e.modell, e.farbe, 0, 0, lb, lh);
      this.bildschirm = new Gehaeuse.Bereich(Math.round(x + s.x() * f), Math.round(y + s.y() * f), Math.round(s.b() * f), Math.round(s.h() * f), s.radius() * f);
      Zeichner z = new Zeichner(g, s.x(), s.y(), s.b(), s.h(), mx, my, f, neueZiele);
      Seite seite = this.aktuelle();
      if (!seite.durchsichtig()) {
         z.rechteck(s.x(), s.y(), s.b(), s.h(), -16777216);
      }

      z.schere(s.x(), s.y(), s.x() + s.b(), s.y() + s.h());
      seite.zeichnen(z, this);
      z.schereAus();
      g.nextStratum();
      z.schere(s.x(), s.y(), s.x() + s.b(), s.y() + s.h());
      this.statusleiste(z, seite.dunkleStatusleiste());
      if (!Gehaeuse.hatHomeKnopf(e.modell)) {
         this.homeBalken(z, seite.dunkleStatusleiste() && Zentrale.ebene() == Zentrale.Ebene.KEINE);
      }

      z.schereAus();
      Gehaeuse.oben(z, e.modell, s);
      Gehaeuse.Kreis knopf = Gehaeuse.homeKnopf(e.modell, 0, 0, lb, lh);
      if (knopf != null) {
         int r = Math.round(knopf.r());
         if (aussen.ueber(Math.round(knopf.x()) - r, Math.round(knopf.y()) - r, 2 * r, 2 * r)) {
            aussen.kreis(knopf.x(), knopf.y(), knopf.r() - 1.5F, -12961218);
         }

         aussen.klickbar(Math.round(knopf.x()) - r, Math.round(knopf.y()) - r, 2 * r, 2 * r, this::homeTaste);
      }

      g.pose().popMatrix();
      this.ziele = neueZiele;
   }

   private void statusleiste(Zeichner z, boolean dunkel) {
      int farbe = dunkel ? -16777216 : -1;
      int y = z.y + 4;
      z.text(LocalTime.now().format(UHR), z.x + 12, y, farbe);
      Verbindungsstatus st = HandyMod.zustand().status();
      int rechts = z.x + z.b - 12;
      if (st == Verbindungsstatus.VERBUNDEN) {
         for (int i = 0; i < 4; i++) {
            int bh = 2 + i * 2;
            z.rund(rechts - (4 - i) * 3, y + 8 - bh, 2.0F, bh, 0.5F, farbe);
         }
      } else {
         boolean blink = st == Verbindungsstatus.VERBINDET && System.currentTimeMillis() / 400L % 2L == 0L;
         int leer = Farben.mitAlpha(farbe, blink ? 176 : 80);

         for (int i = 0; i < 4; i++) {
            int bh = 2 + i * 2;
            z.rund(rechts - (4 - i) * 3, y + 8 - bh, 2.0F, bh, 0.5F, leer);
         }
      }
   }

   private void homeBalken(Zeichner z, boolean dunkel) {
      int b = z.b / 3;
      float x = z.x + (z.b - b) / 2.0F;
      float y = z.y + z.h - 6.0F;
      z.rund(x, y, b, 2.5F, 1.25F, dunkel ? -16777216 : -1);
      z.klickbar(Math.round(x) - 6, Math.round(y) - 6, b + 12, 12, this::homeTaste);
   }

   /**
    * Home-Balken oder Home-Knopf: schließt zuerst Mitteilungs- oder Kontrollzentrum, sonst geht es zum Startbildschirm. Der
    * runde Knopf öffnet mit einem Doppeltipp die App-Übersicht, dieses Modell hat keinen Platz für den kleinen Knopf dafür.
    */
   private void homeTaste() {
      long jetzt = System.currentTimeMillis();
      boolean doppelt = jetzt - this.letztesHome < 400L;
      this.letztesHome = jetzt;
      if (Zentrale.ebene() != Zentrale.Ebene.KEINE) {
         Zentrale.schliessen();
      } else if (doppelt && Gehaeuse.hatHomeKnopf(HandyMod.einstellungen().modell)) {
         this.letztesHome = 0L;
         AppWechsel.uebersicht(this);
      } else {
         if (this.aktuelle() instanceof StartSeite) {
            NeueStartSeite.home();
         }

         this.home();
      }
   }
}
