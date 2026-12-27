package de.ja45.handy.erweiterung.test;

import com.mojang.blaze3d.platform.InputConstants;
import de.ja45.handy.erweiterung.familylink.ui.BeitretenSeite;
import de.ja45.handy.erweiterung.hand.InventarHandy;
import de.ja45.handy.erweiterung.integration.ErweiterungsApps;
import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.mitteilungen.Mitteilungen;
import de.ja45.handy.erweiterung.mitteilungen.Zentrale;
import de.ja45.handy.erweiterung.mixin.HandyAnzeigeZugriff;
import de.ja45.handy.erweiterung.mixin.RezeptbuchZugriff;
import de.ja45.handy.erweiterung.musik.Musik;
import de.ja45.handy.erweiterung.spass.Haustier;
import de.ja45.handy.erweiterung.spass.MobRadar;
import de.ja45.handy.erweiterung.spass.OrakelSeite;
import de.ja45.handy.erweiterung.spass.Schrittzaehler;
import de.ja45.handy.erweiterung.spass.Spass;
import de.ja45.handy.erweiterung.spass.WuerfelSeite;
import de.ja45.handy.erweiterung.spiele.blockblast.BlockBlast;
import de.ja45.handy.erweiterung.spiele.blockblast.BlockBlastSeite;
import de.ja45.handy.erweiterung.spiele.blockblast.BlockBlastSpiel;
import de.ja45.handy.erweiterung.spiele.flatterhuhn.FlatterhuhnSeite;
import de.ja45.handy.erweiterung.spiele.flatterhuhn.FlatterhuhnSpiel;
import de.ja45.handy.erweiterung.spiele.memory.MemorySeite;
import de.ja45.handy.erweiterung.spiele.memory.MemorySpiel;
import de.ja45.handy.erweiterung.spiele.minesweeper.MinesweeperSeite;
import de.ja45.handy.erweiterung.spiele.minesweeper.MinesweeperSpiel;
import de.ja45.handy.erweiterung.spiele.snake.SnakeSeite;
import de.ja45.handy.erweiterung.spiele.snake.SnakeSpiel;
import de.ja45.handy.erweiterung.spiele.zwei048.Seite2048;
import de.ja45.handy.erweiterung.taschenlampe.Taschenlampe;
import de.ja45.handy.erweiterung.ui.AppWechsel;
import de.ja45.handy.erweiterung.ui.AppWechslerSeite;
import de.ja45.handy.erweiterung.ui.NeueStartSeite;
import de.ja45.handy.erweiterung.visuals.Visuals;
import de.ja45.handy.erweiterung.visuals.hud.HudEditor;
import de.ja45.handy.erweiterung.visuals.ui.FreundeSeite;
import de.ja45.handy.erweiterung.visuals.ui.ModulSeite;
import de.ja45.handy.erweiterung.visuals.ui.ProfileSeite;
import de.ja45.handy.erweiterung.werkzeuge.bauliste.Bauliste;
import de.ja45.handy.erweiterung.werkzeuge.bauliste.BaulisteSeite;
import de.ja45.handy.erweiterung.werkzeuge.bauliste.ItemWahlSeite;
import de.ja45.handy.erweiterung.werkzeuge.farm.FarmSeite;
import de.ja45.handy.erweiterung.werkzeuge.fuchs.FuchsZaehler;
import de.ja45.handy.erweiterung.werkzeuge.fuchs.FuchsZaehlerSeite;
import de.ja45.handy.erweiterung.werkzeuge.karte.Karte;
import de.ja45.handy.erweiterung.werkzeuge.karte.KarteSeite;
import de.ja45.handy.erweiterung.werkzeuge.notizen.Notizen;
import de.ja45.handy.erweiterung.werkzeuge.notizen.NotizenSeite;
import de.ja45.handy.erweiterung.werkzeuge.rechner.RechnerSeite;
import de.ja45.handy.erweiterung.werkzeuge.rezepte.RezeptSeite;
import de.ja45.handy.erweiterung.werkzeuge.rezepte.Rezepte;
import de.ja45.handy.erweiterung.werkzeuge.tod.TodSeite;
import de.ja45.handy.erweiterung.werkzeuge.tod.Tode;
import de.ja45.handy.erweiterung.werkzeuge.uhr.Uhr;
import de.ja45.handy.erweiterung.werkzeuge.uhr.UhrSeite;
import de.ja45.handy.erweiterung.werkzeuge.zeit.WetterSeite;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.Kamera;
import de.ja45.handy.mod.Tastatur;
import de.ja45.handy.mod.Tasten;
import de.ja45.handy.mod.ui.AnpassenScreen;
import de.ja45.handy.mod.ui.BedienScreen;
import de.ja45.handy.mod.ui.Gehaeuse;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Hintergruende;
import de.ja45.handy.mod.ui.seiten.EinstellungenSeite;
import de.ja45.handy.mod.ui.seiten.FotoSeite;
import de.ja45.handy.mod.ui.seiten.KameraSeite;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.LevelResource;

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
                ctx.computeOnClient(mc -> HandyMod.anzeige().aktuelle() instanceof AppWechslerSeite && AppWechsel.liste().get(0).name.equals("Rechner")));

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

    /** Einzelspiele mit echter Maus: Klick, Rechtsklick, Ziehen, Pause in der App-Übersicht, Weiterspielen. */
    static void spiele(ClientGameTestContext ctx, BiConsumer<String, Boolean> pruefen) {
        String bedienen = ctx.computeOnClient(mc -> HandyMod.einstellungen().bedienen);
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().bedienen = "umschalten"; // sonst ist die Maus ohne gehaltene Alt-Taste gleich wieder weg
            if (!HandyMod.anzeige().offen()) {
                HandyMod.anzeige().umschalten();
            }
            HandyMod.anzeige().home();
            mc.gui.setScreen(new BedienScreen(HandyMod.anzeige()));
            AppWechsel.alleSchliessen();
            HandyIntegration.oeffnen(new BlockBlastSeite());
        });
        ctx.waitTicks(14);
        // Das Brett ist die größte Tippfläche
        int[] brett = ctx.computeOnClient(mc -> flaeche(true));
        float zelle = brett[2] / 8f;
        ctx.runOnClient(mc -> BlockBlast.neuesSpiel());
        ctx.waitTicks(2);
        BlockBlastSpiel bb = BlockBlast.spiel();
        ctx.getInput().pressKey(InputConstants.KEY_2);
        ctx.waitTicks(3);
        klick(ctx, brett[0] + 1.5f * zelle, brett[1] + 1.5f * zelle, false);
        boolean[] oben = ctx.computeOnClient(mc -> new boolean[] {bb.teil(1) == null, belegt(bb, 0, 5, 0, 5) > 0 && belegt(bb, 5, 8, 0, 8) == 0});
        pruefen.accept("Block Blast: nach einer Taste setzt der Klick dorthin, wo die Maus ist", oben[0] && oben[1]);
        // Teil aus der Ablage aufs Brett ziehen
        float ablageY = brett[1] + brett[3] + 40;
        maus(ctx, brett[0] + brett[2] * 0.12f, ablageY);
        ctx.runOnClient(mc -> Tastatur.testMaus(InputConstants.MOUSE_BUTTON_LEFT, true));
        ctx.waitTicks(2);
        maus(ctx, brett[0] + brett[2] * 0.3f, ablageY - 20);
        ctx.waitTicks(2);
        ctx.takeScreenshot("funde_20_ziehen");
        maus(ctx, brett[0] + 6.5f * zelle, brett[1] + 6.5f * zelle);
        ctx.waitTicks(2);
        ctx.runOnClient(mc -> Tastatur.testMaus(InputConstants.MOUSE_BUTTON_LEFT, false));
        ctx.waitTicks(3);
        ctx.takeScreenshot("funde_21_gezogen");
        pruefen.accept("Block Blast: Ziehen legt das Teil ab", ctx.computeOnClient(mc -> bb.teil(0) == null && belegt(bb, 3, 8, 3, 8) > 0));

        // Minesweeper: Rechtsklick setzt eine Fahne, das Spiel bleibt nach Home liegen, die Uhr steht
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new MinesweeperSeite()));
        ctx.waitTicks(6);
        int[] eins = ctx.computeOnClient(mc -> flaeche(false));
        klick(ctx, eins[0] + eins[2] / 2f, eins[1] + eins[3] / 2f, true);
        MinesweeperSpiel mine = ctx.computeOnClient(mc -> HandyMod.anzeige().aktuelle() instanceof MinesweeperSeite m ? m.spiel() : null);
        pruefen.accept("Minesweeper: Rechtsklick setzt eine Fahne und schließt das Spiel nicht", mine != null && mine.fahnen() == 1);
        klick(ctx, eins[0] + 4.5f * eins[2], eins[1] + 4.5f * eins[3], false);
        ctx.runOnClient(mc -> HandyMod.anzeige().home());
        ctx.waitTicks(4);
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new MinesweeperSeite()));
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_22_minesweeper");
        pruefen.accept("Minesweeper: das Spiel ist nach Home noch da", ctx.computeOnClient(mc -> ((MinesweeperSeite) HandyMod.anzeige().aktuelle()).spiel().fahnen() == 1
                && ((MinesweeperSeite) HandyMod.anzeige().aktuelle()).spiel().zustand() != MinesweeperSpiel.Zustand.BEREIT));
        ctx.runOnClient(mc -> {
            MinesweeperSeite s = (MinesweeperSeite) HandyMod.anzeige().aktuelle();
            for (int i = 0; i < 64 && !s.spiel().vorbei(); i++) {
                if (s.spiel().mine(i / 8, i % 8) && !s.spiel().fahne(i / 8, i % 8)) {
                    s.testTippen(i / 8, i % 8, false);
                }
            }
        });
        warteEcht(ctx, 700);
        ctx.takeScreenshot("funde_23_boom");

        // Snake: Tipp aufs Feld startet, Übersicht macht Pause, Leertaste geht weiter
        ctx.runOnClient(mc -> {
            SnakeSeite.spiel().neuStarten();
            HandyMod.anzeige().home();
            HandyIntegration.oeffnen(new SnakeSeite());
        });
        ctx.waitTicks(4);
        int[] feld = ctx.computeOnClient(mc -> flaeche(true));
        klick(ctx, feld[0] + feld[2] / 2f, feld[1] + feld[3] / 2f, false);
        pruefen.accept("Snake: Tippen aufs Feld fährt los", SnakeSeite.spiel().zustand() == SnakeSpiel.Zustand.LAEUFT);
        ctx.runOnClient(mc -> AppWechsel.uebersicht(HandyMod.anzeige()));
        ctx.waitTicks(3);
        List<Integer> stand = SnakeSeite.spiel().schlange();
        warteEcht(ctx, 900);
        ctx.takeScreenshot("funde_24_uebersicht_snake");
        pruefen.accept("Snake: in der App-Übersicht steht die Schlange", SnakeSeite.spiel().zustand() == SnakeSpiel.Zustand.PAUSE && stand.equals(SnakeSeite.spiel().schlange()));
        ctx.runOnClient(mc -> AppWechsel.wiederherstellen(HandyMod.anzeige(), AppWechsel.liste().get(0)));
        ctx.waitTicks(3);
        ctx.takeScreenshot("funde_25_snake_pause");
        ctx.getInput().pressKey(InputConstants.KEY_SPACE);
        ctx.waitTicks(1);
        pruefen.accept("Snake: Leertaste beendet die Pause", SnakeSeite.spiel().zustand() == SnakeSpiel.Zustand.LAEUFT);
        ctx.runOnClient(mc -> SnakeSeite.spiel().neuStarten());

        // Flatterhuhn: bleibt in der Übersicht in der Luft und fliegt danach weiter
        FlatterhuhnSeite huhn = ctx.computeOnClient(mc -> {
            FlatterhuhnSeite h = new FlatterhuhnSeite();
            h.spiel().neuStarten();
            HandyIntegration.oeffnen(h);
            return h;
        });
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_26_huhn_start");
        ctx.runOnClient(mc -> {
            huhn.taste(InputConstants.KEY_SPACE, 0, HandyMod.anzeige());
            AppWechsel.uebersicht(HandyMod.anzeige());
        });
        warteEcht(ctx, 1500);
        pruefen.accept("Flatterhuhn: stürzt in der App-Übersicht nicht ab", huhn.spiel().zustand() == FlatterhuhnSpiel.Zustand.LAEUFT);
        ctx.runOnClient(mc -> AppWechsel.wiederherstellen(HandyMod.anzeige(), AppWechsel.liste().get(0)));
        ctx.waitTicks(3);
        ctx.takeScreenshot("funde_27_huhn_pause");
        ctx.runOnClient(mc -> huhn.spiel().neuStarten());

        // Memory: angefangenes Spiel bleibt
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new MemorySeite()));
        ctx.waitTicks(4);
        MemorySpiel memory = ctx.computeOnClient(mc -> {
            MemorySpiel m = ((MemorySeite) HandyMod.anzeige().aktuelle()).spiel();
            m.neuStarten(MemorySpiel.Stufe.MITTEL, System.currentTimeMillis());
            HandyMod.anzeige().home();
            return m;
        });
        pruefen.accept("Memory: das Spiel ist nach Home noch da", ctx.computeOnClient(mc -> new MemorySeite().spiel() == memory && memory.stufe() == MemorySpiel.Stufe.MITTEL));

        // Spaß-Apps: lange Texte passen aufs Handy
        ctx.runOnClient(mc -> {
            Spass.daten().tierName = "Wassermann Maxim";
            HandyIntegration.oeffnen(new Haustier());
        });
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_28_haustier");
        ctx.runOnClient(mc -> {
            Spass.daten().tierName = "Axel";
            OrakelSeite.testAntwort("Nur wenn du vorher Diamanten findest.");
            HandyIntegration.oeffnen(new OrakelSeite());
        });
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_29_orakel");
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new MobRadar()));
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_30_radar");
        ctx.runOnClient(mc -> {
            mc.gui.setScreen(null);
            HandyMod.einstellungen().bedienen = bedienen;
            HandyMod.anzeige().home();
            AppWechsel.alleSchliessen();
        });
        ctx.waitTicks(4);
    }

    /** Karte und Werkzeuge: Pfeil, Todes-Countdown, Mengen und Texte, die aufs Handy passen müssen. */
    static void werkzeuge(ClientGameTestContext ctx, TestSingleplayerContext welt, BiConsumer<String, Boolean> pruefen) {
        for (String app : List.of("karte", "bauliste", "farm", "tod", "notizen", "rezepte", "radar", "visuals")) {
            ctx.runOnClient(mc -> ErweiterungsApps.installationen().sofortInstallieren(app));
        }
        // Karte: der Spielerpfeil zeigt schräg nach unten links
        ctx.runOnClient(mc -> {
            mc.player.setYRot(30);
            HandyIntegration.oeffnen(new KarteSeite());
        });
        ctx.waitTicks(20);
        ctx.takeScreenshot("funde_31_karte");
        pruefen.accept("Karte: Einzelspielerwelt nach Ordner getrennt (" + ctx.computeOnClient(mc -> Karte.welt() + " / " + Karte.weltName()) + ")",
                ctx.computeOnClient(mc -> Karte.welt().equals("Einzelspieler: " + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT)
                        .toAbsolutePath().normalize().getFileName()) && Karte.weltName().endsWith(mc.getSingleplayerServer().getWorldData().getLevelName())));

        // Todes-App: nah dran läuft der Countdown, außerhalb der Simulationsdistanz steht er
        ctx.runOnClient(mc -> {
            Tode.tode().forEach(Tode::entfernen);
            Tode.testMerken();
            Tode.testMerken();
            Tode.tode().get(1).x += 5000;
            HandyIntegration.oeffnen(new TodSeite());
        });
        ctx.waitTicks(40);
        ctx.takeScreenshot("funde_32_tod");
        int[] rest = ctx.computeOnClient(mc -> Tode.tode().stream().sorted(java.util.Comparator.comparingInt(t -> t.x)).mapToInt(t -> t.restTicks).toArray());
        pruefen.accept("Todes-App: Countdown läuft nur in der Nähe (" + rest[0] + ", " + rest[1] + ")", rest[0] < Tode.DESPAWN_TICKS && rest[1] == Tode.DESPAWN_TICKS);
        ctx.runOnClient(mc -> Tode.tode().forEach(Tode::entfernen));

        // Farm: weniger als am Anfang
        welt.getServer().runCommand("give @a minecraft:kelp 20");
        ctx.waitTicks(8);
        ctx.runOnClient(mc -> {
            FarmSeite.testMessung(Items.KELP, false);
            FarmSeite.tab(0);
            HandyIntegration.oeffnen(new FarmSeite());
        });
        welt.getServer().runCommand("clear @a minecraft:kelp 12");
        ctx.waitTicks(8);
        ctx.takeScreenshot("funde_33_farm");
        welt.getServer().runCommand("clear @a minecraft:kelp");

        // Bauliste: langer Name, kleine Stapel, große Mengen, drei gleich breite Vorgaben
        welt.getServer().runCommand("give @a minecraft:egg 5");
        Bauliste.Projekt burg = ctx.computeOnClient(mc -> {
            Bauliste.Projekt p = Bauliste.neu("Burg am See");
            Bauliste.hinzufuegen(p, Items.POLISHED_BLACKSTONE_BRICK_STAIRS, 1728);
            Bauliste.hinzufuegen(p, Items.EGG, 80);
            Bauliste.hinzufuegen(p, Items.MILK_BUCKET, 3);
            Bauliste.hinzufuegen(p, Items.STONE, 99999);
            HandyIntegration.oeffnen(new BaulisteSeite(p));
            return p;
        });
        ctx.waitTicks(8);
        ctx.takeScreenshot("funde_34_bauliste");
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new ItemWahlSeite(true, (i, n) -> {
        }).testWaehlen(Items.STONE)));
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_35_menge");
        welt.getServer().runCommand("clear @a minecraft:egg");

        // Karte: weit draußen passen die Koordinaten in die Zeile. Der Server muss selbst teleportieren: Bei einem Schritt
        // dorthin prüft er jeden Block dazwischen und bleibt hängen
        double[] ort = ctx.computeOnClient(mc -> new double[] {mc.player.getX(), mc.player.getY(), mc.player.getZ()});
        welt.getServer().runCommand("execute as @a at @s run tp @s -29999983.5 319 -29999983.5");
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new KarteSeite()));
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_36b_karte_weit");
        welt.getServer().runCommand("execute as @a at @s run tp @s " + ort[0] + " " + ort[1] + " " + ort[2]);
        ctx.waitTicks(40);

        // Family Link: Klappt ein Code nicht, steht der Grund auf der Seite, auch auf einem kurzen Handy sichtbar
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new BeitretenSeite().vorbelegen("Anna", "K7M2-QX9P")));
        ctx.waitTicks(8);
        ctx.runOnClient(mc -> untersteFlaeche().run());
        ctx.waitTicks(8);
        ctx.takeScreenshot("funde_36c_code_fehler");

        // Notizen: „Löschen“ liegt frei über Home-Balken und App-Übersicht
        Notizen.Notiz notiz = ctx.computeOnClient(mc -> {
            Notizen.Notiz n = Notizen.neu("Turm", "Einkaufsliste");
            HandyIntegration.oeffnen(new NotizenSeite(n));
            return n;
        });
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_36_notizen");

        // Rezepte: 2×2 im 3×3-Gitter
        welt.getServer().runCommand("recipe give @a *");
        ctx.waitTicks(40);
        boolean bank = ctx.computeOnClient(mc -> {
            Rezepte.neuLaden();
            var r = Rezepte.alle().stream().filter(e -> e.ergebnis().is(Items.CRAFTING_TABLE)).findFirst();
            r.ifPresent(e -> HandyIntegration.oeffnen(new RezeptSeite(e)));
            return r.isPresent();
        });
        ctx.waitTicks(6);
        ctx.takeScreenshot("funde_37_werkbank");
        pruefen.accept("Rezepte: Werkbank gefunden", bank);

        // Radar: Rüstungsständer sind keine Mobs
        int mobs = ctx.computeOnClient(mc -> MobRadar.testAnzahl(16));
        welt.getServer().runCommand("execute at @p run summon minecraft:armor_stand ~2 ~ ~2 {Tags:[\"funde\"],NoGravity:1b}");
        ctx.waitTicks(10);
        int danach = ctx.computeOnClient(mc -> MobRadar.testAnzahl(16));
        pruefen.accept("Radar: Rüstungsständer zählt nicht mit (" + mobs + " → " + danach + ")", danach <= mobs);
        welt.getServer().runCommand("kill @e[tag=funde]");

        // Visuals: Texte passen, das eigene HUD liegt nicht auf dem offenen Handy
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new ProfileSeite()));
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_38_profile");
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new ModulSeite(Visuals.modul("watermark"))));
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_39_modul");
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new FreundeSeite()));
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_40_freunde");
        boolean an = ctx.computeOnClient(mc -> Visuals.an("watermark"));
        double[] platz = ctx.computeOnClient(mc -> {
            var p = Visuals.hud("watermark");
            double[] alt = {p.x, p.y};
            var s = HandyMod.anzeige().bildschirm();
            p.x = (s.x() + 10.0) / mc.getWindow().getGuiScaledWidth();
            p.y = (s.y() + s.h() / 2.0) / mc.getWindow().getGuiScaledHeight();
            Visuals.setzenAn("watermark", true);
            return alt;
        });
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_41_hud_offen");
        ctx.runOnClient(mc -> HandyMod.anzeige().schliessen());
        ctx.waitTicks(20);
        ctx.takeScreenshot("funde_42_hud_zu");
        ctx.runOnClient(mc -> {
            Visuals.hud("watermark").x = platz[0];
            Visuals.hud("watermark").y = platz[1];
            Visuals.setzenAn("watermark", an);
            Bauliste.projekte().remove(burg);
            Notizen.alle().remove(notiz);
            HandyMod.anzeige().umschalten();
            HandyMod.anzeige().home();
            AppWechsel.alleSchliessen();
        });
        ctx.waitTicks(8);
    }

    /** Handy in der Hand und im Inventar, eigenes HUD, eigene Zeit, Taschenlampe, kleines Fenster. */
    static void hand(ClientGameTestContext ctx, TestSingleplayerContext welt, BiConsumer<String, Boolean> pruefen) {
        String[] vorher = ctx.computeOnClient(mc -> new String[] {HandyMod.einstellungen().modell, HandyMod.einstellungen().position});
        float groesse = ctx.computeOnClient(mc -> HandyMod.einstellungen().groesse);
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().modell = "insel";
            HandyMod.einstellungen().position = "links";
            HandyMod.einstellungen().groesse = 1;
            mc.gui.setScreen(null);
            if (!HandyMod.anzeige().offen()) {
                HandyMod.anzeige().umschalten();
            }
            HandyIntegration.oeffnen(new EinstellungenSeite());
        });
        ctx.waitTicks(30); // liegt jetzt schräg in der Hand
        ctx.runOnClient(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)));
        ctx.waitTicks(6);
        int[] zurueck = ctx.computeOnClient(mc -> ((HandyAnzeigeZugriff) (Object) HandyMod.anzeige()).handyErweiterung$ziele().stream()
                .filter(k -> k.y() > 12 && k.y() < 50 && k.x() < 50).map(k -> new int[] {k.x() + k.b() / 2, k.y() + k.h() / 2}).findFirst().orElse(new int[2]));
        klick(ctx, zurueck[0], zurueck[1], false);
        pruefen.accept("Inventar: Klick auf „Zurück“ trifft, auch wenn das Handy vorher schräg lag",
                ctx.computeOnClient(mc -> !(HandyMod.anzeige().aktuelle() instanceof EinstellungenSeite)));
        int[] gross = ctx.computeOnClient(mc -> InventarHandy.lage());

        // Rezeptbuch aufklappen: Das Handy weicht aus
        int[] inv = ctx.computeOnClient(mc -> {
            var c = (InventarHandy.ContainerZugriff) mc.gui.screen();
            return new int[] {c.handyErweiterung$links(), c.handyErweiterung$breite(), mc.gui.screen().width, mc.getWindow().getGuiScale()};
        });
        ctx.runOnClient(mc -> buch(mc).toggleVisibility());
        ctx.runOnClient(mc -> mc.gui.setScreen(new InventoryScreen(mc.player))); // rückt beim Öffnen neben das Buch
        ctx.waitTicks(6);
        ctx.takeScreenshot("funde_43_rezeptbuch");
        int[] lage = ctx.computeOnClient(mc -> InventarHandy.lage());
        int links = ctx.computeOnClient(mc -> ((InventarHandy.ContainerZugriff) mc.gui.screen()).handyErweiterung$links());
        pruefen.accept("Inventar: das Handy verdeckt das offene Rezeptbuch nicht (Handy " + lage[0] + "–" + (lage[0] + lage[2]) + ", Buch " + (links - 177) + "–" + links + ")",
                ctx.computeOnClient(mc -> buch(mc).isVisible()) && (lage[0] >= links + inv[1] || lage[0] + lage[2] <= links - 177));
        ctx.runOnClient(mc -> buch(mc).toggleVisibility());

        // Effekte rechts neben dem Inventar
        welt.getServer().runCommand("effect give @a minecraft:speed 60 1");
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().position = "rechts";
            mc.gui.setScreen(new InventoryScreen(mc.player));
        });
        ctx.waitTicks(8);
        ctx.takeScreenshot("funde_44_effekte");
        int[] neben = ctx.computeOnClient(mc -> InventarHandy.lage());
        pruefen.accept("Inventar: das Handy verdeckt die Effekte nicht (Handy ab " + neben[0] + ")", neben[0] + neben[2] <= inv[0] || neben[0] >= inv[0] + inv[1] + 34);
        welt.getServer().runCommand("effect clear @a");
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().modell = "mini";
            HandyMod.einstellungen().groesse = 0.7f;
        });
        ctx.waitTicks(6);
        ctx.takeScreenshot("funde_45_mini");
        int[] klein = ctx.computeOnClient(mc -> InventarHandy.lage());
        pruefen.accept("Inventar: Größe und Modell wirken auch hier (" + gross[3] + " → " + klein[3] + ")", klein[3] < gross[3] * 0.8);

        // Handy anpassen im kleinen Fenster: Alles ist mit dem Mausrad zu erreichen
        int[] fenster = ctx.computeOnClient(mc -> new int[] {mc.getWindow().getScreenWidth(), mc.getWindow().getScreenHeight()});
        ctx.getInput().resizeWindow(854, 480);
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().modell = "insel";
            HandyMod.einstellungen().groesse = 1;
            mc.gui.setScreen(new AnpassenScreen(null));
        });
        ctx.waitTicks(8);
        ctx.takeScreenshot("funde_46_anpassen_klein");
        ctx.getInput().setCursorPos(280 * 2, 39 * 2); // Reiter „Tasten“
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.runOnClient(mc -> mc.gui.screen().mouseScrolled(300, 150, 0, -20));
        ctx.waitTicks(3);
        ctx.takeScreenshot("funde_47_anpassen_gerollt");
        ctx.getInput().resizeWindow(fenster[0], fenster[1]);
        ctx.runOnClient(mc -> mc.gui.setScreen(null));
        ctx.waitTicks(8);

        // Eigene Zeit gilt nur für den Himmel; Taschenlampe beleuchtet auch Wesen
        welt.getServer().runCommand("time set midnight");
        welt.getServer().runCommand("execute as @p at @s rotated ~ 0 positioned ^ ^ ^5 run summon minecraft:cow ~ ~ ~ {NoAI:1b,Tags:[\"funde\"]}");
        ctx.waitTicks(20);
        boolean zeitAn = ctx.computeOnClient(mc -> Visuals.an("zeit"));
        ctx.runOnClient(mc -> Visuals.setzenAn("zeit", true));
        long[] zeiten = ctx.computeOnClient(mc -> new long[] {Visuals.weltZeit(mc.level) % 24000, mc.level.getOverworldClockTime() % 24000});
        pruefen.accept("Eigene Zeit: Uhr und Wetter im Handy zeigen die echte (" + zeiten[0] + ", Himmel " + zeiten[1] + ")",
                zeiten[0] >= 18000 && zeiten[0] < 19000 && zeiten[1] != zeiten[0]);
        ctx.runOnClient(mc -> {
            Visuals.setzenAn("zeit", zeitAn);
            HandyMod.anzeige().schliessen();
            mc.player.setXRot(8);
        });
        ctx.waitTicks(20);
        ctx.takeScreenshot("funde_48_kuh_dunkel");
        ctx.runOnClient(mc -> Taschenlampe.setzen(true));
        ctx.waitTicks(30);
        ctx.takeScreenshot("funde_49_kuh_licht");
        ctx.runOnClient(mc -> Taschenlampe.setzen(false));
        welt.getServer().runCommand("kill @e[tag=funde]");
        welt.getServer().runCommand("time set noon");
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().modell = vorher[0];
            HandyMod.einstellungen().position = vorher[1];
            HandyMod.einstellungen().groesse = groesse;
            HandyMod.anzeige().umschalten();
            HandyMod.anzeige().home();
            AppWechsel.alleSchliessen();
        });
        ctx.waitTicks(10);
    }

    /** Kleinigkeiten: Home auf Seite 2, Rückfragen, Münze, Schrittziel, Wecker, HUD-Editor, Fuchs-Zähler, Gehäuserand. */
    static void kleines(ClientGameTestContext ctx, BiConsumer<String, Boolean> pruefen) {
        String[] alt = ctx.computeOnClient(mc -> new String[] {HandyMod.einstellungen().modell, HandyMod.einstellungen().position});
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().modell = "insel";
            for (String app : List.of("schritte", "fuchszaehler", "wuerfel")) {
                if (ErweiterungsApps.registry().app(app).isPresent()) {
                    ErweiterungsApps.installationen().sofortInstallieren(app);
                }
            }
            HandyMod.anzeige().home();
            NeueStartSeite.seiteSetzen(1);
        });
        ctx.waitTicks(12);
        int seite = ctx.computeOnClient(mc -> NeueStartSeite.seite());
        home(ctx);
        pruefen.accept("Startbildschirm: Home-Balken führt von Seite " + (seite + 1) + " zu Seite 1", seite == 1 && ctx.computeOnClient(mc -> NeueStartSeite.seite() == 0));

        // 2048: Die Rückfrage gilt nur kurz
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new Seite2048()));
        ctx.waitTicks(4);
        ctx.runOnClient(mc -> {
            int[] tasten = {InputConstants.KEY_LEFT, InputConstants.KEY_DOWN, InputConstants.KEY_RIGHT, InputConstants.KEY_DOWN};
            for (int i = 0; i < 60 && Seite2048.spiel().punkte() == 0; i++) {
                ((Seite2048) HandyMod.anzeige().aktuelle()).taste(tasten[i % 4], 0, HandyMod.anzeige());
            }
        });
        ctx.waitTicks(6);
        int punkte = Seite2048.spiel().punkte();
        ctx.runOnClient(mc -> untersteFlaeche().run());
        ctx.waitTicks(2);
        ctx.takeScreenshot("funde_50_2048");
        warteEcht(ctx, 2700);
        ctx.runOnClient(mc -> untersteFlaeche().run());
        ctx.waitTicks(2);
        pruefen.accept("2048: ein später zweiter Tipp fragt erneut, statt das Spiel zu löschen (" + punkte + ")", punkte > 0 && Seite2048.spiel().punkte() == punkte);

        // Würfel geworfen, Münze noch nicht: kein Ergebnis bei der Münze
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new WuerfelSeite()));
        ctx.waitTicks(4);
        ctx.runOnClient(mc -> untersteFlaeche().run());
        warteEcht(ctx, 900);
        ctx.runOnClient(mc -> tippen(130, 62));
        ctx.waitTicks(4);
        ctx.takeScreenshot("funde_51_muenze");

        // Tagesziel: 1000 ist einstellbar
        int ziel = ctx.computeOnClient(mc -> Spass.daten().ziel);
        ctx.runOnClient(mc -> {
            Spass.daten().ziel = 1337;
            HandyIntegration.oeffnen(new Schrittzaehler());
        });
        ctx.waitTicks(4);
        List<Integer> ziele = ctx.computeOnClient(mc -> {
            List<Integer> l = new ArrayList<>();
            for (var z : List.copyOf(((HandyAnzeigeZugriff) (Object) HandyMod.anzeige()).handyErweiterung$ziele())) {
                if (z.y() > 100 && z.y() < 350 && l.isEmpty()) {
                    z.aktion().run();
                    if (Spass.daten().ziel < 1337) {
                        l.add(Spass.daten().ziel);
                        z.aktion().run();
                        l.add(Spass.daten().ziel);
                    }
                }
            }
            return l;
        });
        ctx.runOnClient(mc -> Spass.daten().ziel = ziel);
        pruefen.accept("Schrittzähler: Tagesziel in glatten Schritten " + ziele, ziele.equals(List.of(1250, 1000)));

        // Wecker: genau ein Hinweis
        ctx.runOnClient(mc -> {
            Mitteilungen.alleLoeschen();
            HandyMod.anzeige().schliessen();
        });
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> Uhr.klingeln("Wecker 7:30", "Aufstehen"));
        ctx.waitTicks(12);
        ctx.takeScreenshot("funde_52_wecker");
        pruefen.accept("Wecker: eine Mitteilung", ctx.computeOnClient(mc -> Mitteilungen.alle().size() == 1));
        ctx.runOnClient(mc -> Mitteilungen.alleLoeschen());

        // HUD-Editor: R fragt erst nach; Combo und Target HUD liegen ab Werk nebeneinander
        ctx.runOnClient(mc -> {
            Visuals.hudZuruecksetzen();
            HudEditor.oeffnen();
        });
        ctx.waitTicks(6);
        ctx.takeScreenshot("funde_53_hud_editor");
        boolean frei = ctx.computeOnClient(mc -> {
            var f = ((HudEditor) mc.gui.screen()).flaechen();
            int[] a = f.get("combo");
            int[] b = f.get("targethud");
            return a != null && b != null && (a[0] + a[2] <= b[0] || b[0] + b[2] <= a[0] || a[1] + a[3] <= b[1] || b[1] + b[3] <= a[1]);
        });
        pruefen.accept("Visuals: Combo-Zähler und Target HUD überlappen ab Werk nicht", frei);
        ctx.runOnClient(mc -> Visuals.hud("keystrokes").x = 0.3);
        ctx.getInput().pressKey(InputConstants.KEY_R);
        ctx.waitTicks(2);
        boolean blieb = ctx.computeOnClient(mc -> Visuals.hud("keystrokes").x == 0.3);
        ctx.getInput().pressKey(InputConstants.KEY_R);
        ctx.waitTicks(2);
        pruefen.accept("HUD-Editor: R setzt erst nach der Rückfrage zurück", blieb && ctx.computeOnClient(mc -> Visuals.hud("keystrokes").x != 0.3));
        ctx.runOnClient(mc -> mc.gui.setScreen(null));

        // Fuchs-Zähler: vorgeschlagene Höhen liegen in der Welt; Kamera; Rand von „Groß“ mit 130 %
        ctx.runOnClient(mc -> {
            HandyMod.anzeige().umschalten();
            FuchsZaehler.daten().hoeheBegrenzt = false;
            FuchsZaehler.daten().von = 60;
            FuchsZaehler.daten().bis = 100;
            HandyIntegration.oeffnen(new FuchsZaehlerSeite());
        });
        ctx.waitTicks(4);
        int[] hoehen = ctx.computeOnClient(mc -> {
            for (var z : List.copyOf(((HandyAnzeigeZugriff) (Object) HandyMod.anzeige()).handyErweiterung$ziele())) {
                if (z.y() > 100 && !FuchsZaehler.daten().hoeheBegrenzt) {
                    z.aktion().run();
                }
            }
            return new int[] {FuchsZaehler.daten().von, FuchsZaehler.daten().bis, mc.level.getMinY(), mc.level.getMaxY()};
        });
        pruefen.accept("Fuchs-Zähler: vorgeschlagene Höhen liegen in der Welt (" + hoehen[0] + " bis " + hoehen[1] + ")",
                hoehen[0] != 60 && hoehen[0] >= hoehen[2] && hoehen[1] <= hoehen[3]);
        ctx.runOnClient(mc -> {
            FuchsZaehler.daten().hoeheBegrenzt = false;
            HandyMod.anzeige().oeffne(new KameraSeite());
        });
        ctx.waitTicks(10);
        ctx.takeScreenshot("funde_54_kamera");
        float groesse = ctx.computeOnClient(mc -> HandyMod.einstellungen().groesse);
        int farbe = ctx.computeOnClient(mc -> HandyMod.einstellungen().farbe);
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().modell = "gross";
            HandyMod.einstellungen().groesse = 1.3f;
            HandyMod.einstellungen().farbe = Gehaeuse.FARBEN[3];
            HandyMod.anzeige().home();
            mc.gui.setScreen(new BedienScreen(HandyMod.anzeige()));
        });
        ctx.waitTicks(30);
        ctx.takeScreenshot("funde_55_gross");
        ctx.runOnClient(mc -> {
            mc.gui.setScreen(null);
            HandyMod.einstellungen().modell = alt[0];
            HandyMod.einstellungen().position = alt[1];
            HandyMod.einstellungen().groesse = groesse;
            HandyMod.einstellungen().farbe = farbe;
            HandyMod.anzeige().home();
            AppWechsel.alleSchliessen();
        });
        ctx.waitTicks(8);
    }

    /** Aktion der Tippfläche, die am weitesten unten liegt (ohne Home-Balken und App-Übersicht). */
    static Runnable untersteFlaeche() {
        return ((HandyAnzeigeZugriff) (Object) HandyMod.anzeige()).handyErweiterung$ziele().stream().filter(z -> z.y() + z.h() < 368)
                .max(java.util.Comparator.comparingInt(z -> z.y() + z.h())).orElseThrow().aktion();
    }

    private static RecipeBookComponent<?> buch(Minecraft mc) {
        return ((RezeptbuchZugriff) mc.gui.screen()).handyErweiterung$buch();
    }

    private static int belegt(BlockBlastSpiel s, int zeileVon, int zeileBis, int spalteVon, int spalteBis) {
        int n = 0;
        for (int r = zeileVon; r < zeileBis; r++) {
            for (int c = spalteVon; c < spalteBis; c++) {
                n += s.feld(r, c) != 0 ? 1 : 0;
            }
        }
        return n;
    }

    /** Spielfeld (größte Tippfläche unterhalb der Titelzeile) oder das erste kleine quadratische Feld darin: x, y, Breite, Höhe. */
    private static int[] flaeche(boolean ganzesFeld) {
        int[] beste = null;
        for (var z : ((HandyAnzeigeZugriff) (Object) HandyMod.anzeige()).handyErweiterung$ziele()) {
            int[] f = {z.x(), z.y(), z.b(), z.h()};
            if (f[1] < 40 || f[1] + f[3] > 350) {
                continue;
            }
            if (ganzesFeld ? beste == null || f[2] * f[3] > beste[2] * beste[3] : beste == null && f[2] == f[3] && f[2] >= 8 && f[2] <= 24) {
                beste = f;
            }
        }
        return beste;
    }

    private static void maus(ClientGameTestContext ctx, float x, float y) {
        double[] p = ctx.computeOnClient(mc -> {
            HandyAnzeigeZugriff h = (HandyAnzeigeZugriff) (Object) HandyMod.anzeige();
            double s = mc.getWindow().getGuiScale();
            return new double[] {(h.handyErweiterung$ursprungX() + x * h.handyErweiterung$faktor()) * s, (h.handyErweiterung$ursprungY() + y * h.handyErweiterung$faktor()) * s};
        });
        ctx.getInput().setCursorPos(p[0], p[1]);
    }

    private static void klick(ClientGameTestContext ctx, float x, float y, boolean rechts) {
        maus(ctx, x, y);
        ctx.waitTicks(3);
        ctx.getInput().pressMouse(rechts ? InputConstants.MOUSE_BUTTON_RIGHT : InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    /** Wartet echte Zeit ab, im Test laufen die Ticks schneller. */
    private static void warteEcht(ClientGameTestContext ctx, long ms) {
        long bis = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < bis) {
            ctx.waitTick();
        }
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
