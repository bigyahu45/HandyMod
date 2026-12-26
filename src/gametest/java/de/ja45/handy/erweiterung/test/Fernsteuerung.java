package de.ja45.handy.erweiterung.test;

import com.mojang.blaze3d.platform.InputConstants;
import de.ja45.handy.erweiterung.integration.ErweiterungsApps;
import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.messenger.Relay;
import de.ja45.handy.erweiterung.mixin.HandyAnzeigeZugriff;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.BedienScreen;
import de.ja45.handy.mod.ui.HandyAnzeige;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Das Spiel von außen bedienen, zum Ausprobieren ohne Fenster (HANDY_FERN=Ordner). Befehle kommen Zeile für Zeile aus „befehle.txt“,
 * die Antworten stehen in „antwort.txt“, Bilder als PNG im selben Ordner. Koordinaten sind Einheiten des Handybildschirms, etwa 167 breit.
 */
@SuppressWarnings("UnstableApiUsage")
final class Fernsteuerung {
    private final ClientGameTestContext ctx;
    private final TestSingleplayerContext welt;
    private final Path ordner;
    private final Function<ClientGameTestContext, String> messenger;
    private final Map<String, ZweitesHandy> freunde = new HashMap<>();
    private String adresse;

    Fernsteuerung(ClientGameTestContext ctx, TestSingleplayerContext welt, Path ordner, Function<ClientGameTestContext, String> messenger) {
        this.ctx = ctx;
        this.welt = welt;
        this.ordner = ordner;
        this.messenger = messenger;
    }

