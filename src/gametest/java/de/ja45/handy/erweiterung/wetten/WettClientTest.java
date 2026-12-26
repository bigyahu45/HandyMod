package de.ja45.handy.erweiterung.wetten;

import com.google.gson.JsonObject;
import de.ja45.handy.erweiterung.integration.ErweiterungsApps;
import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.messenger.Relay;
import de.ja45.handy.erweiterung.mitteilungen.Mitteilungen;
import de.ja45.handy.erweiterung.test.TestServer;
import de.ja45.handy.erweiterung.test.ZweitesHandy;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.Seite;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Die Spielhalle im echten Spiel: Messenger-Server, ein zweites Handy („Nele“), das auch zu betrügen versucht, und ein Server mit /pay. */
@SuppressWarnings("UnstableApiUsage")
public final class WettClientTest {
    private static final String NELE = "Nele";
    private final ClientGameTestContext ctx;
    private final TestSingleplayerContext welt;
    private final BiConsumer<String, Boolean> pruefen;
    private final Consumer<String> info;
    private final String adresse;
    private final Random zufall = new Random();
    private ZweitesHandy nele;
    private String ich;

    public WettClientTest(ClientGameTestContext ctx, TestSingleplayerContext welt, BiConsumer<String, Boolean> pruefen, Consumer<String> info, String adresse) {
        this.ctx = ctx;
        this.welt = welt;
        this.pruefen = pruefen;
        this.info = info;
        this.adresse = adresse;
    }

    public void test() {
        try {
            ich = ctx.computeOnClient(mc -> Relay.ich());
            nele = new ZweitesHandy(adresse, NELE);
            nele.senden("{\"t\":\"anfrage\",\"an\":\"" + ich + "\"}");
            warten(() -> ctx.computeOnClient(mc -> !Relay.anfragen().isEmpty() || Relay.freund(NELE) != null));
            ctx.runOnClient(mc -> Relay.annehmen(NELE));
            pruefen("Freund ist online", warten(() -> ctx.computeOnClient(mc -> Relay.freund(NELE) != null && Relay.freund(NELE).online())));
            ablauf();
        } catch (Exception e) {
            java.io.StringWriter w = new java.io.StringWriter();
            e.printStackTrace(new java.io.PrintWriter(w));
            pruefen("läuft durch (" + w.toString().lines().limit(6).toList() + ")", false);
        } finally {
            if (nele != null) {
                nele.weg();
            }
            ctx.runOnClient(mc -> HandyMod.anzeige().home());
        }
    }

