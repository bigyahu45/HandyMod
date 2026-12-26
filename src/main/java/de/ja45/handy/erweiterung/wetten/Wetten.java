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
    public static final long ANGEBOT_MS = 10 * 60_000;
    public static final long ZUG_MS = 10 * 60_000;
    /** Kreuzen sich Annahme und Zurückziehen unterwegs, gilt die Annahme. */
    private static final long GEKREUZT_MS = 60_000;
    private static final long BEHALTEN_MS = 14L * 24 * 3_600_000;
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
        for (Wette w : daten.wetten.values()) {
            if (!w.mit.equalsIgnoreCase(mit) || w.sid.equals(ausser) || w.einsatz() <= 0) {
                continue;
            }
            if (w.ichSchulde()) {
                return "Du schuldest " + mit + " noch " + Bezahlbefehl.betrag(w.einsatz()) + " aus der letzten Wette.";
            }
            if (w.erSchuldet()) {
                return mit + " schuldet dir noch " + Bezahlbefehl.betrag(w.einsatz()) + " aus der letzten Wette.";
            }
            Wette.Stand s = w.stand();
            if (s == Wette.Stand.LAEUFT || s == Wette.Stand.WARTET || s == Wette.Stand.ANGEBOT && w.gastgeber) {
                return "Mit " + mit + " läuft schon eine Wette um Geld.";
            }
        }
        return Kasse.hindernis(mit);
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
        if (w.stand() == Wette.Stand.GEWONNEN && w.einsatz() > 0 && !w.erSchuldet() && !Wette.hat(w.meine, 'E') && Wette.zahl(w.meine, 'N') < 5) {
            merken(w, 'N');
        }
    }

    /** Der Gewinner verzichtet oder hat das Geld anders bekommen. */
    public static void erledigt(Wette w) {
        if (w.erSchuldet()) {
            merken(w, 'E');
        }
    }

    /** Hat der andere nach der Annahme nie aufgedeckt? Dann darf man die Wette wegwerfen. */
    public static boolean haengt(Wette w) {
        return w.stand() == Wette.Stand.WARTET && System.currentTimeMillis() - w.zeit > 2 * 60_000;
    }

    public static void verwerfen(Wette w) {
        if (haengt(w)) {
            daten.wetten.remove(w.sid);
            speichern();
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
        boolean neu = false;
        if (verlauf.size() > w.verlauf.size()) {
            if (!WettSpiel.darfFolgen(art, sid, w.gastgeber ? w.ich : w.mit, w.gastgeber ? w.mit : w.ich, w.verlauf, verlauf,
                    WettSpiel.GASTGEBER + WettSpiel.GAST - w.ichBin())) {
                return; // falscher Zug, geänderte Vergangenheit oder ein anderes Geheimnis als versprochen
            }
            if (!annahmeGilt(w, vorher)) {
                senden(w);
                return;
            }
            w.verlauf = verlauf;
            w.zugSeit = System.currentTimeMillis();
            w.erinnert = false;
            neu = true;
        } else if (verlauf.size() < w.verlauf.size() && w.verlauf.subList(0, verlauf.size()).equals(verlauf)) {
            senden(w); // dem anderen fehlt mein letzter Schritt
        }
        if (ende.length() > w.seine.length() && ende.startsWith(w.seine) && !(nurAngebot(ende) && w.stand() != Wette.Stand.ANGEBOT)) {
            w.seine = ende;
            neu = true;
        }
        if (!neu) {
            return;
        }
        w.zeit = System.currentTimeMillis();
        nachSchritt(w);
        if (w.stand() == Wette.Stand.WARTET && w.gastgeber && w.geheim != null) {
            weiter(w, WettSpiel.mit(w.verlauf, w.geheim)); // angenommen: sofort aufdecken
            w.zugSeit = System.currentTimeMillis();
        }
        speichern();
        sagen(w, vorher);
    }

    /** Zurückziehen und Ablaufen zählen nicht mehr, wenn der andere schon angenommen hatte. Sonst könnte man sich vor dem Verlieren drücken. */
    private static boolean nurAngebot(String ende) {
        return ende.chars().allMatch(c -> c == 'L' || c == 'X');
    }

    /** Kommt eine Annahme, nachdem ich zurückgezogen habe? Gleichzeitig zählt sie noch, viel später nicht mehr. */
    private static boolean annahmeGilt(Wette w, Wette.Stand vorher) {
        if (!w.gastgeber || vorher == Wette.Stand.ANGEBOT || w.spiel().phase() != WettSpiel.Phase.ANGEBOT) {
            return true;
        }
        if (Wette.hat(w.seine, 'L') || w.meine.isEmpty() || System.currentTimeMillis() - w.zeit > GEKREUZT_MS) {
            return false;
        }
        w.meine = "";
        return true;
    }

    private static void angebot(String sid, String von, WettArt art, List<Integer> verlauf, String ende) {
        WettSpiel s = WettSpiel.aus(art, sid, von, Relay.ich(), verlauf);
        if (s == null || s.phase() != WettSpiel.Phase.ANGEBOT || !ende.isEmpty() || Relay.freund(von) == null
                || daten.wetten.values().stream().filter(x -> x.mit.equalsIgnoreCase(von) && !x.gastgeber && x.stand() == Wette.Stand.ANGEBOT).count() >= 3) {
            return;
        }
        Wette w = neu(sid, art, von, false);
        w.verlauf = verlauf;
        daten.wetten.put(sid, w);
        speichern();
        melden(w, "fordert dich heraus" + (w.einsatz() > 0 ? ": Einsatz " + Bezahlbefehl.betrag(w.einsatz()) : ", nur zum Spaß"));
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
                case VERLOREN -> melden(w, "Du hast verloren" + (w.einsatz() > 0 ? ": -" + Bezahlbefehl.betrag(w.einsatz()) : "."));
                case UNENTSCHIEDEN -> melden(w, "Unentschieden" + (w.einsatz() > 0 ? ", keiner zahlt." : "."));
                default -> {
                }
            }
        } else if (s == Wette.Stand.LAEUFT) {
            melden(w, "Du bist dran.");
        } else if (s == Wette.Stand.VERLOREN && w.ichSchulde() && Wette.hat(w.seine, 'N')) {
            melden(w, "Das Geld kam nicht an.");
        } else if (s == Wette.Stand.GEWONNEN && w.einsatz() > 0 && !w.erSchuldet() && w.seine.endsWith("B")) {
            melden(w, "hat " + Bezahlbefehl.betrag(w.einsatz()) + " gezahlt.");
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
        daten.wetten.values().removeIf(w -> verbundenSeit - w.zeit > BEHALTEN_MS && !w.ichSchulde() && !w.erSchuldet());
        int n = 0;
        for (Wette w : alle()) {
            boolean ich = w.spiel() != null && w.spiel().amZug() != w.ichBin();
            if (verbundenSeit - w.zeit < 3L * 24 * 3_600_000 && (ich || !w.meine.isEmpty()) && n++ < 15) {
                senden(w);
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
            if (s == Wette.Stand.ANGEBOT && jetzt - w.erstellt > ANGEBOT_MS) {
                merken(w, 'X');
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
            return "Angebot nicht mehr da";
        }
        String um = w.einsatz() > 0 ? " um " + Bezahlbefehl.betrag(w.einsatz()) : "";
        return switch (w.stand()) {
            case ANGEBOT -> w.gastgeber ? "Warte auf " + w.mit + um : "Annehmen?" + um;
            case ABGELEHNT -> w.gastgeber ? w.mit + " hat abgelehnt" : "Abgelehnt";
            case ZURUECKGEZOGEN -> "Zurückgezogen";
            case ABGELAUFEN -> "Abgelaufen";
            case WARTET -> "Es wird ausgelost";
            case LAEUFT -> w.ichBinDran() ? "Du bist dran" : w.mit + " ist dran";
            case GEWONNEN -> w.einsatz() > 0 ? "Gewonnen +" + Bezahlbefehl.betrag(w.einsatz()) : "Gewonnen";
            case VERLOREN -> w.einsatz() > 0 ? "Verloren -" + Bezahlbefehl.betrag(w.einsatz()) : "Verloren";
            case UNENTSCHIEDEN -> "Unentschieden";
        };
    }
}
