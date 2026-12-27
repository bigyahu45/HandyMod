package de.ja45.handy.erweiterung.tiktok;

import com.mojang.blaze3d.platform.InputConstants;
import de.ja45.handy.erweiterung.browser.Browser;
import de.ja45.handy.erweiterung.browser.VideoUmwandler;
import de.ja45.handy.erweiterung.integration.ErweiterungsApps;
import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.mixin.HandyAnzeigeZugriff;
import de.ja45.handy.erweiterung.webapp.WebAppDaten;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.BedienScreen;
import de.ja45.handy.mod.ui.HandyAnzeige;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * Die TikTok-App im echten Spiel mit echtem Chromium. Gegenüber steht eine nachgebaute Seite ({@link TikTokNachbau}) in beiden
 * Fassungen, die TikTok ausliefert.
 * Mit HANDY_TIKTOK_ECHT=1 wird stattdessen das echte TikTok geöffnet (nur Bilder, keine Prüfungen).
 */
@SuppressWarnings("UnstableApiUsage")
public final class TikTokClientTest {
    private static final int VIDEOS = 5;
    private final ClientGameTestContext ctx;
    private final BiConsumer<String, Boolean> pruefen;
    private final Consumer<String> info;
    private TikTokNachbau nachbau;
    private List<String> gemeldet;

    public TikTokClientTest(ClientGameTestContext ctx, BiConsumer<String, Boolean> pruefen, Consumer<String> info) {
        this.ctx = ctx;
        this.pruefen = pruefen;
        this.info = info;
    }

    public void test() {
        pruefen.accept("TikTok: App liegt nach dem Update von selbst auf dem Handy", ErweiterungsApps.installationen().installiert(TikTok.APP_ID));
        if (!ctx.computeOnClient(mc -> Browser.verfuegbar())) {
            oeffnen();
            ctx.takeScreenshot("tiktok_00_ohne_chromium");
            info.accept("TikTok: ohne MCEF nur die Oberfläche geprüft (mit HANDY_MIT_MCEF=1 auch Chromium)");
            return;
        }
        if (System.getenv("HANDY_TIKTOK_ECHT") != null) {
            echt();
            return;
        }
        try {
            vorstart();
            List<byte[]> videos = new ArrayList<>();
            for (int i = 0; i < VIDEOS; i++) {
                videos.add(Files.readAllBytes(video(i)));
            }
            mitSeite("feed.html", videos, this::ablauf);
            mitSeite("feed-daneben.html", videos, this::tonUndStille);
            mitSeite("feed-neu.html", TikTokNachbau.farbvideos(), this::neueSeite);
        } catch (Exception e) {
            info.accept("TikTok-Test abgebrochen: " + e);
            pruefen.accept("TikTok: Test läuft durch", false);
        }
    }

    /** Wer zuletzt eine Web-App benutzt hat, wartet nicht mehr auf Chromium: Es startet kurz nach dem Betreten der Welt von selbst. */
    private void vorstart() throws IOException {
        String chromium = System.getenv("PRUEFSTAND_JCEF");
        Path ziel = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("mcef-modern/jcef");
        if (chromium == null || Files.exists(ziel)) {
            info.accept("TikTok: Vorstart von Chromium nicht geprüft (geht nur mit PRUEFSTAND_JCEF und einem frischen Ordner)");
            return;
        }
        Files.createDirectories(ziel.getParent());
        Files.createSymbolicLink(ziel, Path.of(chromium));
        ctx.runOnClient(mc -> {
            Browser.daten().benutzt = 0;
            Browser.wieNachNeustart();
        });
        ctx.waitTicks(130);
        pruefen.accept("TikTok: Chromium startet nicht von selbst, wenn man es nie benutzt", !Browser.laeuft());
        // Gestern mit einer älteren Fassung benutzt: Die hat nichts mitgeschrieben, es zählt, wann Chromium zuletzt lief
        Path lief = Files.createDirectories(ziel.resolveSibling("cache")).resolve("Local State");
        Files.writeString(lief, "{}");
        Files.setLastModifiedTime(lief, FileTime.fromMillis(System.currentTimeMillis() - 24 * 3_600_000L));
        ctx.runOnClient(mc -> {
            Browser.speichern();
            Browser.initialisieren(ziel.getParent().resolveSibling("handymod-erweiterung"));
            Browser.wieNachNeustart();
        });
        pruefen.accept("TikTok: Chromium startet nach dem Update von selbst, wenn man es gestern benutzt hat", warten(60, Browser::bereit));
    }

