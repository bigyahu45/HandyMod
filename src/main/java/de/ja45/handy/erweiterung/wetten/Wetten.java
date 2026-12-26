package de.ja45.handy.erweiterung.wetten;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.messenger.Freund;
import de.ja45.handy.erweiterung.messenger.Relay;
import de.ja45.handy.erweiterung.mitteilungen.Mitteilungen;
import de.ja45.handy.erweiterung.storage.JsonDatei;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Die Spielhalle: Wetten gegen Freunde. Verschickt wird über den Messenger immer der ganze Verlauf, geht etwas verloren, holt es der
 * nächste Stand nach. Was der andere schickt, rechnet {@link WettSpiel} nach. Bezahlt wird in {@link Kasse}.
 */
public final class Wetten {
    public static final String APP_ID = "spielhalle";
    public static final long ZUG_MS = 10 * 60_000;
    /** So lange über seine Zeit hinaus darf der andere brauchen, bevor eine neue Wette möglich ist. */
    private static final long VERSCHOLLEN_MS = 30 * 60_000;
    private static final long BEHALTEN_MS = 14L * 24 * 3_600_000;
    /** Angebote, aus denen nichts wurde, sind nach einem Tag uninteressant. */
    private static final long ANGEBOT_BEHALTEN_MS = 24 * 3_600_000;
    private static final int MAX_ALTE_ANGEBOTE = 40;
    private static final SecureRandom ZUFALL = new SecureRandom();

    private static JsonDatei<WettDaten> datei;
    private static WettDaten daten = new WettDaten();
    private static int takt;
    private static long verbundenSeit;

    private Wetten() {
    }

    public static void initialisieren(Path ordner) {
        datei = new JsonDatei<>(ordner.resolve("wetten.json"), WettDaten.class, WettDaten::new);
        daten = datei.laden().pruefen();
        Kasse.registrieren();
    }

    public static WettDaten daten() {
        return daten;
    }

    static boolean speichern() {
        return datei != null && datei.speichern(daten);
    }

    public static Wette wette(String sid) {
        return sid == null ? null : daten.wetten.get(sid);
    }

    /** Neueste zuerst. */
    public static List<Wette> alle() {
        List<Wette> l = new ArrayList<>(daten.wetten.values());
        l.sort(Comparator.comparingLong((Wette w) -> w.zeit).reversed());
        return l;
    }

    // ------------------------------------------------------------------ Eigene Schritte

    /** Warum gegen diesen Freund gerade nicht um diesen Einsatz gespielt werden kann, oder null. */
    public static String hindernis(String mit, int einsatz, String ausser) {
        if (!Relay.angemeldet()) {
            return "Keine Verbindung zum Messenger.";
        }
        if (!Relay.serverNeu()) {
            return "Der Messenger-Server ist dafür zu alt.";
        }
        Freund f = Relay.freund(mit);
        if (f == null) {
            return mit + " ist nicht in deiner Freundesliste.";
        }
        if (!f.online()) {
            return mit + " ist gerade nicht online.";
        }
        if (einsatz <= 0) {
            return null;
        }
        Wette w = geldwette(mit, ausser);
        if (w != null) {
            return w.ichSchulde() ? "Du schuldest " + mit + " noch " + Bezahlbefehl.betrag(w.einsatz()) + " aus der letzten Wette."
                    : w.erSchuldet() ? mit + " schuldet dir noch " + Bezahlbefehl.betrag(w.einsatz()) + " aus der letzten Wette."
                    : "Mit " + mit + " läuft schon eine Wette um Geld.";
        }
        return Kasse.hindernis(mit);
    }

    /** Eine Geldwette mit diesem Freund, die erst zu Ende gehen muss, oder null. */
    private static Wette geldwette(String mit, String ausser) {
        for (Wette w : daten.wetten.values()) {
            if (!w.mit.equalsIgnoreCase(mit) || w.sid.equals(ausser) || w.einsatz() <= 0) {
                continue;
            }
            Wette.Stand s = w.stand();
            if (w.ichSchulde() || w.erSchuldet() || s == Wette.Stand.WARTET || s == Wette.Stand.ANGEBOT && w.gastgeber || s == Wette.Stand.LAEUFT && !verschollen(w)) {
                return w;
            }
        }
        return null;
    }

    /** Ist der andere am Zug und meldet sich nicht mehr? Sein Handy erklärt ihn für besiegt, sobald es wieder da ist. */
    public static boolean verschollen(Wette w) {
        return w.stand() == Wette.Stand.LAEUFT && !w.ichBinDran() && System.currentTimeMillis() - w.zeit > ZUG_MS + VERSCHOLLEN_MS;
    }

