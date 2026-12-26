package de.ja45.handy.erweiterung.wetten;

import java.util.ArrayList;
import java.util.List;

/** Eine Wette mit einem Freund, so wie sie in wetten.json steht. */
public final class Wette {
    public String sid;
    public String art;
    public String mit;
    /** Unter diesem Namen habe ich gewettet. */
    public String ich;
    public boolean gastgeber;
    /** Verlauf, siehe {@link WettSpiel}. */
    public List<Integer> verlauf = new ArrayList<>();
    /** Mein Geheimnis als Gastgeber, bis es aufgedeckt ist. */
    public int[] geheim;
    /**
     * Was außerhalb des Verlaufs passiert ist, getrennt nach mir und dem anderen, Buchstabe für Buchstabe: L abgelehnt oder zurückgezogen,
     * X abgelaufen, G aufgegeben, T Zeit um, B bezahlt, N Geld kam nicht an, E Schulden erledigt. Jeder kann nur für sich selbst etwas
     * eintragen, und G und T schaden immer dem, der sie schickt.
     */
    public String meine = "";
    public String seine = "";
    /** Auf diesem Server gilt der Einsatz. */
    public String welt = "";
    public long erstellt;
    /** Letzte Änderung. */
    public long zeit;
    /** Seit wann ich am Zug bin. */
    public long zugSeit;
    public long fertigUm;
    public long gezahltUm;
    /** Was der Server auf den Bezahlbefehl geantwortet hat. */
    public String antwort;
    /** Bezahlen ging schief: nie von selbst wiederholen, sondern den Spieler fragen. */
    public boolean fehlschlag;
    public boolean erinnert;
    /** Das Ergebnis war schon zu sehen. */
    public boolean gesehen;

    public enum Stand { ANGEBOT, ABGELEHNT, ZURUECKGEZOGEN, ABGELAUFEN, WARTET, LAEUFT, GEWONNEN, VERLOREN, UNENTSCHIEDEN }

    private transient WettSpiel spiel;
    private transient List<Integer> spielVon;

    public WettArt wettArt() {
        return WettArt.von(art);
    }

    /** Nachgerechneter Stand, oder null, wenn der gespeicherte Verlauf kaputt ist. */
    public WettSpiel spiel() {
        if (spielVon != verlauf) {
            spiel = WettSpiel.aus(wettArt(), sid, gastgeber ? ich : mit, gastgeber ? mit : ich, verlauf);
            spielVon = verlauf;
        }
        return spiel;
    }

    public int ichBin() {
        return gastgeber ? WettSpiel.GASTGEBER : WettSpiel.GAST;
    }

    public int einsatz() {
        return verlauf.size() > 1 ? verlauf.get(1) : 0;
    }

    public Stand stand() {
        WettSpiel s = spiel();
        if (s == null) {
            return Stand.ABGELAUFEN;
        }
        if (s.phase() == WettSpiel.Phase.ANGEBOT) {
            if (hat(meine, 'X') || hat(seine, 'X')) {
                return Stand.ABGELAUFEN;
            }
            if (hat(meine, 'L') || hat(seine, 'L')) {
                return hat(meine, 'L') == gastgeber ? Stand.ZURUECKGEZOGEN : Stand.ABGELEHNT;
            }
            return Stand.ANGEBOT;
        }
        if (s.sieger() != 0) {
            return s.sieger() == WettSpiel.UNENTSCHIEDEN ? Stand.UNENTSCHIEDEN : s.sieger() == ichBin() ? Stand.GEWONNEN : Stand.VERLOREN;
        }
        boolean ichRaus = hat(meine, 'G') || hat(meine, 'T');
        boolean erRaus = hat(seine, 'G') || hat(seine, 'T');
        if (ichRaus || erRaus) {
            return ichRaus && erRaus ? Stand.UNENTSCHIEDEN : ichRaus ? Stand.VERLOREN : Stand.GEWONNEN;
        }
        return s.phase() == WettSpiel.Phase.ANGENOMMEN ? Stand.WARTET : Stand.LAEUFT;
    }

    public boolean fertig() {
        Stand s = stand();
        return s == Stand.GEWONNEN || s == Stand.VERLOREN || s == Stand.UNENTSCHIEDEN;
    }

    /** Läuft noch oder kann noch losgehen? */
    public boolean offen() {
        Stand s = stand();
        return s == Stand.ANGEBOT || s == Stand.WARTET || s == Stand.LAEUFT;
    }

    public boolean ichBinDran() {
        Stand s = stand();
        return (s == Stand.LAEUFT || s == Stand.ANGEBOT) && spiel().amZug() == ichBin();
    }

    /** Ich habe verloren und noch nicht gezahlt (oder das Geld kam nicht an). */
    public boolean ichSchulde() {
        return einsatz() > 0 && stand() == Stand.VERLOREN && !hat(seine, 'E') && zahl(meine, 'B') <= zahl(seine, 'N');
    }

    /** Der andere hat verloren und noch nicht gezahlt. */
    public boolean erSchuldet() {
        return einsatz() > 0 && stand() == Stand.GEWONNEN && !hat(meine, 'E') && zahl(seine, 'B') <= zahl(meine, 'N');
    }

    static boolean hat(String s, char c) {
        return s != null && s.indexOf(c) >= 0;
    }

    static int zahl(String s, char c) {
        return s == null ? 0 : (int) s.chars().filter(x -> x == c).count();
    }
}