    private void mitSeite(String feed, List<byte[]> videos, Runnable ablauf) throws IOException {
        try (TikTokNachbau n = new TikTokNachbau(feed, videos)) {
            nachbau = n;
            gemeldet = n.gemeldet;
            System.setProperty("handymod.tiktok.adresse", n.adresse());
            ablauf.run();
        } finally {
            ctx.runOnClient(mc -> TikTok.schliessen());
        }
    }

    private void ablauf() {
        oeffnen();
        pruefen.accept("TikTok: Chromium startet", warten(15 * 60, () -> ctx.computeOnClient(mc -> Browser.bereit())));
        pruefen.accept("TikTok: erstes Video spielt", warten(60, () -> hat("spielt=0")));
        info.accept("TikTok: " + zeile("spielt=0"));
        ctx.waitTicks(20);
        ctx.takeScreenshot("tiktok_01_feed");
        String css = zeile("aussehen=");
        pruefen.accept("TikTok: Video füllt den Schirm, Seitenleiste ist weg (" + css + ")", breit(css) && css.contains("leiste=0"));
        pruefen.accept("TikTok: Freigabe geht genau an diese Seite", nachbau.freigabe.values().stream().allMatch(o -> o.equals(nachbau.adresse())) && !nachbau.freigabe.isEmpty());

        // Wischen nach oben: genau ein Video weiter, und zwar sofort
        for (int i = 1; i < 4; i++) {
            ctx.waitTicks(50);
            wischen(-60);
            int nr = i;
            pruefen.accept("TikTok: Wischen zeigt Video " + i, warten(20, () -> hat("spielt=" + nr)));
            info.accept("TikTok: " + zeile("spielt=" + i));
        }
        ctx.takeScreenshot("tiktok_02_gewischt");
        wischen(60);
        pruefen.accept("TikTok: Wischen nach unten geht zurück", warten(20, () -> gemeldet.getLast().startsWith("spielt=2") || hatNach("spielt=3", "spielt=2")));

        info.accept("TikTok: Meldungen bis hier: " + String.join(" | ", gemeldet));
        ctx.waitTicks(20);
        // Tippen pausiert, Doppeltipp gibt ein Herz
        gemeldet.clear();
        klick(0.45f, 0.4f);
        pruefen.accept("TikTok: Tippen pausiert", warten(5, () -> hat("pause")));
        klick(0.45f, 0.4f);
        pruefen.accept("TikTok: Noch ein Tipp spielt weiter", warten(5, () -> hat("weiter")));
        ctx.waitTicks(12);
        doppelt(0.45f, 0.4f);
        pruefen.accept("TikTok: Doppeltipp gibt ein Herz", warten(5, () -> hat("herz=true")));
        ctx.takeScreenshot("tiktok_03_herz");

        info.accept("TikTok: Meldungen bis hier: " + String.join(" | ", gemeldet));
        // Tasten
        gemeldet.clear();
        ctx.getInput().pressKey(InputConstants.KEY_DOWN);
        pruefen.accept("TikTok: Pfeil nach unten geht weiter", warten(20, () -> hat("spielt=3")));
        ctx.getInput().pressKey(InputConstants.KEY_SPACE);
        pruefen.accept("TikTok: Leertaste pausiert", warten(5, () -> hat("pause")));
        ctx.getInput().pressKey(InputConstants.KEY_SPACE);
        ctx.waitTicks(10);

        // App verlassen: Video hält an, beim Zurückkommen läuft es weiter
        gemeldet.clear();
        ctx.runOnClient(mc -> HandyMod.anzeige().home());
        pruefen.accept("TikTok: Pause beim Verlassen der App", warten(6, () -> hat("pause")));
        oeffnen();
        pruefen.accept("TikTok: Läuft beim Zurückkommen weiter", warten(8, () -> hat("weiter")));

        // Anmeldeseite: Tippen, Zeichen wie @, Puzzle ziehen
        gemeldet.clear();
        klickLeiste(4);
        pruefen.accept("TikTok: Reiter Profil führt ohne Konto zur Anmeldung", warten(10, () -> hat("seite=/login")));
        ctx.waitTicks(20);
        ctx.takeScreenshot("tiktok_04_anmelden");
        klick(0.5f, 0.27f);
        warten(4, () -> ctx.computeOnClient(mc -> TikTok.seite().zustand().tippt()));
        ctx.getInput().typeChars("spieler@handy.de");
        pruefen.accept("TikTok: E-Mail lässt sich eintippen (" + zeile("text=") + ")", warten(5, () -> hat("text=spieler@handy.de")));
        pruefen.accept("TikTok: Tasten gehen beim Tippen an die Seite", ctx.computeOnClient(mc -> HandyMod.anzeige().tippt()));
        puzzle();
        ctx.takeScreenshot("tiktok_05_puzzle");
        pruefen.accept("TikTok: Puzzle lässt sich ziehen (" + zeile("puzzle=") + ")", puzzleWeg() > 100);
        pruefen.accept("TikTok: Anmelden über Google/Facebook ist ausgeblendet", hat("tot=none"));
        pruefen.accept("TikTok: Kopfzeile der Anmeldung liegt unter der Statusleiste (" + zeile("kopf=") + ")", hat("kopf=36"));
        pruefen.accept("TikTok: Wiederbenutzte Knöpfe werden neu geprüft (" + zeile("getauscht=") + ")", hat("getauscht=block,none"));
        pruefen.accept("TikTok: Hinweis auf den QR-Code nur, wenn es ihn gibt", warten(5, () -> ctx.computeOnClient(mc -> TikTok.seite().zustand().qr())));
        pruefen.accept("TikTok: Anmeldefeld wird nirgends gespeichert", ctx.computeOnClient(mc -> TikTok.seite().zustand().toString()).indexOf("spieler") < 0);
    }