    /** Wie viele Wetten hat dieser Freund nicht zu Ende gebracht? Wer ein schlechtes Los einfach nicht aufdeckt, fällt so auf. */
    public static int geplatzt(String mit) {
        return mit == null ? 0 : (int) daten.wetten.values().stream()
                .filter(w -> w.mit.equalsIgnoreCase(mit) && (w.stand() == Wette.Stand.GEPLATZT && !w.gastgeber || verschollen(w))).count();
    }

    /** Einen Freund herausfordern. {@code wahl} zählt nur bei Schere, Stein, Papier. */
    public static Wette herausfordern(WettArt art, String mit, int einsatz, int wahl) {
        Freund f = Relay.freund(mit);
        if (f == null || einsatz < 0 || einsatz > WettSpiel.MAX_EINSATZ || hindernis(mit, einsatz, null) != null) {
            return null;
        }
        Wette w = neu(UUID.randomUUID().toString().replace("-", "").substring(0, 16), art, f.name(), true);
        w.geheim = WettSpiel.geheimnis(ZUFALL, wahl);
        w.verlauf = WettSpiel.angebot(art, w.sid, einsatz, w.ich, w.mit, w.geheim);
        daten.wetten.put(w.sid, w);
        daten.einsatz = einsatz;
        speichern();
        Relay.spielEinladen(w.mit, w.sid, art.id, art.name + (einsatz > 0 ? " um " + Bezahlbefehl.betrag(einsatz) : ""));
        senden(w);
        return w;
    }

    private static Wette neu(String sid, WettArt art, String mit, boolean gastgeber) {
        Wette w = new Wette();
        w.sid = sid;
        w.art = art.id;
        w.mit = mit;
        w.ich = Relay.ich();
        w.gastgeber = gastgeber;
        w.welt = Relay.welt();
        w.erstellt = System.currentTimeMillis();
        w.zeit = w.erstellt;
        w.zugSeit = w.erstellt;
        return w;
    }

    /** Ein Angebot annehmen. Ab hier gilt die Wette. */
    public static boolean annehmen(Wette w, int wahl) {
        if (w.gastgeber || w.stand() != Wette.Stand.ANGEBOT || hindernis(w.mit, w.einsatz(), w.sid) != null) {
            return false;
        }
        w.welt = Relay.welt();
        weiter(w, WettSpiel.mit(w.verlauf, WettSpiel.geheimnis(ZUFALL, wahl)));
        return true;
    }

    /** Ein Angebot ablehnen oder das eigene zurückziehen. */
    public static void ablehnen(Wette w) {
        if (w.stand() == Wette.Stand.ANGEBOT) {
            merken(w, 'L');
        }
    }

    public static boolean ziehen(Wette w, int zug) {
        if (w.stand() != Wette.Stand.LAEUFT || !w.ichBinDran() || w.spiel().brett().ziel(zug) < 0) {
            return false;
        }
        weiter(w, WettSpiel.mit(w.verlauf, zug));
        return true;
    }

    public static void aufgeben(Wette w) {
        if (w.stand() == Wette.Stand.LAEUFT) {
            merken(w, 'G');
        }
    }

    /** Der Gewinner sagt: Das Geld ist nicht da. */
    public static void nichtAngekommen(Wette w) {
        if (w.stand() == Wette.Stand.GEWONNEN && w.einsatz() > 0 && !w.erSchuldet() && !Wette.hat(w.meine, 'E') && Wette.zahl(w.meine, 'N') < Wette.MAX_MELDUNGEN) {
            merken(w, 'N');
        }
    }

    /** Der Gewinner verzichtet oder hat das Geld anders bekommen. */
    public static void erledigt(Wette w) {
        if (w.erSchuldet()) {
            merken(w, 'E');
        }
    }

    /** Hat der andere nach der Annahme nie aufgedeckt? Dann darf man die Wette auflösen. */
    public static boolean haengt(Wette w) {
        long jetzt = System.currentTimeMillis();
        return w.stand() == Wette.Stand.WARTET && !w.gastgeber && jetzt - w.zeit > 2 * 60_000 && Relay.angemeldet() && jetzt - verbundenSeit > 30_000;
    }

    /** Auflösen, keiner zahlt. Sie bleibt im Verlauf stehen und zählt bei {@link #geplatzt}. */
    public static void aufloesen(Wette w) {
        if (haengt(w)) {
            merken(w, 'X');
        }
    }

    private static void weiter(Wette w, List<Integer> verlauf) {
        w.verlauf = verlauf;
        w.zeit = System.currentTimeMillis();
        nachSchritt(w);
        speichern();
        senden(w);
    }

    private static void merken(Wette w, char was) {
        w.meine += was;
        w.zeit = System.currentTimeMillis();
        if (was == 'L' || was == 'X') {
            w.zuUm = w.zeit;
        }
        nachSchritt(w);
        speichern();
        senden(w);
    }

