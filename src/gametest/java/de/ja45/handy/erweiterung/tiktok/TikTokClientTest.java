package de.ja45.handy.erweiterung.tiktok;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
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
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * Die TikTok-App im echten Spiel mit echtem Chromium. Gegenüber steht eine nachgebaute Seite mit denselben Merkmalen wie
 * TikToks Webseite (data-e2e-Namen, Videoliste im HTML, Videos auf einem anderen Server, die nur mit Freigabe spielen).
 * Mit HANDY_TIKTOK_ECHT=1 wird stattdessen das echte TikTok geöffnet (nur Bilder, keine Prüfungen).
 */
@SuppressWarnings("UnstableApiUsage")
public final class TikTokClientTest {
    private static final int VIDEOS = 5;
    private final ClientGameTestContext ctx;
    private final BiConsumer<String, Boolean> pruefen;
    private final Consumer<String> info;
    private final List<String> gemeldet = new CopyOnWriteArrayList<>();
    private final Map<String, String> freigabe = new ConcurrentHashMap<>();
    private int port;
    private volatile boolean neuesLayout;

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
        HttpServer server = null;
        try {
            Path[] videos = new Path[VIDEOS];
            for (int i = 0; i < VIDEOS; i++) {
                videos[i] = video(i);
            }
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(Executors.newCachedThreadPool(Thread.ofPlatform().daemon().factory())); // sonst wartet das Spiel beim Beenden darauf
            port = server.getAddress().getPort();
            server.createContext("/", ex -> antworten(ex, videos));
            server.start();
            System.setProperty("handymod.tiktok.adresse", "http://127.0.0.1:" + port);
            ablauf();
            neuesLayout();
        } catch (Exception e) {
            info.accept("TikTok-Test abgebrochen: " + e);
            pruefen.accept("TikTok: Test läuft durch", false);
        } finally {
            ctx.runOnClient(mc -> TikTok.schliessen());
            if (server != null) {
                server.stop(0);
            }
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
        pruefen.accept("TikTok: Video füllt den Schirm, Seitenleiste ist weg (" + css + ")", css.contains("voll=true") && css.contains("leiste=0"));
        pruefen.accept("TikTok: Freigabe geht genau an diese Seite", freigabe.values().stream().allMatch(o -> o.equals("http://127.0.0.1:" + port)) && !freigabe.isEmpty());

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

    /** TikToks neues Layout ohne sprechende Klassen: keine Seitenleiste, Lautstärke am Handy, und Stille, sobald die App zu ist. */
    private void neuesLayout() {
        neuesLayout = true;
        ctx.runOnClient(mc -> {
            HandyMod.anzeige().home();
            TikTok.schliessen();
            TikTok.laut(0.8f);
        });
        ctx.waitTicks(10);
        gemeldet.clear();
        oeffnen();
        pruefen.accept("TikTok neu: Video spielt mit Ton", warten(60, () -> hat("ton= spielt=1 hoerbar=1")));
        warten(10, () -> hat("neu="));
        ctx.waitTicks(10);
        String s = zeile("neu=");
        pruefen.accept("TikTok neu: Keine Seitenleiste, Video ab dem linken Rand und so breit wie das Handy (" + s + ")", s.contains("x=0 ") && s.contains("voll=true leiste=0"));
        pruefen.accept("TikTok neu: Das Video ist wirklich zu sehen, nicht nur eine weiße Fläche", bunt());
        pruefen.accept("TikTok neu: Herz und Kommentare liegen auf dem Bild", s.contains("herz=true"));
        pruefen.accept("TikTok neu: Lautstärke gilt (halbe Seite mal 80 % = 0.40): " + zeile("ton="), warten(5, () -> zeile("ton=").contains("v=0.40 stumm=false")));

        // Lautsprecher oben links: erster Tipp klappt den Regler auf, dann ziehen
        klickHandy(13, 23);
        ctx.waitTicks(4);
        ctx.takeScreenshot("tiktok_07_lautstaerke");
        ziehenHandy(100, 44, 48, 44);
        pruefen.accept("TikTok neu: Regler ziehen macht leiser (" + zeile("ton=") + ")", warten(5, () -> lautstaerke() > 0.02 && lautstaerke() < 0.25));
        double leise = ctx.computeOnClient(mc -> (double) WebAppDaten.get().lautTikTok);
        pruefen.accept("TikTok neu: Eingestellte Lautstärke ist gemerkt (" + leise + ")", Math.abs(leise * 0.5 - lautstaerke()) < 0.02);
        ctx.getInput().pressKey(InputConstants.KEY_M);
        pruefen.accept("TikTok neu: M schaltet stumm", warten(5, () -> zeile("ton=").contains("hoerbar=0")));
        ctx.waitTicks(4);
        ctx.takeScreenshot("tiktok_08_stumm");
        ctx.getInput().pressKey(InputConstants.KEY_M);
        pruefen.accept("TikTok neu: M macht wieder so laut wie vorher", warten(5, () -> zeile("ton=").contains("hoerbar=1") && Math.abs(leise * 0.5 - lautstaerke()) < 0.02));

        // Ganz nach links ziehen und wieder laut: Es gilt der Wert vor dem Ziehen, nicht einer von unterwegs
        klickHandy(13, 23);
        ctx.waitTicks(4);
        ziehenHandy(100, 44, 10, 44);
        pruefen.accept("TikTok neu: Ganz links ist stumm", warten(5, () -> zeile("ton=").contains("hoerbar=0")));
        ctx.getInput().pressKey(InputConstants.KEY_M);
        double wieder = ctx.computeOnClient(mc -> (double) WebAppDaten.get().lautTikTok);
        pruefen.accept("TikTok neu: Danach wieder so laut wie vor dem Ziehen (" + wieder + " statt " + leise + ")", Math.abs(wieder - leise) < 0.01);

        // App-Übersicht: TikTok ist nur als Bild zu sehen und bleibt still
        js("window.__drang=1");
        ctx.runOnClient(mc -> de.ja45.handy.erweiterung.ui.AppWechsel.uebersicht(HandyMod.anzeige()));
        stille("in der App-Übersicht");
        ctx.takeScreenshot("tiktok_09_uebersicht");
        pruefen.accept("TikTok neu: Die App-Übersicht zeigt das letzte Bild", ctx.computeOnClient(mc -> TikTok.tab() != null));
        js("window.__drang=0");
        oeffnen();
        pruefen.accept("TikTok neu: Nach der App-Übersicht läuft es weiter", warten(15, () -> zeile("ton=").contains("spielt=1 hoerbar=1")));

        // App verlassen, während die Seite mit aller Kraft weiterspielen will
        js("window.__drang=1");
        ctx.runOnClient(mc -> HandyMod.anzeige().home());
        stille("auf dem Startbildschirm");
        js("location.reload()");
        ctx.waitTicks(80);
        pruefen.accept("TikTok neu: Auch nach dem Neuladen im Hintergrund kein Ton (" + zeile("ton=") + ")", !zeile("ton=").contains("hoerbar=1"));
        oeffnen();
        pruefen.accept("TikTok neu: Beim Zurückkommen ist der Ton wieder da", warten(15, () -> zeile("ton=").contains("spielt=1 hoerbar=1")));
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
        try (var ein = Files.newInputStream(ctx.takeScreenshot("tiktok_06_neues_layout"))) {
            var bild = javax.imageio.ImageIO.read(ein);
            double[] a = punkt(0.1f, 0.3f);
            double[] b = punkt(0.75f, 0.7f);
            java.util.Set<Integer> farben = new java.util.HashSet<>();
            for (int y = (int) a[1]; y < b[1]; y += 6) {
                for (int x = (int) a[0]; x < b[0]; x += 6) {
                    farben.add(bild.getRGB(x, y) & 0xE0E0E0);
                }
            }
            info.accept("TikTok neu: " + farben.size() + " Farben im Video");
            return farben.size() > 8;
        } catch (IOException e) {
            return false;
        }
    }

    private void stille(String wo) {
        boolean still = warten(4, () -> zeile("ton=").contains("spielt=0 hoerbar=0"));
        gemeldet.clear();
        ctx.waitTicks(60);
        pruefen.accept("TikTok neu: Kein Ton " + wo, still && gemeldet.stream().noneMatch(m -> m.contains("hoerbar=1") || m.contains("spielt=1")));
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

    /** Das echte TikTok: nur anschauen, nichts anklicken. */
    private void echt() {
        oeffnen();
        warten(15 * 60, () -> ctx.computeOnClient(mc -> Browser.bereit()));
        for (int i = 1; i <= 8; i++) {
            ctx.waitTicks(40);
            ctx.takeScreenshot("tiktok_echt_" + i);
            info.accept("TikTok echt " + i * 2 + " s: " + ctx.computeOnClient(mc -> TikTok.seite() == null ? "-" : TikTok.seite().zustand() + ", Videos " + TikTok.seite().videos.anzahl())
                    + ", umgewandelt " + VideoUmwandler.umgewandelt());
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

    private void antworten(HttpExchange ex, Path[] videos) throws IOException {
        try {
            String pfad = ex.getRequestURI().getPath();
            String frage = ex.getRequestURI().getRawQuery();
            if (pfad.startsWith("/video/tos/")) {
                videoSenden(ex, videos[pfad.charAt(pfad.lastIndexOf(".mp4") - 1) - '0']);
                return;
            }
            if (pfad.equals("/melde")) {
                gemeldet.add(URLDecoder.decode(frage, StandardCharsets.UTF_8));
                senden(ex, 200, "text/plain", "ok");
                return;
            }
            String datei = pfad.startsWith("/login") ? "login.html" : neuesLayout ? "feed-neu.html" : "feed.html";
            try (InputStream ein = TikTokClientTest.class.getResourceAsStream("/tiktok-nachbau/" + datei)) {
                String html = new String(ein.readAllBytes(), StandardCharsets.UTF_8);
                StringBuilder liste = new StringBuilder();
                for (int i = 0; i < VIDEOS; i++) {
                    String url = "http://localhost:" + port + "/video/tos/t/b/v" + i + ".mp4";
                    liste.append(i == 0 ? "" : ",").append("{\"id\":\"n").append(i).append("\",\"video\":{\"playAddr\":\"").append(url)
                            .append("\",\"bitrateInfo\":[{\"CodecType\":\"h264\",\"Bitrate\":1000000,\"PlayAddr\":{\"Width\":576,\"Height\":1024,\"UrlList\":[\"")
                            .append(url).append("?a=1\"]}}]}}");
                }
                senden(ex, 200, "text/html; charset=utf-8", html.replace("__LISTE__", liste).replace("__PORT__", String.valueOf(port)));
            }
        } finally {
            ex.close();
        }
    }

    private static void senden(HttpExchange ex, int status, String typ, String text) throws IOException {
        byte[] b = text.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", typ);
        ex.sendResponseHeaders(status, b.length);
        ex.getResponseBody().write(b);
    }

    /** Wie TikToks Videoserver: Teilbereiche, Freigabe nur für die anfragende Seite, und so schnell wie eine normale Leitung. */
    private void videoSenden(HttpExchange ex, Path datei) throws IOException {
        byte[] d = Files.readAllBytes(datei);
        String herkunft = ex.getRequestHeaders().getFirst("Origin");
        if (herkunft != null) {
            freigabe.put(ex.getRequestURI().toString(), herkunft);
            ex.getResponseHeaders().add("Access-Control-Allow-Origin", herkunft);
            ex.getResponseHeaders().add("Access-Control-Allow-Credentials", "true");
        }
        String r = ex.getRequestHeaders().getFirst("Range");
        int von = 0;
        int bis = d.length - 1;
        if (r != null) {
            String[] t = r.substring(6).split("-", 2);
            von = Integer.parseInt(t[0]);
            bis = t[1].isEmpty() ? bis : Math.min(bis, Integer.parseInt(t[1]));
            ex.getResponseHeaders().add("Content-Range", "bytes " + von + "-" + bis + "/" + d.length);
        }
        ex.getResponseHeaders().add("Content-Type", "video/mp4");
        ex.sendResponseHeaders(r == null ? 200 : 206, bis - von + 1);
        try (var aus = ex.getResponseBody()) {
            Thread.sleep(60);
            for (int p = von; p <= bis; p += 32768) { // rund 16 MBit/s
                aus.write(d, p, Math.min(32768, bis - p + 1));
                Thread.sleep(16);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