    /** Die Fassung mit den Knöpfen neben dem Video: keine Seitenleiste, Lautstärke am Handy, und Stille, sobald die App zu ist. */
    private void tonUndStille() {
        ctx.runOnClient(mc -> {
            HandyMod.anzeige().home();
            TikTok.schliessen();
            TikTok.laut(0.8f);
        });
        ctx.waitTicks(10);
        gemeldet.clear();
        oeffnen();
        pruefen.accept("TikTok Ton: Video spielt mit Ton", warten(60, () -> hat("ton= spielt=1 hoerbar=1")));
        warten(10, () -> hat("daneben="));
        ctx.waitTicks(10);
        String s = zeile("daneben=");
        pruefen.accept("TikTok Ton: Keine Seitenleiste, Video ab dem linken Rand und so breit wie das Handy (" + s + ")", s.contains("x=0 ") && s.contains("voll=true leiste=0"));
        pruefen.accept("TikTok Ton: Das Video ist wirklich zu sehen, nicht nur eine weiße Fläche", bunt());
        pruefen.accept("TikTok Ton: Herz und Kommentare liegen auf dem Bild", s.contains("herz=true"));
        pruefen.accept("TikTok Ton: Lautstärke gilt (halbe Seite mal 80 % = 0.40): " + zeile("ton="), warten(5, () -> zeile("ton=").contains("v=0.40 stumm=false")));

        // Lautsprecher oben links: erster Tipp klappt den Regler auf, dann ziehen
        klickHandy(13, 23);
        ctx.waitTicks(4);
        ctx.takeScreenshot("tiktok_07_lautstaerke");
        ziehenHandy(100, 44, 48, 44);
        pruefen.accept("TikTok Ton: Regler ziehen macht leiser (" + zeile("ton=") + ")", warten(5, () -> lautstaerke() > 0.02 && lautstaerke() < 0.25));
        double leise = ctx.computeOnClient(mc -> (double) WebAppDaten.get().lautTikTok);
        pruefen.accept("TikTok Ton: Eingestellte Lautstärke ist gemerkt (" + leise + ")", Math.abs(leise * 0.5 - lautstaerke()) < 0.02);
        ctx.getInput().pressKey(InputConstants.KEY_M);
        pruefen.accept("TikTok Ton: M schaltet stumm", warten(5, () -> zeile("ton=").contains("hoerbar=0")));
        ctx.waitTicks(4);
        ctx.takeScreenshot("tiktok_08_stumm");
        ctx.getInput().pressKey(InputConstants.KEY_M);
        pruefen.accept("TikTok Ton: M macht wieder so laut wie vorher", warten(5, () -> zeile("ton=").contains("hoerbar=1") && Math.abs(leise * 0.5 - lautstaerke()) < 0.02));

        // Ganz nach links ziehen und wieder laut: Es gilt der Wert vor dem Ziehen, nicht einer von unterwegs
        klickHandy(13, 23);
        ctx.waitTicks(4);
        ziehenHandy(100, 44, 10, 44);
        pruefen.accept("TikTok Ton: Ganz links ist stumm", warten(5, () -> zeile("ton=").contains("hoerbar=0")));
        ctx.getInput().pressKey(InputConstants.KEY_M);
        double wieder = ctx.computeOnClient(mc -> (double) WebAppDaten.get().lautTikTok);
        pruefen.accept("TikTok Ton: Danach wieder so laut wie vor dem Ziehen (" + wieder + " statt " + leise + ")", Math.abs(wieder - leise) < 0.01);

        // App-Übersicht: TikTok ist nur als Bild zu sehen und bleibt still
        js("window.__drang=1");
        ctx.runOnClient(mc -> de.ja45.handy.erweiterung.ui.AppWechsel.uebersicht(HandyMod.anzeige()));
        stille("in der App-Übersicht");
        ctx.takeScreenshot("tiktok_09_uebersicht");
        pruefen.accept("TikTok Ton: Die App-Übersicht zeigt das letzte Bild", ctx.computeOnClient(mc -> TikTok.tab() != null));
        js("window.__drang=0");
        oeffnen();
        pruefen.accept("TikTok Ton: Nach der App-Übersicht läuft es weiter", warten(15, () -> zeile("ton=").contains("spielt=1 hoerbar=1")));

        // App verlassen, während die Seite mit aller Kraft weiterspielen will
        js("window.__drang=1");
        ctx.runOnClient(mc -> HandyMod.anzeige().home());
        stille("auf dem Startbildschirm");
        js("location.reload()");
        ctx.waitTicks(80);
        pruefen.accept("TikTok Ton: Auch nach dem Neuladen im Hintergrund kein Ton (" + zeile("ton=") + ")", !zeile("ton=").contains("hoerbar=1"));
        oeffnen();
        pruefen.accept("TikTok Ton: Beim Zurückkommen ist der Ton wieder da", warten(15, () -> zeile("ton=").contains("spielt=1 hoerbar=1")));
        js("window.__drang=1");
        ctx.runOnClient(mc -> {
            mc.gui.setScreen(null);
            if (HandyMod.anzeige().offen()) {
                HandyMod.anzeige().umschalten();
            }
        });
        stille("bei eingestecktem Handy");
        ctx.runOnClient(mc -> TikTok.laut(0.8f));
    }

