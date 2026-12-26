package de.ja45.handy.erweiterung.wetten;

import java.util.ArrayList;
import java.util.List;

/** Eine Wette mit einem Freund, so wie sie in wetten.json steht. */
public final class Wette {
    public static final long ANGEBOT_MS = 10 * 60_000;
    /** Kreuzen sich Annahme und Zurückziehen unterwegs, gilt die Annahme. So lange darf sie dafür höchstens brauchen. */
    static final long GEKREUZT_MS = 10_000;
    /** Wird eine aufgelöste Wette so spät doch noch aufgedeckt, zählt das Ergebnis, danach nicht mehr. */
    static final long NACHZUEGLER_MS = 10 * 60_000;
    /** Öfter kann der Gewinner nicht sagen, dass das Geld fehlt. */
    static final int MAX_MELDUNGEN = 5;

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
     * eintragen, und nur dann, wenn es gerade passt (siehe {@link #gilt}). G und T schaden immer dem, der sie schickt.
     */
    public String meine = "";
    public String seine = "";
    /** Auf diesem Server gilt der Einsatz. */
    public String welt = "";
    public long erstellt;
    /** Letzte Änderung. */
    public long zeit;
    /** Seit wann das Angebot nicht mehr gilt oder die Wette geplatzt ist. */
    public long zuUm;
    /** Seit wann ich am Zug bin. */
    public long zugSeit;
    public long fertigUm;
    public long gezahltUm;
    /** Was der Server auf den Bezahlbefehl geantwortet hat. */
    public String antwort;
    /** Der Bezahlbefehl ist gerade unterwegs, der Server könnte ihn noch ablehnen. */
    transient boolean zahlt;
    /** Bezahlen ging schief: nie von selbst wiederholen, sondern den Spieler fragen. */
    public boolean fehlschlag;
    public boolean erinnert;
    /** Das Ergebnis war schon zu sehen. */
    public boolean gesehen;

    public enum Stand { ANGEBOT, ABGELEHNT, ZURUECKGEZOGEN, ABGELAUFEN, WARTET, LAEUFT, GEWONNEN, VERLOREN, UNENTSCHIEDEN, GEPLATZT }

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
        if (s.phase() == WettSpiel.Phase.ANGENOMMEN) { // hier gibt es noch nichts aufzugeben, nur aufzulösen
            return hat(meine, 'X') || hat(seine, 'X') || hat(meine, 'L') || hat(seine, 'L') ? Stand.GEPLATZT : Stand.WARTET;
        }
        boolean ichRaus = hat(meine, 'G') || hat(meine, 'T');
        boolean erRaus = hat(seine, 'G') || hat(seine, 'T');
        if (ichRaus || erRaus) {
            return ichRaus && erRaus ? Stand.UNENTSCHIEDEN : ichRaus ? Stand.VERLOREN : Stand.GEWONNEN;
        }
        return Stand.LAEUFT;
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

    // ------------------------------------------------------------------ Was der andere schickt

    /** @param neu hat sich etwas geändert? @param antworten braucht der andere meinen Stand? */
    record Folge(boolean neu, boolean antworten) {
        static final Folge NICHTS = new Folge(false, false);
    }

    /**
     * Übernimmt vom anderen nur, was gerade erlaubt ist, der Rest wird verworfen.
     *
     * @param andereGeldwette läuft mit ihm schon eine andere Wette um Geld? Dann gilt keine zweite
     */
    Folge empfangen(List<Integer> seiner, String ende, boolean andereGeldwette, long jetzt) {
        boolean neu = false;
        boolean antworten = false;
        if (seiner.size() > verlauf.size()) {
            if (!WettSpiel.darfFolgen(wettArt(), sid, gastgeber ? ich : mit, gastgeber ? mit : ich, verlauf, seiner, WettSpiel.GASTGEBER + WettSpiel.GAST - ichBin())) {
                return Folge.NICHTS; // falscher Zug, geänderte Vergangenheit oder ein anderes Geheimnis als versprochen
            }
            switch (stand()) {
                case ANGEBOT -> { // er nimmt an
                    if (jetzt - erstellt > ANGEBOT_MS + GEKREUZT_MS || einsatz() > 0 && andereGeldwette) {
                        meine += jetzt - erstellt > ANGEBOT_MS ? 'X' : 'L';
                        zuUm = jetzt - GEKREUZT_MS - 1;
                        return new Folge(true, true);
                    }
                }
                case ZURUECKGEZOGEN, ABGELAUFEN -> { // er hat angenommen, bevor er davon wissen konnte?
                    if (!seine.isEmpty() || jetzt - zuUm > GEKREUZT_MS || jetzt - erstellt > ANGEBOT_MS + GEKREUZT_MS || einsatz() > 0 && andereGeldwette) {
                        return new Folge(false, true);
                    }
                    meine = "";
                }
                case GEPLATZT -> { // doch noch aufgedeckt
                    if (jetzt - zuUm > NACHZUEGLER_MS || einsatz() > 0 && andereGeldwette) {
                        return Folge.NICHTS;
                    }
                    meine = "";
                    seine = "";
                }
                case WARTET, LAEUFT -> {
                }
                default -> {
                    // Ein fertiges Ergebnis bleibt. Nur wer selbst aufgegeben hat, während der andere zog, bekommt den Zug noch.
                    if (spiel().sieger() != 0 || hat(seine, 'G') || hat(seine, 'T') || stand() != Stand.VERLOREN) {
                        return Folge.NICHTS;
                    }
                }
            }
            verlauf = seiner;
            zugSeit = jetzt;
            erinnert = false;
            neu = true;
        } else if (seiner.size() < verlauf.size() && verlauf.subList(0, seiner.size()).equals(seiner)) {
            antworten = true; // ihm fehlt mein letzter Schritt
        }
        if (ende.startsWith(seine)) {
            for (char c : ende.substring(seine.length()).toCharArray()) {
                if (!gilt(c)) {
                    break;
                }
                boolean offen = offen();
                seine += c;
                neu = true;
                if (offen && !offen() && !fertig()) {
                    zuUm = jetzt;
                }
            }
        }
        return new Folge(neu, antworten && stand() != Stand.GEPLATZT);
    }

    /** Darf der andere das jetzt eintragen? Sonst könnte er sich vor dem Ergebnis schon „bezahlt“ aufschreiben. */
    private boolean gilt(char c) {
        Stand s = stand();
        return switch (c) {
            case 'L' -> s == Stand.ANGEBOT || s == Stand.WARTET && !gastgeber;
            case 'X' -> s == Stand.ANGEBOT || s == Stand.WARTET;
            case 'G', 'T' -> s == Stand.LAEUFT;
            case 'B' -> erSchuldet();
            case 'N' -> s == Stand.VERLOREN && einsatz() > 0 && !ichSchulde() && !zahlt && !hat(seine, 'E') && zahl(seine, 'N') < MAX_MELDUNGEN;
            case 'E' -> ichSchulde();
            default -> false;
        };
    }

    static boolean hat(String s, char c) {
        return s != null && s.indexOf(c) >= 0;
    }

    static int zahl(String s, char c) {
        return s == null ? 0 : (int) s.chars().filter(x -> x == c).count();
    }
}
