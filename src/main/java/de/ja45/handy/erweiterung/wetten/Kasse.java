package de.ja45.handy.erweiterung.wetten;

import de.ja45.handy.erweiterung.HandyErweiterung;
import de.ja45.handy.erweiterung.messenger.Relay;
import de.ja45.handy.erweiterung.networking.MinecraftTransport;
import de.ja45.handy.mod.Fassung;
import java.util.List;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

/**
 * Zahlt verlorene Wetten von selbst, mit dem Bezahlbefehl des Servers. Gezahlt wird nur, was dieser Spieler selbst zugesagt hat und was
 * sein eigenes Handy als verloren ausgerechnet hat, nie auf Zuruf des anderen. Vor dem Abschicken steht die Zahlung schon in der Datei:
 * Stürzt das Spiel genau dann ab, wird lieber einmal zu wenig gezahlt als doppelt.
 */
public final class Kasse {
    /** Nach dem Ergebnis kurz warten, damit man erst sieht, was herauskam. */
    private static final long ERST_ZEIGEN_MS = 4500;
    /** So lange wird auf eine Absage des Servers gewartet. */
    private static final long ANTWORT_MS = 4000;

    private static Wette laeuft;
    private static long laeuftSeit;

    private Kasse() {
    }

    static void registrieren() {
        ClientReceiveMessageEvents.GAME.register((text, leiste) -> {
            if (!leiste) {
                nachricht(text.getString());
            }
        });
    }

    public static String vorlage() {
        return Wetten.daten().befehle.getOrDefault(Relay.welt(), Bezahlbefehl.STANDARD);
    }

    public static void vorlage(String v) {
        if (v == null || v.isBlank() || v.strip().equals(Bezahlbefehl.STANDARD)) {
            Wetten.daten().befehle.remove(Relay.welt());
        } else {
            Wetten.daten().befehle.put(Relay.welt(), v.strip());
        }
        Wetten.speichern();
    }

    /** Kennt der Server den Bezahlbefehl? Er schickt jedem Spieler die Liste der Befehle, die der benutzen darf. */
    public static boolean befehlBekannt() {
        var c = Minecraft.getInstance().getConnection();
        return c != null && Bezahlbefehl.fehler(vorlage()) == null && Fassung.befehlBekannt(c, Bezahlbefehl.wort(vorlage()));
    }

    /** Vertraut wird immer nur diesem einen Befehl auf diesem Server, nicht einem später vertippten. */
    private static String vertrauen() {
        return Relay.welt() + " /" + Bezahlbefehl.wort(vorlage());
    }

    public static boolean vertraut() {
        return Bezahlbefehl.fehler(vorlage()) == null && Wetten.daten().vertraut.contains(vertrauen());
    }

    public static void vertraut(boolean an) {
        List<String> l = Wetten.daten().vertraut;
        l.remove(vertrauen());
        if (an) {
            l.add(vertrauen());
        }
        Wetten.speichern();
    }

    /** Warum hier gerade nicht um Geld gespielt werden kann, oder null. */
    public static String hindernis(String mit) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) {
            return "Um Geld geht nur auf einem Server.";
        }
        if (Bezahlbefehl.fehler(vorlage()) != null) {
            return "Der Bezahlbefehl stimmt nicht: " + Bezahlbefehl.fehler(vorlage());
        }
        if (!befehlBekannt() && !vertraut()) {
            return "Dieser Server kennt /" + Bezahlbefehl.wort(vorlage()) + " nicht. Stell in der Kasse den richtigen Befehl ein.";
        }
        if (MinecraftTransport.info(mit) == null) {
            return mit + " ist nicht auf diesem Server.";
        }
        return null;
    }

    /** Warum diese Schuld gerade nicht bezahlt werden kann, oder null. */
    static String hindernis(Wette w) {
        if (Minecraft.getInstance().getConnection() != null && !w.welt.equals(Relay.welt())) {
            return "Zahlen geht nur auf dem Server, auf dem ihr gewettet habt: " + w.welt;
        }
        return hindernis(w.mit);
    }

    static void tick(long jetzt) {
        if (laeuft != null) {
            if (jetzt - laeuftSeit > ANTWORT_MS) {
                bezahlt(); // keine Absage
            }
            return; // immer nur eine Zahlung, sonst ist nicht klar, zu welcher die Antwort gehört
        }
        for (Wette w : Wetten.daten().wetten.values()) {
            if (w.ichSchulde() && !w.fehlschlag && Wette.zahl(w.meine, 'B') == 0 && jetzt - w.fertigUm > ERST_ZEIGEN_MS && hindernis(w) == null) {
                zahlen(w);
                return;
            }
        }
    }

    /** Der Server hat die Zahlung nicht abgelehnt: dem anderen Bescheid geben. */
    private static void bezahlt() {
        Wette w = laeuft;
        laeuft = null;
        w.zahlt = false;
        Wetten.speichern();
        Wetten.senden(w);
    }

    /** Einmal bezahlen. Von selbst passiert das nur beim ersten Mal, danach nur noch auf Knopfdruck. */
    static boolean zahlen(Wette w) {
        if (laeuft != null || !w.ichSchulde() || Wette.zahl(w.meine, 'B') >= 5 || hindernis(w) != null) {
            return false;
        }
        PlayerInfo wer = MinecraftTransport.info(w.mit);
        String befehl = Bezahlbefehl.bauen(vorlage(), wer.getProfile().name(), w.einsatz());
        if (befehl == null) {
            return false;
        }
        String vorher = w.meine;
        w.meine += "B";
        w.fehlschlag = false;
        w.antwort = null;
        w.gezahltUm = System.currentTimeMillis();
        w.zeit = w.gezahltUm;
        if (!Wetten.speichern()) { // lässt sich nicht merken: dann lieber gar nicht zahlen
            w.meine = vorher;
            w.fehlschlag = true;
            w.antwort = "wetten.json lässt sich nicht speichern";
            return false;
        }
        laeuft = w;
        w.zahlt = true;
        laeuftSeit = w.gezahltUm;
        HandyErweiterung.LOG.info("[HandyErweiterung] Wette verloren, zahle: /{}", befehl);
        Minecraft.getInstance().getConnection().sendCommand(befehl);
        return true;
    }

    private static void nachricht(String text) {
        Wette w = laeuft;
        var c = Minecraft.getInstance().getConnection();
        if (w == null || c == null) {
            return;
        }
        List<String> spieler = c.getOnlinePlayers().stream().map(p -> p.getProfile().name()).toList();
        if (Bezahlbefehl.bestaetigt(text, spieler, w.mit, w.einsatz())) {
            w.antwort = text.replaceAll("§.", "").strip(); // z. B. „Du hast 100 $ an Alex gezahlt“, danach zählt keine Absage mehr
            bezahlt();
        } else if (Bezahlbefehl.abgelehnt(text, spieler, w.mit)) {
            laeuft = null;
            w.zahlt = false;
            w.meine = w.meine.substring(0, w.meine.length() - 1);
            w.fehlschlag = true;
            w.antwort = text.replaceAll("§.", "").strip();
            Wetten.speichern();
            Wetten.melden(w, "Das Bezahlen ging nicht: " + w.antwort);
        }
    }

    static boolean zahltGerade(Wette w) {
        return laeuft == w;
    }
}