    /** Das Testvideo hat viele Farben. Kommt vom Bild der Seite nur eine an, zeigt Chromium das Video nicht. */
    private boolean bunt() {
        try (var ein = Files.newInputStream(ctx.takeScreenshot("tiktok_06_daneben"))) {
            var bild = javax.imageio.ImageIO.read(ein);
            double[] a = punkt(0.1f, 0.3f);
            double[] b = punkt(0.75f, 0.7f);
            java.util.Set<Integer> farben = new java.util.HashSet<>();
            for (int y = (int) a[1]; y < b[1]; y += 6) {
                for (int x = (int) a[0]; x < b[0]; x += 6) {
                    farben.add(bild.getRGB(x, y) & 0xE0E0E0);
                }
            }
            info.accept("TikTok Ton: " + farben.size() + " Farben im Video");
            return farben.size() > 8;
        } catch (IOException e) {
            return false;
        }
    }

    private void stille(String wo) {
        boolean still = warten(4, () -> zeile("ton=").contains("spielt=0 hoerbar=0"));
        gemeldet.clear();
        ctx.waitTicks(60);
        pruefen.accept("TikTok Ton: Kein Ton " + wo, still && gemeldet.stream().noneMatch(m -> m.contains("hoerbar=1") || m.contains("spielt=1")));
        gemeldet.add("ton= spielt=0 hoerbar=0");
    }

