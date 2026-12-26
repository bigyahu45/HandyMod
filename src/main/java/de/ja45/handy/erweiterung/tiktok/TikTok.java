package de.ja45.handy.erweiterung.tiktok;

import de.ja45.handy.erweiterung.HandyErweiterung;
import de.ja45.handy.erweiterung.browser.Browser;
import de.ja45.handy.erweiterung.browser.Ffmpeg;
import de.ja45.handy.erweiterung.browser.TabFlaeche;
import de.ja45.handy.erweiterung.browser.TabGroesse;
import de.ja45.handy.erweiterung.browser.VideoUmwandler;
import de.ja45.handy.erweiterung.webapp.WebAppDaten;
import de.ja45.handy.mod.HandyMod;

/**
 * Die TikTok-App: ein eigener Chromium-Tab mit TikToks Webseite im Handyformat. Angemeldet wird man auf TikToks eigener
 * Seite; die Anmeldung speichert Chromium wie jeder Browser auf dem eigenen PC. Die HandyMod sieht kein Passwort und
 * schickt nichts davon irgendwohin.
 */
public final class TikTok {
    public static final String APP_ID = "tiktok";
    public static final String SYMBOL = "app_tiktok";
    /** So lange bleibt die App im Hintergrund offen (pausiert), danach wird der Tab geschlossen. */
    private static final int BEHALTEN = 10 * 60 * 20;
    private static final int VORRAT = 60 * 20;
    /** Erst nach so vielen Ticks ohne Bild gilt die App als verlassen. Bei Rucklern holt das Spiel bis zu 10 Ticks am Stück nach. */
    private static final int VERLASSEN = 14;
    private static final int MAX_PIXEL = 1920;

    private static Browser.Tab tab;
    private static TikTokTab seite;
    /** Ticks seit dem letzten Zeichnen. */
    private static int ohneBild;
    private static long seit;
    private static boolean sichtbar;
    private static boolean vorratWeg;
    private static final TabGroesse GROESSE = new TabGroesse();

    private TikTok() {
    }

    /** Beim Öffnen der App: alles gleichzeitig vorbereiten, was TikTok braucht (beim ersten Mal wird geladen). */
    static void vorbereiten() {
        if (Browser.verfuegbar()) {
            Browser.stand();
            Ffmpeg.holen();
        }
    }

    /**
     * Der Tab in der gewünschten Größe, oder null, solange Chromium noch startet.
     *
     * @param pixel so viele Bildpunkte breit liegt er auf dem Monitor: Genau so fein zeichnet ihn Chromium dann auch
     */
    static Browser.Tab holen(int breite, int hoehe, double pixel) {
        if (!vorne()) {
            return tab; // Vorschau in der App-Übersicht: nur das letzte Bild, die App gilt nicht als offen
        }
        float skala = TabFlaeche.skala((float) (Math.min(pixel, MAX_PIXEL) / breite));
        ohneBild = 0;
        if (tab != null && tab.abgestuerzt()) {
            HandyErweiterung.LOG.warn("[HandyErweiterung] TikTok-Tab wird neu geöffnet");
            schliessen();
        }
        if (tab == null) {
            tab = Browser.tabErzeugen("about:blank", breite, hoehe);
            if (tab == null) {
                return null;
            }
            Browser.tabGroesse(tab, breite, hoehe, skala);
            GROESSE.gesetzt(breite, hoehe, skala);
            seit = System.currentTimeMillis();
            sichtbar = true;
            vorratWeg = false;
            TikTokTab s = new TikTokTab(tab.browser.getCefBrowser(), WebAppDaten.get().lautTikTok);
            seite = s;
            String url = TikTokTab.basis() + "/foryou?lang=" + Browser.sprache();
            Thread t = new Thread(() -> s.starten(url), "HandyMod-TikTok");
            t.setDaemon(true);
            t.start();
        } else {
            GROESSE.wuenschen(tab, breite, hoehe, skala);
        }
        return tab;
    }

    /** Lautstärke von 0 bis 1, gemerkt wird sie erst mit {@link WebAppDaten#speichern}. */
    static void laut(float v) {
        WebAppDaten.get().lautTikTok = v;
        if (seite != null) {
            seite.laut(v);
        }
    }

    /** Eingestellt und losgelassen: speichern. Erst jetzt merken, wie laut es nach „stumm“ wieder wird, nicht schon jeden Wert beim Ziehen. */
    static void lautFertig() {
        WebAppDaten d = WebAppDaten.get();
        if (d.lautTikTok > 0.05f) {
            d.lautTikTokVorher = d.lautTikTok;
        }
        WebAppDaten.speichern();
    }

    /** Stumm schalten, und beim zweiten Mal wieder so laut wie vorher. */
    static void stummUmschalten() {
        WebAppDaten d = WebAppDaten.get();
        boolean still = d.lautTikTok <= 0 || seite != null && seite.zustand().stumm();
        laut(!still ? 0 : d.lautTikTok > 0 ? d.lautTikTok : d.lautTikTokVorher);
        lautFertig();
    }

    static Browser.Tab tab() {
        return tab;
    }

    static TikTokTab seite() {
        return seite;
    }

    /** Wie lange der Tab schon offen ist (für „lädt noch“). */
    static long offenSeit() {
        return tab == null ? 0 : System.currentTimeMillis() - seit;
    }

    static void neuLaden() {
        schliessen();
    }

    /** Läuft gerade ein Video mit Ton? */
    public static boolean hoerbar() {
        return tab != null && sichtbar && seite.zustand().ton();
    }

    /** Läuft jeden Tick: pausiert, sobald man die App verlässt oder das Handy einsteckt. */
    public static void tick() {
        if (tab == null) {
            return;
        }
        // Andere App, App-Übersicht oder Handy weg: sofort still. Sonst (Handy noch da, aber lange nicht gezeichnet) erst nach einer Weile.
        boolean da = ++ohneBild < VERLASSEN && vorne();
        if (da != sichtbar) {
            sichtbar = da;
            seite.pause(!da);
            tab.browser.getCefBrowser().setWindowVisibility(da);
            tab.browser.getCefBrowser().setWindowlessFrameRate(da ? 30 : 1); // unsichtbar zeichnet Chromium sonst einfach weiter
            vorratWeg = false;
        }
        if (!da && !vorratWeg && ohneBild > VORRAT) {
            vorratWeg = true;
            VideoUmwandler.vorratVerwerfen(false);
        }
        if (ohneBild > BEHALTEN) {
            schliessen();
        }
    }

    private static boolean vorne() {
        var a = HandyMod.anzeige();
        return a != null && a.offen() && a.aktuelle() instanceof TikTokSeite;
    }

    /** Tab schließen, auch wenn die App in der App-Übersicht weggewischt wird. */
    public static void schliessen() {
        if (tab != null) {
            seite.beenden();
            Browser.tabSchliessen(tab);
            tab = null;
            seite = null;
            VideoUmwandler.vorratVerwerfen(true);
        }
    }
}
