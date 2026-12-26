package de.ja45.handy.erweiterung.test;

import de.ja45.handy.erweiterung.integration.ErweiterungsApps;
import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.mitteilungen.Mitteilungen;
import de.ja45.handy.erweiterung.mitteilungen.Zentrale;
import de.ja45.handy.erweiterung.mixin.HandyAnzeigeZugriff;
import de.ja45.handy.erweiterung.musik.Musik;
import de.ja45.handy.erweiterung.taschenlampe.Taschenlampe;
import de.ja45.handy.erweiterung.ui.AppWechsel;
import de.ja45.handy.erweiterung.ui.AppWechslerSeite;
import de.ja45.handy.erweiterung.ui.NeueStartSeite;
import de.ja45.handy.erweiterung.werkzeuge.rechner.RechnerSeite;
import de.ja45.handy.erweiterung.werkzeuge.uhr.Uhr;
import de.ja45.handy.erweiterung.werkzeuge.uhr.UhrSeite;
import de.ja45.handy.erweiterung.werkzeuge.zeit.WetterSeite;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.Kamera;
import de.ja45.handy.mod.Tasten;
import de.ja45.handy.mod.ui.AnpassenScreen;
import de.ja45.handy.mod.ui.Gehaeuse;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Hintergruende;
import de.ja45.handy.mod.ui.seiten.EinstellungenSeite;
import de.ja45.handy.mod.ui.seiten.FotoSeite;
import de.ja45.handy.mod.ui.seiten.SperrSeite;
import de.ja45.handy.mod.ui.seiten.StartSeite;
import de.ja45.handy.mod.ui.seiten.TastenSeite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Was beim Ausprobieren aller Apps aufgefallen ist, damit es nicht wiederkommt. */
@SuppressWarnings("UnstableApiUsage")
final class FundeTest {
    private FundeTest() {
    }