    private void js(String befehl) {
        ctx.runOnClient(mc -> TikTok.tab().browser.getCefBrowser().executeJavaScript(befehl, "", 0));
    }

    private double lautstaerke() {
        String s = zeile("ton=");
        int i = s.indexOf(" v=");
        return i < 0 ? -1 : Double.parseDouble(s.substring(i + 3, i + 7));
    }

    /** Punkt in Einheiten des Handybildschirms (180 breit). */
    private double[] handy(float x, float y) {
        return ctx.computeOnClient(mc -> {
            var b = HandyMod.anzeige().bildschirm();
            float f = ((HandyAnzeigeZugriff) (Object) HandyMod.anzeige()).handyErweiterung$faktor();
            double s = mc.getWindow().getGuiScale();
            return new double[] {(b.x() + x * f) * s, (b.y() + y * f) * s};
        });
    }

    private void klickHandy(float x, float y) {
        double[] p = handy(x, y);
        ctx.getInput().setCursorPos(p[0], p[1]);
        ctx.waitTicks(3);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(2);
    }

    private void ziehenHandy(float x, float y, float zx, float zy) {
        double[] a = handy(x, y);
        double[] b = handy(zx, zy);
        ziehen(a[0], a[1], b[0] - a[0], b[1] - a[1]);
    }

