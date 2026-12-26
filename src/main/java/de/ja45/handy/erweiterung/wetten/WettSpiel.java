package de.ja45.handy.erweiterung.wetten;

import de.ja45.handy.erweiterung.messenger.spiel.BrettSpiel;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;

/**
 * Regeln einer Wette zwischen zwei Handys (ohne Minecraft). Es gibt keinen Schiedsrichter, deshalb prüft jedes Handy selbst jeden
 * Schritt des anderen. Der ganze Verlauf ist eine Liste von Zahlen, die nur länger werden darf:
 *
 * <pre>
 * Angebot     Version, Einsatz, 8 Zahlen Siegel     vom Gastgeber: SHA-256 über sein Geheimnis, das Spiel, den Einsatz und beide Namen
 * Annahme     4 Zahlen Geheimnis des Gastes         der Gast kennt nur das Siegel, nicht das Geheimnis dahinter
 * Aufdecken   4 Zahlen Geheimnis des Gastgebers     muss zum Siegel passen
 * Züge        nur bei Brettspielen
 * </pre>
 *
 * Gelost wird aus beiden Geheimnissen zusammen. Der Gastgeber hat sich mit dem Siegel festgelegt, bevor er das des Gastes sieht, und der
 * Gast legt sich fest, bevor er das des Gastgebers sieht. So kann keiner das Ergebnis lenken, und beide rechnen dasselbe aus.
 */
public final class WettSpiel {
    public static final int VERSION = 1;
    public static final int MAX_EINSATZ = 1_000_000_000;
    static final int KOPF = 10;
    static final int GEHEIM = 4;
    static final int ANGENOMMEN = KOPF + GEHEIM;
    static final int AUFGEDECKT = ANGENOMMEN + GEHEIM;

    public enum Phase { ANGEBOT, ANGENOMMEN, LAEUFT, FERTIG }

    public static final int GASTGEBER = 1;
    public static final int GAST = 2;
    public static final int UNENTSCHIEDEN = 3;

    private final WettArt art;
    private final List<Integer> verlauf;
    private Phase phase;
    private int sieger;
    private int beginnt;
    private int[] werte = new int[0];
    private BrettSpiel brett;

    private WettSpiel(WettArt art, List<Integer> verlauf) {
        this.art = art;
        this.verlauf = List.copyOf(verlauf);
    }

    // ------------------------------------------------------------------ Schritte

    /** Neues Geheimnis. Bei Schere, Stein, Papier steckt die Wahl (0 bis 2) darin, sonst ist sie egal. */
    public static int[] geheimnis(Random zufall, int wahl) {
        int[] g = new int[GEHEIM];
        for (int i = 0; i < GEHEIM; i++) {
            g[i] = zufall.nextInt();
        }
        while (Math.floorMod(g[0], 3) != Math.floorMod(wahl, 3)) {
            g[0] = zufall.nextInt();
        }
        return g;
    }

    public static List<Integer> angebot(WettArt art, String sid, int einsatz, String gastgeber, String gast, int[] geheim) {
        List<Integer> l = new ArrayList<>();
        l.add(VERSION);
        l.add(einsatz);
        for (int i : siegel(art, sid, einsatz, gastgeber, gast, geheim)) {
            l.add(i);
        }
        return l;
    }

    public static List<Integer> mit(List<Integer> verlauf, int... dazu) {
        List<Integer> l = new ArrayList<>(verlauf);
        for (int i : dazu) {
            l.add(i);
        }
        return l;
    }

    // ------------------------------------------------------------------ Prüfen