    private void ablauf() throws Exception {
        pruefen("App liegt nach dem Update auf dem Handy", ErweiterungsApps.installationen().installiert(Wetten.APP_ID));
        // Ohne den Freund auf dem Server geht es nur zum Spaß
        pruefen("Um Geld geht nicht, wenn der Freund woanders spielt: " + hindernis(100), hindernis(100) != null && hindernis(0) == null);
        ctx.runOnClient(mc -> TestServer.inTabListe(mc.getSingleplayerServer(), NELE));
        ctx.waitTicks(5);
        pruefen("Um Geld geht, wenn beide auf dem Server sind", hindernis(100) == null);
        ctx.runOnClient(mc -> Kasse.vorlage("/geldsenden {name} {betrag}"));
        pruefen("Unbekannter Bezahlbefehl fällt auf: " + hindernis(100), hindernis(100) != null);
        zeigen(() -> new KasseSeite());
        ctx.takeScreenshot("wetten_01_kasse_unbekannt");
        ctx.runOnClient(mc -> Kasse.vorlage(""));
        zeigen(() -> new KasseSeite());
        ctx.takeScreenshot("wetten_02_kasse");
        zeigen(() -> new SpielhalleSeite());
        ctx.takeScreenshot("wetten_03_spielhalle");
        zeigen(() -> new WettNeuSeite(WettArt.SSP, NELE));
        ctx.takeScreenshot("wetten_04_herausfordern");

        // Jedes Glücksspiel zweimal, erst gewinnt Nele, dann ich: Es zahlt immer genau der Verlierer
        int bild = 10;
        for (WettArt art : new WettArt[] {WettArt.MUENZE, WettArt.WUERFEL, WettArt.KARTE, WettArt.RAD, WettArt.SSP}) {
            TestServer.GEZAHLT.clear();
            TestServer.GELD.set(1000);
            String name = "wetten_" + bild++ + "_" + art.id;
            Wette v = runde(art, 25, WettSpiel.GAST, name);
            pruefen(art.name + ": verloren, Handy zahlt von selbst " + TestServer.GEZAHLT, an(v, x -> x.stand() == Wette.Stand.VERLOREN) && warten(() -> TestServer.GEZAHLT.contains(NELE + " 25")));
            ctx.waitTicks(40);
            pruefen(art.name + ": genau einmal " + TestServer.GEZAHLT, TestServer.GEZAHLT.size() == 1);
            pruefen(art.name + ": Nele erfährt, dass bezahlt ist", warten(() -> "B".equals(ende(v.sid))));
            ctx.takeScreenshot(name + "_verloren");

            TestServer.GEZAHLT.clear();
            Wette g = runde(art, 25, WettSpiel.GASTGEBER, null);
            ctx.waitTicks(110);
            pruefen(art.name + ": gewonnen, ich zahle nichts", TestServer.GEZAHLT.isEmpty() && an(g, x -> x.stand() == Wette.Stand.GEWONNEN && x.erSchuldet()));
            pruefen(art.name + ": Solange Nele schuldet, geht keine neue Wette um Geld: " + hindernis(5), hindernis(5) != null && hindernis(0) == null);
            ctx.takeScreenshot(name + "_gewonnen");
            nele.spiel(ich, g.sid, art.id, g.verlauf, "B");
            pruefen(art.name + ": Nele hat bezahlt, es geht weiter", warten(() -> an(g, x -> !x.erSchuldet())));
        }
        brett();
        betrug();
        geld();
        zeigen(() -> new SpielhalleSeite());
        ctx.takeScreenshot("wetten_50_verlauf");
        ctx.runOnClient(mc -> HandyIntegration.oeffnen(new de.ja45.handy.erweiterung.messenger.ChatSeite(NELE)));
        ctx.waitTicks(15);
        ctx.takeScreenshot("wetten_51_chat");
    }

    /**
     * Ich fordere heraus, Nele nimmt an. Liefert die Wette, bei Glücksspielen ist sie dann entschieden.
     *
     * @param sieger wer gewinnen soll, 0 = egal. Im echten Spiel geht das nicht: Nele müsste mein Geheimnis kennen, der Test tut es.
     */
    private Wette runde(WettArt art, int einsatz, int sieger, String bild) throws Exception {
        Wette w = ctx.computeOnClient(mc -> Wetten.herausfordern(art, NELE, einsatz, 0));
        if (w == null) {
            throw new IllegalStateException(art.name + ": Herausfordern geht nicht (" + hindernis(einsatz) + ")");
        }
        zeigen(() -> new WettSeite(w.sid));
        JsonObject o = nele.warte("spiel", x -> w.sid.equals(x.get("sid").getAsString()));
        List<Integer> v = verlauf(o);
        if (bild != null) {
            ctx.takeScreenshot(bild + "_angebot");
            pruefen(art.name + ": Angebot kommt an, mein Geheimnis ist nicht dabei", v.size() == 10 && !v.contains(w.geheim[0]) && !v.contains(w.geheim[1]));
        }
        List<Integer> antwort;
        int versuch = 0;
        do {
            antwort = WettSpiel.mit(v, WettSpiel.geheimnis(zufall, versuch++ % 3));
        } while (sieger != 0 && WettSpiel.aus(art, w.sid, ich, NELE, WettSpiel.mit(antwort, w.geheim)).sieger() != sieger);
        nele.spiel(ich, w.sid, art.id, antwort, "");
        if (!warten(() -> an(w, x -> art.brett == null ? x.fertig() : x.stand() == Wette.Stand.LAEUFT))) {
            throw new IllegalStateException(art.name + ": Annahme kommt nicht an");
        }
        JsonObject auf = nele.warte("spiel", x -> w.sid.equals(x.get("sid").getAsString()) && x.getAsJsonArray("zuege").size() == 18);
        WettSpiel ihres = WettSpiel.aus(art, w.sid, ich, NELE, verlauf(auf));
        if (bild != null) {
            ctx.waitTicks(12);
            ctx.takeScreenshot(bild + "_laeuft");
            pruefen(art.name + ": Nele rechnet dasselbe Ergebnis aus", ihres != null && ihres.sieger() == ctx.computeOnClient(mc -> w.spiel().sieger()));
        }
        return w;
    }