    /** TikToks neue Seite: Sitzt alles richtig, und bewegt sich das Bild vom ersten Moment an mit dem Ton? */
    private void neueSeite() {
        ctx.runOnClient(mc -> TikTok.schliessen());
        oeffnen();
        pruefen.accept("TikTok neu: erstes Video spielt", warten(60, () -> hat("spielt=0")));
        info.accept("TikTok neu: " + zeile("spielt=0"));
        pruefen.accept("TikTok neu: Bild läuft vom ersten Moment an mit", bildLaeuft("tiktok_neu_01_start", 5));
        String css = zeile("aussehen=");
        pruefen.accept("TikTok neu: Video füllt den Schirm, Knöpfe sind im Bild (" + css + ")",
                css.contains("x=0 ") && breit(css) && css.contains("leiste=0") && css.contains("knopf=true"));
        pruefen.accept("TikTok neu: gleich die ganze Datei statt Häppchen", hat("mse=false"));
        pruefen.accept("TikTok neu: kein HEVC versprochen (" + zeile("codecs=") + ", " + zeile("hevc=") + ")",
                hat("codecs= h264=probably hevc=nein") && hat("hevc=spielt nicht"));
        for (int i = 1; i < 4; i++) {
            int nr = i;
            wischen(-60);
            pruefen.accept("TikTok neu: Wischen zeigt Video " + i, warten(20, () -> hat("spielt=" + nr)));
            info.accept("TikTok neu: " + zeile("spielt=" + i));
            pruefen.accept("TikTok neu: Bild von Video " + i + " läuft mit", bildLaeuft("tiktok_neu_02_video" + i, 3));
        }

        // Kommentare: ein Blatt von unten, darin rollen wischt nicht zum nächsten Video
        gemeldet.clear();
        klickKnopf("comment-icon");
        pruefen.accept("TikTok neu: Kommentare öffnen sich", warten(5, () -> hat("kommentare=")));
        String k = zeile("kommentare=");
        pruefen.accept("TikTok neu: Kommentare kommen als Blatt von unten (" + k + ")", k.contains("x=0 ") && breit(k) && k.matches(".* unten=-?[01] .*") && !k.contains("oben=0"));
        ctx.waitTicks(10);
        ctx.takeScreenshot("tiktok_neu_03_kommentare");
        double[] p = punkt(0.4f, 0.7f);
        ziehen(p[0], p[1], 0, -50 * p[2]);
        pruefen.accept("TikTok neu: Kommentare lassen sich rollen (" + zeile("gerollt=") + ")", warten(4, () -> hat("gerollt=")) && !hat("spielt="));

        // Handy weg und wieder da
        gemeldet.clear();
        ctx.runOnClient(mc -> HandyMod.anzeige().home());
        pruefen.accept("TikTok neu: Pause beim Verlassen der App", warten(6, () -> hat("pause")));
        ctx.waitTicks(40);
        oeffnen();
        pruefen.accept("TikTok neu: Läuft beim Zurückkommen weiter", warten(8, () -> hat("weiter")));
        pruefen.accept("TikTok neu: Bild läuft danach mit", bildLaeuft("tiktok_neu_04_zurueck", 3));

        // Lupe: eigene Suchleiste, gleich lostippen
        gemeldet.clear();
        klick(0.93f, 0.075f);
        pruefen.accept("TikTok neu: Die Lupe führt zu Entdecken", warten(10, () -> hat("seite=/explore")));
        pruefen.accept("TikTok neu: Suchfeld ist gleich aktiv", warten(5, () -> ctx.computeOnClient(mc -> TikTok.seite().zustand().tippt())));
        warten(5, () -> hat("entdecken="));
        String e = zeile("entdecken=");
        pruefen.accept("TikTok neu: Entdecken passt aufs Handy (" + e + ")",
                e.contains("x=0 ") && breit(e) && e.contains("leiste=0") && e.contains("suchleiste=84") && e.contains("darunter=true") && e.contains("dunkel=true"));
        ctx.getInput().typeChars("minecraft häuser");
        ctx.waitTicks(10);
        ctx.takeScreenshot("tiktok_neu_05_entdecken");
        ctx.getInput().pressKey(InputConstants.KEY_RETURN);
        pruefen.accept("TikTok neu: Suche schickt den Text ab (" + zeile("seite=/search") + ")", warten(10, () -> hat("seite=/search suche=minecraft häuser")));
        ctx.waitTicks(30);
        ctx.takeScreenshot("tiktok_neu_06_suche");

        // Im Voraus laden: Handy einstecken, App zu, Handy wieder herausholen – TikTok lädt still, beim Antippen läuft es sofort
        ctx.runOnClient(mc -> {
            TikTok.schliessen();
            HandyMod.anzeige().home();
            HandyMod.anzeige().umschalten();
            TikTok.wieNachNeustart();
        });
        gemeldet.clear();
        ctx.waitTicks(20);
        pruefen.accept("TikTok neu: Handy in der Tasche lädt nichts", ctx.computeOnClient(mc -> TikTok.tab() == null));
        ctx.runOnClient(mc -> HandyMod.anzeige().umschalten());
        pruefen.accept("TikTok neu: Handy in der Hand lädt TikTok schon", warten(20, () -> hat("seite=/foryou")));
        ctx.waitTicks(60);
        pruefen.accept("TikTok neu: Im Voraus geladen spielt nichts", ctx.computeOnClient(mc -> !TikTok.hoerbar()) && !uhr().endsWith("spielt"));
        gemeldet.clear();
        long t = System.nanoTime();
        oeffnen();
        boolean spielt = warten(5, () -> uhr().endsWith("spielt"));
        long ms = (System.nanoTime() - t) / 1_000_000;
        pruefen.accept("TikTok neu: Beim Antippen läuft das Video sofort (" + ms + " ms)", spielt && ms < 2500);
        pruefen.accept("TikTok neu: auch dann mit Bild", bildLaeuft("tiktok_neu_07_vorab", 3));
    }

    /** So breit wie der Schirm: 390 Seiten-Pixel, in einem kleinen Fenster auf ganze Bildpunkte gerundet ein paar mehr. */
    private static boolean breit(String zeile) {
        var m = java.util.regex.Pattern.compile("b=(\\d+)").matcher(zeile);
        return m.find() && Math.abs(Integer.parseInt(m.group(1)) - 390) <= 3;
    }

    private void klickKnopf(String name) {
        String o = auswerten("(function(){var r=document.querySelector('[data-e2e=\"" + name + "\"] button').getBoundingClientRect();"
                + "return (r.x+r.width/2)/innerWidth+'|'+(r.y+r.height/2)/innerHeight})()");
        String[] t = o.split("\\|");
        klick(Float.parseFloat(t[0]), Float.parseFloat(t[1]));
    }