    private static void nachSchritt(Wette w) {
        if (w.fertig() && w.fertigUm == 0) {
            w.fertigUm = System.currentTimeMillis();
            w.geheim = null;
        }
    }

    static void senden(Wette w) {
        // Solange der Server die Zahlung noch ablehnen kann, gilt sie für den anderen nicht
        String m = Kasse.zahltGerade(w) ? w.meine.substring(0, w.meine.length() - 1) : w.meine;
        Relay.spielstandSenden(w.mit, w.sid, w.art, w.verlauf, m);
    }

    // ------------------------------------------------------------------ Vom anderen

    /** Neuer Stand vom Messenger. Der Absender ist vom Server geprüft. */
    public static void empfangen(JsonObject o) {
        String sid = text(o, "sid");
        String von = text(o, "von");
        WettArt art = WettArt.von(text(o, "art"));
        String ende = text(o, "ende") == null ? "" : text(o, "ende").replaceAll("[^LXGTBNE]", "");
        JsonArray z = o.getAsJsonArray("zuege");
        if (sid == null || von == null || art == null || z == null) {
            return;
        }
        List<Integer> verlauf = new ArrayList<>();
        for (JsonElement e : z) {
            verlauf.add(e.getAsInt());
        }
        Wette w = wette(sid);
        if (w == null) {
            angebot(sid, von, art, verlauf, ende);
            return;
        }
        if (!w.mit.equalsIgnoreCase(von) || !w.art.equals(art.id)) {
            return; // nicht der Gegner dieser Wette
        }
        Wette.Stand vorher = w.stand();
        Wette.Folge f = w.empfangen(verlauf, ende, geldwette(w.mit, w.sid) != null, System.currentTimeMillis());
        if (f.neu()) {
            w.zeit = System.currentTimeMillis();
            nachSchritt(w);
            speichern();
        }
        if (!aufdecken(w) && f.antworten()) {
            senden(w);
        }
        if (f.neu()) {
            sagen(w, vorher);
        }
    }

    /** Der Gast hat angenommen: Das eigene Geheimnis sofort zeigen. */
    private static boolean aufdecken(Wette w) {
        if (w.stand() != Wette.Stand.WARTET || !w.gastgeber || w.geheim == null) {
            return false;
        }
        w.zugSeit = System.currentTimeMillis();
        weiter(w, WettSpiel.mit(w.verlauf, w.geheim));
        return true;
    }

    private static void angebot(String sid, String von, WettArt art, List<Integer> verlauf, String ende) {
        WettSpiel s = WettSpiel.aus(art, sid, von, Relay.ich(), verlauf);
        long vorEinerMinute = System.currentTimeMillis() - 60_000;
        if (s == null || s.phase() != WettSpiel.Phase.ANGEBOT || !ende.isEmpty() || Relay.freund(von) == null
                || daten.wetten.values().stream().filter(x -> x.mit.equalsIgnoreCase(von) && !x.gastgeber
                        && (x.stand() == Wette.Stand.ANGEBOT || x.erstellt > vorEinerMinute)).count() >= 3) {
            return; // höchstens drei auf einmal, sonst ließe sich das Handy mit Mitteilungen fluten
        }
        aufraeumen();
        Wette w = neu(sid, art, von, false);
        w.verlauf = verlauf;
        daten.wetten.put(sid, w);
        speichern();
        melden(w, w.einsatz() > 0 ? "Um " + Bezahlbefehl.betrag(w.einsatz()) + " spielen?" : "Spielen? Nur zum Spaß");
    }

    private static String text(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || !e.isJsonPrimitive() ? null : e.getAsString();
    }

    private static void sagen(Wette w, Wette.Stand vorher) {
        Wette.Stand s = w.stand();
        if (s != vorher) {
            switch (s) {
                case ABGELEHNT -> melden(w, "hat abgelehnt.");
                case ZURUECKGEZOGEN, ABGELAUFEN -> melden(w, "Das Angebot gilt nicht mehr.");
                case LAEUFT -> melden(w, w.ichBinDran() ? "Es geht los, du fängst an." : "Es geht los.");
                case GEWONNEN -> melden(w, "Du hast gewonnen" + (w.einsatz() > 0 ? ": +" + Bezahlbefehl.betrag(w.einsatz()) : "!"));
                case GEPLATZT -> melden(w, w.gastgeber ? "Die Wette ist aufgelöst." : "Das war zu spät, das Angebot galt nicht mehr.");
                case VERLOREN -> melden(w, "Du hast verloren" + (w.einsatz() > 0 ? ": −" + Bezahlbefehl.betrag(w.einsatz()) : "."));
                case UNENTSCHIEDEN -> melden(w, "Unentschieden" + (w.einsatz() > 0 ? ", keiner zahlt." : "."));
                default -> {
                }
            }
        } else if (s == Wette.Stand.LAEUFT) {
            melden(w, "Du bist dran.");
        } else if (s == Wette.Stand.VERLOREN && w.ichSchulde() && Wette.hat(w.seine, 'N')) {
            melden(w, "Das Geld kam nicht an.");
        } else if (s == Wette.Stand.GEWONNEN && w.einsatz() > 0 && !w.erSchuldet() && w.seine.endsWith("B")) {
            melden(w, Bezahlbefehl.betrag(w.einsatz()) + " gezahlt? Schau nach.");
        }
    }