    private void brett() throws Exception {
        // Nele fordert zu Tic-Tac-Toe heraus, ich nehme an und gewinne
        TestServer.GEZAHLT.clear();
        String sid = "nelettt000000001";
        int[] geheim = WettSpiel.geheimnis(zufall, 0);
        List<Integer> v = WettSpiel.angebot(WettArt.TTT, sid, 50, NELE, ich, geheim);
        ctx.runOnClient(mc -> HandyMod.anzeige().home());
        nele.spiel(ich, sid, WettArt.TTT.id, v, "");
        pruefen("Tic-Tac-Toe: Mitteilung über die Herausforderung", warten(() -> ctx.computeOnClient(mc -> Mitteilungen.alle().stream().anyMatch(m -> m.text().contains("Um 50 spielen")))));
        ctx.runOnClient(mc -> Mitteilungen.bannerWeg());
        zeigen(() -> new WettSeite(sid));
        ctx.takeScreenshot("wetten_30_annehmen");
        Wette w = ctx.computeOnClient(mc -> Wetten.wette(sid));
        pruefen("Tic-Tac-Toe: Annehmen", ctx.computeOnClient(mc -> Wetten.annehmen(w, 0)));
        List<Integer> angenommen = verlauf(nele.warte("spiel", x -> sid.equals(x.get("sid").getAsString()) && x.getAsJsonArray("zuege").size() == 14));
        List<Integer> stand = WettSpiel.mit(angenommen, geheim);
        nele.spiel(ich, sid, WettArt.TTT.id, stand, "");
        warten(() -> an(w, x -> x.stand() == Wette.Stand.LAEUFT));
        int[] meine = {0, 1, 2};
        int[] ihre = {3, 4, 8};
        int m = 0;
        int n = 0;
        while (!an(w, Wette::fertig) && m + n < 7) {
            if (an(w, Wette::ichBinDran)) {
                int zug = meine[m++];
                boolean ok = ctx.computeOnClient(mc -> Wetten.ziehen(w, zug));
                pruefen("Tic-Tac-Toe: mein Zug " + m, ok && ctx.computeOnClient(mc -> !Wetten.ziehen(w, 7)));
                int groesse = an(w, x -> x.verlauf.size());
                stand = verlauf(nele.warte("spiel", x -> sid.equals(x.get("sid").getAsString()) && x.getAsJsonArray("zuege").size() == groesse));
            } else {
                stand = WettSpiel.mit(stand, ihre[n++]);
                int groesse = stand.size();
                nele.spiel(ich, sid, WettArt.TTT.id, stand, "");
                warten(() -> an(w, x -> x.verlauf.size() == groesse));
            }
            if (m == 2 && n == 1) {
                ctx.waitTicks(4);
                ctx.takeScreenshot("wetten_31_brett");
            }
        }
        pruefen("Tic-Tac-Toe: gewonnen", an(w, x -> x.stand() == Wette.Stand.GEWONNEN));
        ctx.waitTicks(8);
        ctx.takeScreenshot("wetten_32_brett_gewonnen");
        nele.spiel(ich, sid, WettArt.TTT.id, stand, "B");
        warten(() -> an(w, x -> !x.erSchuldet()));

        // Vier gewinnt, ich gebe auf: Das kostet den Einsatz
        TestServer.GEZAHLT.clear();
        TestServer.GELD.set(1000);
        Wette vier = runde(WettArt.VIER, 40, 0, null);
        ctx.waitTicks(5);
        ctx.takeScreenshot("wetten_33_vier");
        ctx.runOnClient(mc -> Wetten.aufgeben(vier));
        pruefen("Vier gewinnt: Aufgeben kostet den Einsatz " + TestServer.GEZAHLT, warten(() -> TestServer.GEZAHLT.contains(NELE + " 40")));
        warten(() -> "GB".equals(ende(vier.sid)));
    }