    private String auswerten(String skript) {
        TikTokTab s = ctx.computeOnClient(mc -> TikTok.seite());
        try {
            String r = s == null ? null : s.leitung.auswerten(skript).get(2, java.util.concurrent.TimeUnit.SECONDS);
            return r == null ? "" : r;
        } catch (Exception e) {
            return "";
        }
    }

    private String uhr() {
        return auswerten(TikTokNachbau.UHR);
    }

    /** Fotografiert den Schirm mehrmals und vergleicht: Zeigt das Handy die Sekunde des Videos, die gerade zu hören ist? */
    private boolean bildLaeuft(String name, int anzahl) {
        int gut = 0;
        int verpasst = 0;
        StringBuilder was = new StringBuilder();
        for (int i = 0; i < anzahl; i++) {
            String[] vorher = uhr().split("\\|");
            Path datei = ctx.takeScreenshot(i == 0 ? name : name + "_" + i);
            String[] nachher = uhr().split("\\|");
            if (vorher.length == 3 && nachher.length == 3) {
                try {
                    var bild = javax.imageio.ImageIO.read(datei.toFile());
                    double[] p = punkt(0.5f, 0.25f);
                    int rgb = bild.getRGB((int) p[0], (int) p[1]);
                    double von = Double.parseDouble(vorher[0]);
                    double bis = Double.parseDouble(nachher[0]);
                    boolean ok = nachher[2].equals("spielt") && TikTokNachbau.passt(rgb, Integer.parseInt(vorher[1]), von, bis < von ? bis + 12 : bis);
                    gut += ok ? 1 : 0;
                    was.append(String.format(java.util.Locale.ROOT, " %.2f–%.2f s #%06x %s;", von, bis, rgb & 0xFFFFFF, ok ? "passt" : "PASST NICHT"));
                } catch (IOException e) {
                    was.append(' ').append(e);
                }
            } else if (verpasst++ < 3) {
                was.append(" (keine Antwort, noch einmal)");
                i--; // eine Antwort von Chromium geht auf dem Testrechner manchmal verloren
            } else {
                was.append(" keine Uhr;");
            }
            ctx.waitTicks(9);
        }
        info.accept("TikTok neu, " + name + ":" + was);
        return gut == anzahl;
    }

    /** Das echte TikTok: nur anschauen, nichts anklicken. */
    private void echt() {
        oeffnen();
        warten(15 * 60, () -> ctx.computeOnClient(mc -> Browser.bereit()));
        long t = System.nanoTime();
        for (int i = 1; i <= 14; i++) {
            ctx.waitTicks(16);
            ctx.takeScreenshot("tiktok_echt_" + i);
            info.accept(String.format(java.util.Locale.ROOT, "TikTok echt %.1f s: ", (System.nanoTime() - t) / 1e9)
                    + ctx.computeOnClient(mc -> TikTok.seite() == null ? "-" : TikTok.seite().zustand() + ", Videos " + TikTok.seite().videos.anzahl())
                    + ", umgewandelt " + VideoUmwandler.umgewandelt() + ", " + auswerten("[].map.call(document.querySelectorAll('video,audio'),function(v){"
                    + "return v.tagName+' '+(v.paused?'steht':'spielt')+' '+v.currentTime.toFixed(1)+' s, '+(v.getVideoPlaybackQuality?v.getVideoPlaybackQuality().totalVideoFrames:0)+' Bilder'}).join('; ')"));
        }
        ctx.runOnClient(mc -> TikTok.schliessen());
    }

    // ---------------------------------------------------------------- Bedienung

    private void oeffnen() {
        ctx.runOnClient(mc -> {
            HandyMod.einstellungen().bedienen = "umschalten";
            HandyAnzeige a = HandyMod.anzeige();
            if (!a.offen()) {
                a.umschalten();
            }
            a.home();
            HandyIntegration.oeffnen(new TikTokSeite());
            if (!(mc.gui.screen() instanceof BedienScreen)) {
                mc.gui.setScreen(new BedienScreen(a));
            }
        });
        ctx.waitTicks(12);
    }

    /** Punkt auf der Webseite (Anteile 0–1) in Fenster-Pixeln. */
    private double[] punkt(float ax, float ay) {
        return ctx.computeOnClient(mc -> {
            var b = HandyMod.anzeige().bildschirm();
            float f = ((HandyAnzeigeZugriff) (Object) HandyMod.anzeige()).handyErweiterung$faktor();
            double s = mc.getWindow().getGuiScale();
            return new double[] {(b.x() + b.b() * ax) * s, (b.y() + (b.h() - 35 * f) * ay) * s, f * s};
        });
    }