    static void test(ClientGameTestContext ctx, TestSingleplayerContext welt, BiConsumer<String, Boolean> pruefen) {
        String modell = ctx.computeOnClient(mc -> HandyMod.einstellungen().modell);
        // Home-Balken schließt erst die Mitteilungszentrale, dann die App
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().modell = "insel";
            HandyMod.anzeige().appOeffnen(new RechnerSeite());
            Mitteilungen.alleLoeschen();
            Mitteilungen.hinzufuegen("Family Link", "app_familylink", "Family Link",
                    "Keine Antwort von Lisa. Code falsch oder abgelaufen, oder Lisa hat die Mod nicht.", null);
            Mitteilungen.hinzufuegen("Messenger", "app_messenger", "Freundschaftsanfrage", "Tom möchte mit dir befreundet sein und wartet auf dich.", null);
            Mitteilungen.hinzufuegen("Uhr", "app_uhr", "Wecker", "12:00", null);
        });
        ctx.waitTicks(12);
        ctx.takeScreenshot("funde_01_banner");
        ctx.runOnClient(mc -> Zentrale.oeffnen(Zentrale.Ebene.MITTEILUNGEN));
        ctx.waitTicks(16);
        ctx.takeScreenshot("funde_02_mitteilungen");
        home(ctx);
        pruefen.accept("Home-Balken: schließt zuerst die Mitteilungen", ctx.computeOnClient(mc -> Zentrale.ebene() == Zentrale.Ebene.KEINE
                && HandyMod.anzeige().aktuelle() instanceof RechnerSeite));
        home(ctx);
        pruefen.accept("Home-Balken: danach zum Startbildschirm", ctx.computeOnClient(mc -> HandyMod.anzeige().aktuelle() instanceof StartSeite));
        ctx.runOnClient(mc -> {
            Zentrale.oeffnen(Zentrale.Ebene.KONTROLL);
            Musik.lautstaerke(0.3f);
            if (!Taschenlampe.an()) {
                Taschenlampe.umschalten();
            }
        });
        ctx.waitTicks(16);
        ctx.takeScreenshot("funde_03_kontrollzentrum");
        ctx.runOnClient(mc -> {
            Taschenlampe.umschalten();
            HandyMod.anzeige().schliessen();
        });
        ctx.waitTicks(4);
        ctx.runOnClient(mc -> HandyMod.anzeige().umschalten());
        ctx.waitTicks(6);
        pruefen.accept("Weglegen schließt das Kontrollzentrum", ctx.computeOnClient(mc -> Zentrale.ebene() == Zentrale.Ebene.KEINE));

        // Sperrbildschirm ist keine App
        ctx.runOnClient(mc -> {
            AppWechsel.alleSchliessen();
            HandyMod.anzeige().home();
            HandyMod.anzeige().oeffnen(new SperrSeite());
            HandyMod.anzeige().home();
        });
        pruefen.accept("App-Übersicht: ohne Sperrbildschirm " + ctx.computeOnClient(mc -> AppWechsel.liste().stream().map(e -> e.name).toList()),
                ctx.computeOnClient(mc -> AppWechsel.liste().isEmpty()));

        // Kürzeres Modell: Startbildschirm bleibt, wie er ist, und die Einstellungen sind ganz erreichbar
        for (String app : List.of("uhr", "karte", "wetter", "rezepte", "snake", "pixelgram", "haustier", "orakel")) {
            ctx.runOnClient(mc -> ErweiterungsApps.installationen().sofortInstallieren(app));
        }
        ctx.waitTicks(6);
        List<List<String>> vorher = seiten(ctx);
        modell(ctx, "klassisch");
        ctx.takeScreenshot("funde_04_klassisch");
        List<List<String>> kurz = seiten(ctx);
        modell(ctx, "insel");
        pruefen.accept("Startbildschirm: Klassisch und zurück räumt nichts um (" + groessen(vorher) + " → " + groessen(kurz) + " → " + groessen(seiten(ctx)) + ")",
                kurz.size() >= vorher.size() && !kurz.equals(vorher) && vorher.equals(seiten(ctx)));
        modell(ctx, "klassisch");
        ctx.runOnClient(mc -> HandyMod.anzeige().oeffne(new EinstellungenSeite()));
        ctx.waitTicks(4);
        boolean rollt = ctx.computeOnClient(mc -> HandyMod.anzeige().aktuelle().rad(-20, HandyMod.anzeige()));
        ctx.waitTicks(20);
        ctx.takeScreenshot("funde_05_einstellungen_klassisch");
        pruefen.accept("Klassisch: Einstellungen rollen bis zur Modellwahl", rollt);
        ctx.runOnClient(mc -> {
            AppWechsel.alleSchliessen();
            HandyMod.anzeige().appOeffnen(new RechnerSeite());
        });
        ctx.waitTicks(4);
        ctx.runOnClient(mc -> {
            knopf();
            knopf();
        });
        ctx.waitTicks(12);
        ctx.takeScreenshot("funde_06_doppeltipp");
        pruefen.accept("Klassisch: Doppeltipp auf den Home-Knopf öffnet die App-Übersicht",
                ctx.computeOnClient(mc -> HandyMod.anzeige().aktuelle() instanceof AppWechslerSeite && AppWechsel.liste().size() == 1));

        // Vorschau in „Handy anpassen“
        for (String m : List.of("insel", "gross")) {
            ctx.runOnClient(mc -> {
                HandyMod.einstellungen().modell = m;
                mc.gui.setScreen(new AnpassenScreen(null));
            });
            ctx.waitTicks(8);
            ctx.takeScreenshot("funde_07_anpassen_" + m);
        }
        ctx.runOnClient(mc -> mc.gui.setScreen(null));
        modell(ctx, "insel");

        // Tasten
        ctx.runOnClient(mc -> HandyMod.anzeige().oeffne(new TastenSeite()));
        ctx.waitTicks(6);
        ctx.takeScreenshot("funde_08_tasten");
        pruefen.accept("Tasten: keine der Handy-Tasten ist ab Werk doppelt belegt " + ctx.computeOnClient(mc -> Tasten.alle().stream()
                .filter(e -> Tasten.konflikt(e.mapping())).map(Tasten.Eintrag::name).toList()), ctx.computeOnClient(mc -> Tasten.alle().stream().noneMatch(e -> Tasten.konflikt(e.mapping()))));

        // Einzelnes Foto im echten Seitenverhältnis
        Path foto = ctx.computeOnClient(mc -> Kamera.ordner().resolve("funde-test.png"));
        try {
            Files.createDirectories(foto.getParent());
            BufferedImage b = new BufferedImage(588, 994, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = b.createGraphics();
            g.setColor(new Color(0x2F6FDB));
            g.fillRect(0, 0, 588, 994);
            g.setColor(new Color(0xFFD60A));
            g.setStroke(new java.awt.BasicStroke(24));
            g.drawRect(12, 12, 564, 970);
            g.dispose();
            ImageIO.write(b, "png", foto.toFile());
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        ctx.runOnClient(mc -> {
            Hintergruende.neuLaden();
            HandyMod.anzeige().oeffne(new FotoSeite(foto));
        });
        ctx.waitTicks(10);
        ctx.takeScreenshot("funde_09_foto");
        pruefen.accept("Foto: Seitenverhältnis stimmt", Math.abs(ctx.computeOnClient(mc -> Hintergruende.verhaeltnis("foto:funde-test.png", 0)) - 588f / 994) < 0.01f);
        ctx.runOnClient(mc -> {
            HandyMod.anzeige().zurueck();
            foto.toFile().delete();
            Hintergruende.neuLaden();
        });

        // Uhr: alle Schnellwahlen, viele Runden
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new UhrSeite(2)));
        ctx.waitTicks(6);
        ctx.takeScreenshot("funde_10_timer");
        ctx.runOnClient(mc -> {
            Uhr.STOPPUHR.zuruecksetzen();
            long t = System.currentTimeMillis() - 60_000;
            Uhr.STOPPUHR.startStopp(t);
            for (int i = 1; i <= 15; i++) {
                Uhr.STOPPUHR.runde(t + i * 3_100L);
            }
            HandyIntegration.oeffnen(new UhrSeite(1));
        });
        ctx.waitTicks(4);
        boolean runden = ctx.computeOnClient(mc -> HandyMod.anzeige().aktuelle().rad(-30, HandyMod.anzeige()));
        ctx.waitTicks(20);
        ctx.takeScreenshot("funde_11_stoppuhr");
        pruefen.accept("Stoppuhr: alle Runden erreichbar", runden);
        ctx.runOnClient(mc -> {
            Uhr.STOPPUHR.startStopp(System.currentTimeMillis());
            Uhr.STOPPUHR.zuruecksetzen();
        });

        // Rechner mit großer Zahl, Wetter bei Gewitter am Tag
        ctx.runOnClient(mc -> {
            RechnerSeite r = new RechnerSeite();
            RechnerSeite.rechner().allesLoeschen();
            RechnerSeite.rechner().eingeben("5000000000*3");
            r.druecken("=");
            HandyIntegration.oeffnen(r);
        });
        ctx.waitTicks(6);
        ctx.takeScreenshot("funde_12_rechner");
        ctx.runOnClient(mc -> RechnerSeite.rechner().allesLoeschen());
        welt.getServer().runCommand("time set noon");
        welt.getServer().runCommand("weather thunder");
        ctx.waitTicks(130);
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new WetterSeite()));
        ctx.waitTicks(6);
        ctx.takeScreenshot("funde_13_gewitter");
        welt.getServer().runCommand("weather clear");
        ctx.runOnClient(mc -> {
            HandyMod.anzeige().home();
            NeueStartSeite.nachOben();
            Mitteilungen.alleLoeschen();
        });
        ctx.waitTicks(6);
        ctx.takeScreenshot("funde_14_start");

        // Pop-up bei geschlossenem Handy
        ctx.runOnClient(mc -> {
            HandyMod.anzeige().schliessen();
            Mitteilungen.hinzufuegen("Family Link", "app_familylink", "Family Link", "Verbunden! Lisa kann jetzt deine Berechtigungen einstellen.", null);
            Mitteilungen.hinzufuegen("Messenger", "app_messenger", "Tom", "Bist du da? Ich stehe vor deinem Haus und komme nicht hinein.", null);
        });
        ctx.waitTicks(14);
        ctx.takeScreenshot("funde_15_popup");
        ctx.runOnClient(mc -> {
            Mitteilungen.alleLoeschen();
            HandyMod.anzeige().umschalten();
            HandyMod.anzeige().home();
            HandyMod.einstellungen().modell = modell;
        });
        ctx.waitTicks(8);
    }

    private static List<List<String>> seiten(ClientGameTestContext ctx) {
        return ctx.computeOnClient(mc -> {
            List<List<String>> l = new ArrayList<>();
            for (int i = 0; i < NeueStartSeite.seitenAnzahl(); i++) {
                l.add(NeueStartSeite.appsAufSeite(i));
            }
            return l;
        });
    }

    private static List<Integer> groessen(List<List<String>> seiten) {
        return seiten.stream().map(List::size).toList();
    }

    private static void modell(ClientGameTestContext ctx, String m) {
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().modell = m;
            HandyMod.anzeige().home();
        });
        ctx.waitTicks(10);
    }

    /** Tippt auf den Home-Balken des Modells „Insel“. */
    private static void home(ClientGameTestContext ctx) {
        ctx.runOnClient(mc -> {
            int rand = Math.round(HandyAnzeige.EINHEITEN_B * 0.035f);
            tippen(HandyAnzeige.EINHEITEN_B / 2f, HandyAnzeige.EINHEITEN_B * Gehaeuse.verhaeltnis("insel") - rand - 5);
        });
        ctx.waitTicks(14);
    }

    private static void knopf() {
        String m = HandyMod.einstellungen().modell;
        Gehaeuse.Kreis k = Gehaeuse.homeKnopf(m, 0, 0, HandyAnzeige.EINHEITEN_B, Math.round(HandyAnzeige.EINHEITEN_B * Gehaeuse.verhaeltnis(m)));
        tippen(k.x(), k.y());
    }

    /** Löst die oberste Tippfläche an diesem Punkt des Handys aus, wie ein Klick. */
    private static void tippen(float x, float y) {
        var ziele = ((HandyAnzeigeZugriff) (Object) HandyMod.anzeige()).handyErweiterung$ziele();
        for (int i = ziele.size() - 1; i >= 0; i--) {
            if (ziele.get(i).trifft(x, y)) {
                ziele.get(i).aktion().run();
                return;
            }
        }
    }
}