    /** Was ein veränderter Client versuchen könnte. Nichts davon darf mich Geld kosten oder das Ergebnis drehen. */
    private void betrug() throws Exception {
        TestServer.GEZAHLT.clear();
        TestServer.GELD.set(1000);
        // Eine fertige, angeblich verlorene Wette, der ich nie zugestimmt habe
        int[] h = WettSpiel.geheimnis(zufall, 0);
        String sid = "betrug0000000001";
        for (int i = 0; i < 20; i++) {
            List<Integer> v = WettSpiel.mit(WettSpiel.mit(WettSpiel.angebot(WettArt.MUENZE, sid, 500, NELE, ich, h), WettSpiel.geheimnis(zufall, 0)), h);
            if (WettSpiel.aus(WettArt.MUENZE, sid, NELE, ich, v).sieger() == WettSpiel.GASTGEBER) {
                nele.spiel(ich, sid, WettArt.MUENZE.id, v, "");
                break;
            }
        }
        ctx.waitTicks(20);
        pruefen("Betrug: Wette ohne meine Zustimmung wird ignoriert", ctx.computeOnClient(mc -> Wetten.wette(sid) == null));

        // Annahme in meinem Namen
        String sid2 = "betrug0000000002";
        List<Integer> angebot = WettSpiel.angebot(WettArt.MUENZE, sid2, 500, NELE, ich, h);
        nele.spiel(ich, sid2, WettArt.MUENZE.id, angebot, "");
        warten(() -> ctx.computeOnClient(mc -> Wetten.wette(sid2) != null));
        Wette w2 = ctx.computeOnClient(mc -> Wetten.wette(sid2));
        nele.spiel(ich, sid2, WettArt.MUENZE.id, WettSpiel.mit(WettSpiel.mit(angebot, WettSpiel.geheimnis(zufall, 0)), h), "");
        ctx.waitTicks(20);
        pruefen("Betrug: Nele kann nicht für mich annehmen", an(w2, x -> x.stand() == Wette.Stand.ANGEBOT));

        // Nach meiner Annahme ein anderes Geheimnis aufdecken
        ctx.runOnClient(mc -> Wetten.annehmen(w2, 0));
        List<Integer> an = verlauf(nele.warte("spiel", x -> sid2.equals(x.get("sid").getAsString()) && x.getAsJsonArray("zuege").size() == 14));
        nele.spiel(ich, sid2, WettArt.MUENZE.id, WettSpiel.mit(an, WettSpiel.geheimnis(zufall, 0)), "");
        ctx.waitTicks(20);
        pruefen("Betrug: anderes Geheimnis als versprochen wird abgelehnt", an(w2, x -> x.stand() == Wette.Stand.WARTET));
        pruefen("Betrug: Solange Nele nicht aufdeckt, gibt es keine neue Wette um Geld", hindernis(5) != null);
        // Aufgeben, bevor gelost ist: Früher stand da „Gewonnen“ ohne Ergebnis, und das Spiel stürzte beim Ansehen ab
        zeigen(() -> new WettSeite(sid2));
        nele.spiel(ich, sid2, WettArt.MUENZE.id, an, "G");
        nele.spiel(ich, sid2, WettArt.MUENZE.id, an, "BBBBBB");
        ctx.waitTicks(20);
        pruefen("Betrug: Vor dem Auslosen gibt es nichts aufzugeben und nichts zu bezahlen", an(w2, x -> x.stand() == Wette.Stand.WARTET && x.seine.isEmpty()));
        nele.spiel(ich, sid2, WettArt.MUENZE.id, angebot, "L");
        ctx.waitTicks(20);
        pruefen("Betrug: Zieht Nele zurück, nachdem sie das Ergebnis kennt, platzt die Wette und das fällt auf",
                an(w2, x -> x.stand() == Wette.Stand.GEPLATZT) && ctx.computeOnClient(mc -> Wetten.geplatzt(NELE)) == 1);
        ctx.takeScreenshot("wetten_35_geplatzt");
        zeigen(() -> new WettNeuSeite(WettArt.MUENZE, NELE));
        ctx.waitTicks(10);
        ctx.takeScreenshot("wetten_36_warnung");
        ctx.waitTicks(100);
        pruefen("Betrug: Bis hier wurde nichts gezahlt " + TestServer.GEZAHLT, TestServer.GEZAHLT.isEmpty());
        nele.spiel(ich, sid2, WettArt.MUENZE.id, WettSpiel.mit(an, h), "");
        warten(() -> an(w2, Wette::fertig));
        pruefen("Betrug: Das richtige Geheimnis beendet die Wette", an(w2, Wette::fertig));
        if (an(w2, x -> x.stand() == Wette.Stand.VERLOREN)) {
            warten(() -> an(w2, x -> !x.ichSchulde()));
            ctx.waitTicks(90);
        } else {
            // Nele behauptet, ich hätte aufgegeben und müsste zahlen
            nele.spiel(ich, sid2, WettArt.MUENZE.id, WettSpiel.mit(an, h), "GN");
            ctx.waitTicks(110);
            pruefen("Betrug: Falsche Behauptungen kosten nichts", TestServer.GEZAHLT.isEmpty() && an(w2, x -> x.stand() == Wette.Stand.GEWONNEN));
            nele.spiel(ich, sid2, WettArt.MUENZE.id, WettSpiel.mit(an, h), "GNB");
            ctx.waitTicks(10);
        }
        ctx.runOnClient(mc -> Wetten.erledigt(w2));

        // Zurückgezogen, und Nele nimmt eine halbe Minute später trotzdem an
        TestServer.GEZAHLT.clear();
        Wette zu = ctx.computeOnClient(mc -> Wetten.herausfordern(WettArt.MUENZE, NELE, 100, 0));
        pruefen("Betrug: Neues Angebot geht raus", zu != null);
        ctx.runOnClient(mc -> {
            Wetten.ablehnen(zu);
            zu.zuUm -= 30_000;
        });
        nele.spiel(ich, zu.sid, zu.art, WettSpiel.mit(zu.verlauf, WettSpiel.geheimnis(zufall, 0)), "");
        ctx.waitTicks(20);
        pruefen("Betrug: Ein zurückgezogenes Angebot lässt sich später nicht mehr annehmen", an(zu, x -> x.stand() == Wette.Stand.ZURUECKGEZOGEN) && hindernis(5) == null);

        // Fertig gewonnen, und Nele behauptet im Voraus, mehrmals bezahlt zu haben
        Wette sieg = runde(WettArt.MUENZE, 60, WettSpiel.GASTGEBER, null);
        nele.spiel(ich, sieg.sid, sieg.art, sieg.verlauf, "BBBBBB");
        ctx.waitTicks(10);
        pruefen("Betrug: „Bezahlt“ zählt nur einmal", an(sieg, x -> x.seine.equals("B")));
        ctx.runOnClient(mc -> Wetten.nichtAngekommen(sieg));
        pruefen("Betrug: „Nicht angekommen“ wirkt danach", an(sieg, Wette::erSchuldet) && hindernis(5) != null);
        ctx.runOnClient(mc -> Wetten.erledigt(sieg));
    }