    /** Rechnet einen Verlauf nach. {@code null}, wenn daran irgendetwas nicht stimmt. */
    public static WettSpiel aus(WettArt art, String sid, String gastgeber, String gast, List<Integer> v) {
        if (art == null || sid == null || gastgeber == null || gast == null || v == null || v.stream().anyMatch(Objects::isNull)) {
            return null;
        }
        int n = v.size();
        if (n != KOPF && n != ANGENOMMEN && n < AUFGEDECKT || v.get(0) != VERSION || v.get(1) < 0 || v.get(1) > MAX_EINSATZ) {
            return null;
        }
        WettSpiel s = new WettSpiel(art, v);
        if (n == KOPF) {
            s.phase = Phase.ANGEBOT;
            return s;
        }
        if (n == ANGENOMMEN) {
            s.phase = Phase.ANGENOMMEN;
            return s;
        }
        int[] geheimGast = teil(v, KOPF);
        int[] geheimHost = teil(v, ANGENOMMEN);
        int[] siegel = siegel(art, sid, v.get(1), gastgeber, gast, geheimHost);
        for (int i = 0; i < siegel.length; i++) {
            if (v.get(2 + i) != siegel[i]) {
                return null; // anderes Geheimnis als versprochen
            }
        }
        Los los = new Los(sha(ByteBuffer.allocate(4 * 2 * GEHEIM).put(bytes(geheimHost)).put(bytes(geheimGast)).array(),
                ("Los|" + sid).getBytes(StandardCharsets.UTF_8)));
        return s.auswerten(los, geheimHost, geheimGast) ? s : null;
    }