    private void klick(float ax, float ay) {
        double[] p = punkt(ax, ay);
        ctx.getInput().setCursorPos(p[0], p[1]);
        ctx.waitTicks(6); // die Seite meldet, was unter der Maus liegt
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    private void doppelt(float ax, float ay) {
        double[] p = punkt(ax, ay);
        ctx.getInput().setCursorPos(p[0], p[1]);
        ctx.waitTicks(6);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(2);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    private void klickLeiste(int nr) {
        double[] p = ctx.computeOnClient(mc -> {
            var b = HandyMod.anzeige().bildschirm();
            float f = ((HandyAnzeigeZugriff) (Object) HandyMod.anzeige()).handyErweiterung$faktor();
            double s = mc.getWindow().getGuiScale();
            return new double[] {(b.x() + b.b() * (nr + 0.5) / 5) * s, (b.y() + b.h() - 25 * f) * s};
        });
        ctx.getInput().setCursorPos(p[0], p[1]);
        ctx.waitTicks(2);
        ctx.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    private void wischen(float weg) {
        double[] p = punkt(0.45f, 0.5f);
        ziehen(p[0], p[1], 0, weg * p[2]);
    }

    private void puzzle() {
        double[] p = punkt(0.12f, 0.52f);
        ziehen(p[0], p[1], 70 * p[2], 0);
    }

    private void ziehen(double x, double y, double dx, double dy) {
        ctx.getInput().setCursorPos(x, y);
        ctx.waitTicks(6);
        ctx.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTick();
        for (int i = 0; i < 8; i++) {
            ctx.getInput().moveCursor(dx / 8, dy / 8);
            ctx.waitTick();
        }
        ctx.waitTicks(2);
        ctx.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
        ctx.waitTicks(3);
    }

    private boolean warten(int sekunden, BooleanSupplier wahr) {
        long bis = System.currentTimeMillis() + sekunden * 1000L;
        while (System.currentTimeMillis() < bis) {
            if (wahr.getAsBoolean()) {
                return true;
            }
            ctx.waitTicks(2);
        }
        return wahr.getAsBoolean();
    }

    // ---------------------------------------------------------------- Meldungen der Seite

    private boolean hat(String anfang) {
        return gemeldet.stream().anyMatch(m -> m.startsWith(anfang));
    }

    private boolean hatNach(String erst, String dann) {
        boolean da = false;
        for (String m : gemeldet) {
            if (da && m.startsWith(dann)) {
                return true;
            }
            da |= m.startsWith(erst);
        }
        return false;
    }

    private String zeile(String anfang) {
        return gemeldet.stream().filter(m -> m.startsWith(anfang)).reduce((a, b) -> b).orElse("nichts gemeldet");
    }

    private int puzzleWeg() {
        try {
            return Integer.parseInt(zeile("puzzle=").substring(7));
        } catch (RuntimeException e) {
            return 0;
        }
    }

    // ---------------------------------------------------------------- Nachbau der Seite

    /** Ein Hochkant-Video mit Ton, 40 Sekunden, rund 5 MB – groß genug, dass „erst alles laden“ auffällt. */
    private static Path video(int nr) throws IOException, InterruptedException {
        Path p = Path.of(System.getProperty("java.io.tmpdir"), "handymod-tiktok-" + nr + ".mp4");
        if (!Files.exists(p)) {
            Process pr = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error", "-f", "lavfi", "-i", "testsrc2=s=576x1024:r=30,hue=h=" + nr * 72,
                    "-f", "lavfi", "-i", "sine=f=" + (300 + nr * 90), "-t", "40", "-c:v", "libx264", "-preset", "veryfast", "-b:v", "1000k",
                    "-pix_fmt", "yuv420p", "-c:a", "aac", "-movflags", "+faststart", p.toString()).inheritIO().start();
            if (pr.waitFor() != 0) {
                throw new IOException("ffmpeg fehlt für den Test");
            }
        }
        return p;
    }
}