    /** Wenn das Geld nicht reicht oder nicht ankommt. */
    private void geld() throws Exception {
        TestServer.GEZAHLT.clear();
        TestServer.GELD.set(10);
        Wette v = runde(WettArt.MUENZE, 200, WettSpiel.GAST, null);
        pruefen("Zu wenig Geld: Handy merkt die Absage des Servers", warten(() -> an(v, x -> x.fehlschlag)));
        ctx.waitTicks(130);
        pruefen("Zu wenig Geld: Schuld bleibt, es wird nicht von selbst nochmal versucht (" + v.antwort + ")", an(v, x -> x.ichSchulde() && x.meine.isEmpty()) && TestServer.GEZAHLT.isEmpty());
        pruefen("Zu wenig Geld: Keine neue Wette um Geld: " + hindernis(5), hindernis(5) != null);
        zeigen(() -> new WettSeite(v.sid));
        ctx.waitTicks(10);
        ctx.takeScreenshot("wetten_40_zu_wenig_geld");
        TestServer.GELD.set(1000);
        pruefen("Zu wenig Geld: Später auf Knopfdruck zahlen", ctx.computeOnClient(mc -> Kasse.zahlen(v)) && warten(() -> TestServer.GEZAHLT.contains(NELE + " 200")));
        pruefen("Zu wenig Geld: Nicht zweimal", ctx.computeOnClient(mc -> !Kasse.zahlen(v)));
        warten(() -> "B".equals(ende(v.sid)));
        nele.spiel(ich, v.sid, v.art, v.verlauf, "N");
        pruefen("Nele sagt, es kam nicht an: Schuld ist wieder offen", warten(() -> an(v, Wette::ichSchulde)));
        ctx.waitTicks(130);
        pruefen("Nele sagt, es kam nicht an: Es wird nie von selbst nochmal gezahlt", TestServer.GEZAHLT.size() == 1);
        ctx.takeScreenshot("wetten_41_nicht_angekommen");
        nele.spiel(ich, v.sid, v.art, v.verlauf, "NE");
        pruefen("Nele sagt, es ist erledigt: Weiter geht's", warten(() -> an(v, x -> !x.ichSchulde())) && hindernis(5) == null);
    }