    static void melden(Wette w, String text) {
        if (!WettSeite.offen(w.sid)) {
            Mitteilungen.hinzufuegen("Spielhalle", "app_spielhalle", w.mit + " · " + w.wettArt().name, text,
                    () -> HandyIntegration.oeffnen(new WettSeite(w.sid)));
        }
    }

    // ------------------------------------------------------------------ Uhr

    /** Nach dem Anmelden: Was der andere vielleicht nicht bekommen hat, nochmal schicken. */
    public static void verbunden() {
        verbundenSeit = System.currentTimeMillis();
        aufraeumen();
        int n = 0;
        for (Wette w : alle()) {
            boolean ich = w.spiel() != null && w.spiel().amZug() != w.ichBin();
            if (verbundenSeit - w.zeit < 3L * 24 * 3_600_000 && (ich || !w.meine.isEmpty()) && n++ < 15) {
                senden(w);
            }
        }
    }

    private static void aufraeumen() {
        long jetzt = System.currentTimeMillis();
        daten.wetten.values().removeIf(w -> jetzt - w.zeit > BEHALTEN_MS && !w.ichSchulde() && !w.erSchuldet());
        List<Wette> alt = alle().stream().filter(w -> !w.offen() && !w.fertig() && w.stand() != Wette.Stand.GEPLATZT).toList();
        for (int i = 0; i < alt.size(); i++) {
            if (i >= MAX_ALTE_ANGEBOTE || jetzt - alt.get(i).zeit > ANGEBOT_BEHALTEN_MS) {
                daten.wetten.remove(alt.get(i).sid);
            }
        }
    }

    public static void tick() {
        if (++takt % 10 != 0) {
            return;
        }
        long jetzt = System.currentTimeMillis();
        Kasse.tick(jetzt);
        // Erst wenn alles angekommen ist, was während einer Pause passiert ist, wird nach der Uhr entschieden
        if (!Relay.angemeldet() || jetzt - verbundenSeit < 20_000) {
            return;
        }
        for (Wette w : List.copyOf(daten.wetten.values())) {
            Wette.Stand s = w.stand();
            if (s == Wette.Stand.ANGEBOT && jetzt - w.erstellt > Wette.ANGEBOT_MS) {
                merken(w, 'X');
            } else if (s == Wette.Stand.WARTET) {
                aufdecken(w); // falls das Spiel genau dazwischen beendet wurde
            } else if (s == Wette.Stand.LAEUFT && w.ichBinDran()) {
                long rest = ZUG_MS - (jetzt - w.zugSeit);
                if (rest <= 0) {
                    merken(w, 'T');
                    melden(w, "Deine Zeit ist um, du hast verloren.");
                } else if (rest < 2 * 60_000 && !w.erinnert) {
                    w.erinnert = true;
                    speichern();
                    melden(w, "Noch 2 Minuten für deinen Zug.");
                }
            }
        }
    }

    /** Kurzer Stand für Listen und die Einladung im Chat. */
    public static String stand(Wette w) {
        if (w == null) {
            return "Nicht mehr da";
        }
        String um = w.einsatz() > 0 ? " um " + Bezahlbefehl.betrag(w.einsatz()) : "";
        return switch (w.stand()) {
            case ANGEBOT -> w.gastgeber ? "Warte auf " + w.mit + um : "Annehmen" + um + "?";
            case ABGELEHNT -> w.gastgeber ? w.mit + " hat abgelehnt" : "Abgelehnt";
            case ZURUECKGEZOGEN -> "Zurückgezogen";
            case ABGELAUFEN -> "Abgelaufen";
            case WARTET -> "Es wird ausgelost";
            case GEPLATZT -> "Geplatzt, keiner zahlt";
            case LAEUFT -> verschollen(w) ? w.mit + " spielt nicht weiter" : w.ichBinDran() ? "Du bist dran" : w.mit + " ist dran";
            case GEWONNEN -> w.einsatz() > 0 ? "Gewonnen +" + Bezahlbefehl.betrag(w.einsatz()) : "Gewonnen";
            case VERLOREN -> w.einsatz() > 0 ? "Verloren −" + Bezahlbefehl.betrag(w.einsatz()) : "Verloren";
            case UNENTSCHIEDEN -> "Unentschieden";
        };
    }
}