    private boolean auswerten(Los los, int[] geheimHost, int[] geheimGast) {
        if (art.brett != null) {
            beginnt = los.bis(2) == 0 ? GASTGEBER : GAST;
            brett = BrettSpiel.aus(art.brett, verlauf.subList(AUFGEDECKT, verlauf.size()));
            if (brett == null) {
                return false;
            }
            int b = brett.sieger();
            sieger = b == 0 || b == BrettSpiel.UNENTSCHIEDEN ? b : spieler(b);
            phase = brett.vorbei() ? Phase.FERTIG : Phase.LAEUFT;
            return true;
        }
        if (verlauf.size() != AUFGEDECKT) {
            return false;
        }
        phase = Phase.FERTIG;
        switch (art) {
            case SSP -> {
                int a = Math.floorMod(geheimHost[0], 3);
                int b = Math.floorMod(geheimGast[0], 3);
                werte = new int[] {a, b};
                sieger = a == b ? UNENTSCHIEDEN : sspSchlaegt(a, b) ? GASTGEBER : GAST;
            }
            case MUENZE -> {
                werte = new int[] {los.bis(2)};
                sieger = werte[0] == 0 ? GASTGEBER : GAST;
            }
            case RAD -> {
                werte = new int[] {los.bis(12)};
                sieger = werte[0] % 2 == 0 ? GASTGEBER : GAST;
            }
            case WUERFEL -> {
                do { // bei Gleichstand wird sofort nochmal geworfen
                    werte = new int[] {los.bis(6) + 1, los.bis(6) + 1, los.bis(6) + 1, los.bis(6) + 1};
                } while (werte[0] + werte[1] == werte[2] + werte[3]);
                sieger = werte[0] + werte[1] > werte[2] + werte[3] ? GASTGEBER : GAST;
            }
            case KARTE -> {
                do {
                    werte = new int[] {los.bis(52), los.bis(52)};
                } while (werte[0] % 13 == werte[1] % 13);
                sieger = werte[0] % 13 > werte[1] % 13 ? GASTGEBER : GAST;
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /** 0 = Schere, 1 = Stein, 2 = Papier. */
    static boolean sspSchlaegt(int a, int b) {
        return Math.floorMod(a - b, 3) == 1;
    }

    /**
     * Darf {@code neu} den Verlauf {@code alt} ersetzen, wenn es von {@code absender} kommt? Nur, wenn alles Bisherige unverändert ist und
     * jeder neue Schritt an ihm war. Er kann also weder die Vergangenheit ändern noch für den anderen ziehen.
     */
    public static boolean darfFolgen(WettArt art, String sid, String gastgeber, String gast, List<Integer> alt, List<Integer> neu, int absender) {
        if (alt == null || neu == null || neu.size() <= alt.size() || !neu.subList(0, alt.size()).equals(alt)
                || aus(art, sid, gastgeber, gast, neu) == null) {
            return false;
        }
        for (int n = alt.size(); n < neu.size(); n += n < AUFGEDECKT ? GEHEIM : 1) {
            WettSpiel s = aus(art, sid, gastgeber, gast, neu.subList(0, n));
            if (s == null || s.amZug() != absender) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ Stand

    public WettArt art() {
        return art;
    }

    public Phase phase() {
        return phase;
    }

    public int einsatz() {
        return verlauf.get(1);
    }

    /** Wer muss als Nächstes etwas schicken: Gastgeber, Gast oder 0 (fertig). */
    public int amZug() {
        return switch (phase) {
            case ANGEBOT -> GAST;
            case ANGENOMMEN -> GASTGEBER;
            case LAEUFT -> spieler(brett.amZug());
            case FERTIG -> 0;
        };
    }

    /** Gastgeber, Gast, UNENTSCHIEDEN oder 0, solange es läuft. */
    public int sieger() {
        return sieger;
    }

    /** Das Brett, oder null bei anderen Spielen und vor dem Aufdecken. */
    public BrettSpiel brett() {
        return brett;
    }

    /** Welche Nummer auf dem Brett hat dieser Mitspieler? Wer anfängt, ist 1. */
    public int brettNummer(int spieler) {
        return spieler == beginnt ? 1 : 2;
    }

    private int spieler(int brettNummer) {
        return brettNummer == 1 ? beginnt : GASTGEBER + GAST - beginnt;
    }

    /**
     * Was gelost wurde. Münze: 0 Kopf (Gastgeber) oder 1 Zahl. Rad: Feld 0 bis 11, gerade gehört dem Gastgeber. Würfel: zwei des
     * Gastgebers, zwei des Gastes. Karte und Schere, Stein, Papier: Gastgeber, Gast.
     */
    public int[] werte() {
        return werte.clone();
    }

    // ------------------------------------------------------------------ Rechnen

    private static int[] siegel(WettArt art, String sid, int einsatz, String gastgeber, String gast, int[] geheim) {
        String wofuer = "HandyMod-Wette-" + VERSION + "|" + art.id + "|" + sid + "|" + einsatz + "|" + gastgeber.toLowerCase(Locale.ROOT) + "|"
                + gast.toLowerCase(Locale.ROOT);
        ByteBuffer b = ByteBuffer.wrap(sha(bytes(geheim), wofuer.getBytes(StandardCharsets.UTF_8)));
        int[] s = new int[8];
        for (int i = 0; i < 8; i++) {
            s[i] = b.getInt();
        }
        return s;
    }

    private static int[] teil(List<Integer> v, int ab) {
        int[] t = new int[GEHEIM];
        for (int i = 0; i < GEHEIM; i++) {
            t[i] = v.get(ab + i);
        }
        return t;
    }

    private static byte[] bytes(int[] w) {
        ByteBuffer b = ByteBuffer.allocate(4 * w.length);
        for (int i : w) {
            b.putInt(i);
        }
        return b.array();
    }

    private static byte[] sha(byte[]... teile) {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            for (byte[] t : teile) {
                d.update(t);
            }
            return d.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // gibt es in jedem Java
        }
    }

    /** Beliebig viele gleichmäßig verteilte Zahlen aus einem Startwert. */
    private static final class Los {
        private final byte[] start;
        private byte[] block = new byte[0];
        private int i;
        private int nr;

        Los(byte[] start) {
            this.start = start;
        }

        /** 0 bis n-1. Der angebrochene Rest wird verworfen, sonst kämen kleine Zahlen etwas öfter. */
        int bis(int n) {
            while (true) {
                if (i >= block.length) {
                    block = sha(start, bytes(new int[] {nr++}));
                    i = 0;
                }
                int w = block[i++] & 0xFF;
                if (w < 256 - 256 % n) {
                    return w % n;
                }
            }
        }
    }
}
