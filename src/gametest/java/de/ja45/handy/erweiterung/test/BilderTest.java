package de.ja45.handy.erweiterung.test;

import de.ja45.handy.erweiterung.appstore.HandyApp;
import de.ja45.handy.erweiterung.integration.ErweiterungsApps;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.BedienScreen;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.seiten.EinstellungenSeite;
import de.ja45.handy.mod.ui.seiten.GroesseSeite;
import de.ja45.handy.mod.ui.seiten.SperrSeite;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * Ein Bild von jeder App in 1920×1080, zum Durchsehen (HANDY_NUR_BILDER=1). Mit HANDY_NUR_BILDER=start nur die ersten Seiten.
 * Geprüft wird nur, dass sich jede App ohne Fehler zeichnen lässt.
 */
@SuppressWarnings("UnstableApiUsage")
final class BilderTest {
    private BilderTest() {
    }

    static void test(ClientGameTestContext ctx, BiConsumer<String, Boolean> pruefen, Consumer<String> info) {
        ctx.getInput().resizeWindow(1920, 1080);
        ctx.runOnClient(mc -> {
            mc.options.framerateLimit().set(120);
            mc.options.guiScale().set(3);
            mc.resizeGui();
            HandyMod.einstellungen().bedienen = "umschalten";
            HandyAnzeige a = HandyMod.anzeige();
            if (!a.offen()) {
                a.umschalten();
            }
            mc.gui.setScreen(new BedienScreen(a));
        });
        ctx.waitTicks(20);
        List<String> namen = new ArrayList<>();
        List<Supplier<Seite>> seiten = new ArrayList<>();
        namen.add("0_sperr");
        seiten.add(SperrSeite::new);
        namen.add("0_einstellungen");
        seiten.add(EinstellungenSeite::new);
        namen.add("0_groesse");
        seiten.add(GroesseSeite::new);
        ctx.runOnClient(mc -> HandyMod.anzeige().home());
        ctx.waitTicks(15);
        ctx.takeScreenshot("bild_0_start");
        boolean alle = !"start".equals(System.getenv("HANDY_NUR_BILDER"));
        for (var app : de.ja45.handy.mod.ui.seiten.StartSeite.apps()) {
            namen.add(app.symbol().replace("app_", "1_"));
            seiten.add(app.seite());
        }
        if (alle) {
            for (HandyApp app : ErweiterungsApps.registry().alle()) {
                String n = "2_" + app.id();
                if (!namen.contains("1_" + app.id())) {
                    namen.add(n);
                    seiten.add(ErweiterungsApps.seite(app.id()));
                }
            }
        }
        int gut = 0;
        for (int i = 0; i < namen.size(); i++) {
            Supplier<Seite> s = seiten.get(i);
            String n = namen.get(i);
            try {
                ctx.runOnClient(mc -> {
                    HandyMod.anzeige().home();
                    HandyMod.anzeige().oeffne(s.get());
                });
                ctx.waitTicks(12);
                ctx.takeScreenshot("bild_" + n);
                gut++;
            } catch (RuntimeException | AssertionError e) {
                info.accept("Bild " + n + ": " + e);
            }
        }
        pruefen.accept("Bilder: jede Seite lässt sich zeichnen (" + gut + " von " + namen.size() + ")", gut == namen.size());
        zeiten(ctx, info);
    }

    /** Wie viel Zeit das offene Handy pro Bild kostet: abwechselnd mit und ohne gemessen. */
    private static void zeiten(ClientGameTestContext ctx, Consumer<String> info) {
        ctx.runOnClient(mc -> {
            mc.options.framerateLimit().set(260);
            mc.options.enableVsync().set(false);
            HandyMod.anzeige().home();
        });
        double[][] ms = new double[2][3];
        for (int runde = 0; runde < 3; runde++) {
            for (int an = 0; an < 2; an++) {
                boolean soll = an == 1;
                ctx.runOnClient(mc -> {
                    if (HandyMod.anzeige().offen() != soll) {
                        HandyMod.anzeige().umschalten();
                    }
                    mc.gui.setScreen(null);
                });
                ctx.waitTicks(50); // der Zähler von Minecraft gilt für die letzte ganze Sekunde
                ms[an][runde] = 1000.0 / Math.max(1, ctx.computeOnClient(mc -> mc.getFps()));
            }
        }
        for (double[] m : ms) {
            java.util.Arrays.sort(m);
        }
        info.accept(String.format("Zeit pro Bild (1080p): ohne Handy %.2f ms, mit Handy %.2f ms", ms[0][1], ms[1][1]));
    }
}