    void laufen() {
        Path befehle = ordner.resolve("befehle.txt");
        int gelesen = 0;
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            mc.options.guiScale().set(3);
            mc.options.framerateLimit().set(60);
            mc.resizeGui();
            HandyMod.einstellungen().bedienen = "umschalten";
        });
        handy();
        antwort("bereit");
        long letzter = System.currentTimeMillis();
        while (System.currentTimeMillis() - letzter < 240_000) {
            List<String> zeilen;
            try {
                zeilen = Files.exists(befehle) ? Files.readAllLines(befehle) : List.of();
            } catch (IOException e) {
                zeilen = List.of();
            }
            if (zeilen.size() <= gelesen) {
                ctx.waitTicks(2);
                continue;
            }
            String z = zeilen.get(gelesen++).strip();
            letzter = System.currentTimeMillis();
            if (z.equals("ende")) {
                antwort("ende");
                return;
            }
            try {
                antwort(z + " => " + ausfuehren(z));
            } catch (Exception | AssertionError e) {
                antwort(z + " => FEHLER " + e);
            }
        }
        antwort("ende (vier Minuten ohne Befehl)");
    }

    private String ausfuehren(String z) throws Exception {
        String[] t = z.split(" ", 2);
        String rest = t.length > 1 ? t[1] : "";
        String[] a = rest.split(" ");
        switch (t[0]) {
            case "handy" -> handy();
            case "home" -> ctx.runOnClient(mc -> HandyMod.anzeige().home());
            case "zu" -> ctx.runOnClient(mc -> {
                mc.gui.setScreen(null);
                if (HandyMod.anzeige().offen()) {
                    HandyMod.anzeige().umschalten();
                }
            });
            case "apps" -> {
                return ErweiterungsApps.registry().alle().stream().map(x -> x.id()).collect(Collectors.joining(" "));
            }
            case "installieren" -> ctx.runOnClient(mc -> ErweiterungsApps.installationen().herunterladen(rest));
            case "app" -> {
                handy();
                ctx.runOnClient(mc -> {
                    HandyMod.anzeige().home();
                    HandyIntegration.oeffnen(ErweiterungsApps.seite(rest).get());
                });
            }
            case "klick" -> {
                maus(Float.parseFloat(a[0]), Float.parseFloat(a[1]));
                ctx.waitTicks(3);
                ctx.getInput().pressMouse(a.length > 2 && a[2].equals("rechts") ? InputConstants.MOUSE_BUTTON_RIGHT : InputConstants.MOUSE_BUTTON_LEFT);
            }
            case "maus" -> maus(Float.parseFloat(a[0]), Float.parseFloat(a[1]));
            case "ziehe" -> {
                double[] von = punkt(Float.parseFloat(a[0]), Float.parseFloat(a[1]));
                double[] bis = punkt(Float.parseFloat(a[2]), Float.parseFloat(a[3]));
                ctx.getInput().setCursorPos(von[0], von[1]);
                ctx.waitTicks(3);
                ctx.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
                for (int i = 1; i <= 8; i++) {
                    ctx.waitTick();
                    ctx.getInput().setCursorPos(von[0] + (bis[0] - von[0]) * i / 8, von[1] + (bis[1] - von[1]) * i / 8);
                }
                ctx.waitTicks(2);
                ctx.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
            }
            case "rad" -> {
                maus(Float.parseFloat(a[0]), Float.parseFloat(a[1]));
                ctx.waitTicks(2);
                ctx.getInput().scroll(Double.parseDouble(a[2]));
            }
            case "tippe" -> ctx.getInput().typeChars(rest);
            case "taste" -> ctx.getInput().pressKey(taste(rest));
            case "warte" -> ctx.waitTicks(Math.min(1200, Integer.parseInt(rest)));
            case "befehl" -> welt.getServer().runCommand(rest);
            case "seite" -> {
                return ctx.computeOnClient(mc -> String.valueOf(HandyMod.anzeige().offen() ? HandyMod.anzeige().aktuelle() : "Handy zu").replaceAll("@.*", ""));
            }
            case "wo" -> {
                return ctx.computeOnClient(mc -> "Spieler " + mc.player.blockPosition().toShortString() + ", Bildschirm " + mc.gui.screen() + ", " + mc.getFps() + " fps");
            }
            case "messenger" -> {
                adresse = messenger.apply(ctx);
                return adresse == null ? "HANDY_RELAY_JAR fehlt" : adresse;
            }
            case "freund" -> freund(a[0]);
            case "tabliste" -> ctx.runOnClient(mc -> TestServer.inTabListe(mc.getSingleplayerServer(), rest));
            case "schickt" -> freunde.get(a[0]).senden(rest.substring(a[0].length() + 1).replace("$ich", ctx.computeOnClient(mc -> Relay.ich())));
            case "bekam" -> {
                StringBuilder s = new StringBuilder();
                for (var o = freunde.get(a[0]).ein.poll(); o != null; o = freunde.get(a[0]).ein.poll()) {
                    String x = o.toString();
                    s.append("\n    ").append(x.length() > 300 ? x.substring(0, 300) + "…" : x);
                }
                return s.toString();
            }
            case "geld" -> {
                return TestServer.GELD.get() + " $, gezahlt: " + TestServer.GEZAHLT;
            }
            case "bild" -> {
                bild(a[0], a.length > 1 && a[1].equals("ganz"));
                return a[0] + ".png";
            }
            default -> {
                return "unbekannter Befehl";
            }
        }
        ctx.waitTicks(4);
        return "ok";
    }

    private void handy() {
        ctx.runOnClient(mc -> {
            HandyAnzeige h = HandyMod.anzeige();
            if (!h.offen()) {
                h.umschalten();
            }
            if (!(mc.gui.screen() instanceof BedienScreen)) {
                mc.gui.setScreen(new BedienScreen(h));
            }
        });
        ctx.waitTicks(12);
    }

    private void freund(String name) throws Exception {
        if (adresse == null) {
            adresse = messenger.apply(ctx);
        }
        ZweitesHandy f = new ZweitesHandy(adresse, name);
        freunde.put(name, f);
        String ich = ctx.computeOnClient(mc -> Relay.ich());
        f.senden("{\"t\":\"anfrage\",\"an\":\"" + ich + "\"}");
        ctx.waitTicks(20);
        ctx.runOnClient(mc -> Relay.annehmen(name));
        ctx.waitTicks(20);
    }

    /** Punkt auf dem Handybildschirm in Fenster-Pixeln. */
    private double[] punkt(float x, float y) {
        return ctx.computeOnClient(mc -> {
            var b = HandyMod.anzeige().bildschirm();
            float f = ((HandyAnzeigeZugriff) (Object) HandyMod.anzeige()).handyErweiterung$faktor();
            double s = mc.getWindow().getGuiScale();
            return new double[] {(b.x() + x * f) * s, (b.y() + y * f) * s, (b.b()) * s, b.h() * s};
        });
    }

    private void maus(float x, float y) {
        double[] p = punkt(x, y);
        ctx.getInput().setCursorPos(p[0], p[1]);
    }

    private static int taste(String name) throws ReflectiveOperationException {
        return InputConstants.class.getField("KEY_" + name.toUpperCase(java.util.Locale.ROOT)).getInt(null);
    }

    /** Nur das Handy, mit einem Raster am Rand zum Ablesen der Koordinaten, oder das ganze Fenster. */
    private void bild(String name, boolean ganz) throws IOException {
        Path p = ctx.takeScreenshot("fern_" + name);
        BufferedImage b = ImageIO.read(p.toFile());
        if (!ganz && ctx.computeOnClient(mc -> HandyMod.anzeige().offen())) {
            double[] o = punkt(0, 0);
            double e = (punkt(100, 0)[0] - o[0]) / 100;
            int rand = 34;
            int x0 = (int) o[0] - rand;
            int y0 = (int) o[1] - rand;
            int w = (int) o[2] + 2 * rand;
            int h = (int) o[3] + 2 * rand;
            BufferedImage n = new BufferedImage(w * 2, h * 2, BufferedImage.TYPE_INT_RGB);
            var g = n.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(b, -x0 * 2, -y0 * 2, b.getWidth() * 2, b.getHeight() * 2, null);
            g.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.PLAIN, 17));
            for (int i = 0; i * e * 2 < h * 2 - rand * 2; i += 20) {
                int py = (int) (rand * 2 + i * e * 2);
                int px = (int) (rand * 2 + i * e * 2);
                g.setColor(java.awt.Color.BLACK);
                g.fillRect(0, py - 9, 36, 19);
                g.setColor(java.awt.Color.YELLOW);
                g.drawString(String.valueOf(i), 2, py + 7);
                if (i <= 180) {
                    g.setColor(java.awt.Color.BLACK);
                    g.fillRect(px - 16, 0, 34, 19);
                    g.setColor(java.awt.Color.YELLOW);
                    g.drawString(String.valueOf(i), px - 14, 16);
                }
            }
            g.dispose();
            b = n;
        }
        ImageIO.write(b, "png", ordner.resolve(name + ".png").toFile());
    }

    private void antwort(String s) {
        try {
            Files.writeString(ordner.resolve("antwort.txt"), s + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