    // ------------------------------------------------------------------ Kleine Helfer

    private void pruefen(String was, boolean ok) {
        pruefen.accept("Spielhalle: " + was, ok);
    }

    private String hindernis(int einsatz) {
        return ctx.computeOnClient(mc -> Wetten.hindernis(NELE, einsatz, null));
    }

    private <T> T an(Wette w, java.util.function.Function<Wette, T> f) {
        return ctx.computeOnClient(mc -> f.apply(w));
    }

    /** Was Nele zuletzt über meine Seite dieser Wette gehört hat. */
    private String ende(String sid) {
        String e = null;
        for (JsonObject o : nele.ein) {
            if ("spiel".equals(o.get("t").getAsString()) && sid.equals(o.get("sid").getAsString())) {
                e = o.has("ende") ? o.get("ende").getAsString() : "";
            }
        }
        return e;
    }

    private static List<Integer> verlauf(JsonObject o) {
        List<Integer> l = new ArrayList<>();
        if (o != null) {
            o.getAsJsonArray("zuege").forEach(e -> l.add(e.getAsInt()));
        }
        return l;
    }

    private void zeigen(java.util.function.Supplier<Seite> s) {
        ctx.runOnClient(mc -> {
            if (!HandyMod.anzeige().offen()) {
                HandyMod.anzeige().umschalten();
            }
            HandyMod.anzeige().home();
            HandyIntegration.oeffnen(s.get());
        });
        ctx.waitTicks(10);
    }

    private boolean warten(BooleanSupplier wahr) {
        long bis = System.currentTimeMillis() + 12_000;
        while (System.currentTimeMillis() < bis) {
            if (wahr.getAsBoolean()) {
                return true;
            }
            ctx.waitTicks(2);
        }
        return wahr.getAsBoolean();
    }
}
