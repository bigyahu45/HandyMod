package de.ja45.handy.erweiterung.wetten;

import java.util.Collection;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Baut den Befehl zum Bezahlen und liest aus der Antwort des Servers, ob er abgelehnt wurde (ohne Minecraft). */
public final class Bezahlbefehl {
    public static final String STANDARD = "/pay {name} {betrag}";
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    /** Höchstens zwei Vorsätze wie „[Geld]“ oder „Bank »“. */
    private static final Pattern VORSATZ = Pattern.compile("^(?:\\[([^\\]]{1,24})\\]|([\\p{L}0-9_ ]{1,20}?)\\s*[»|>:])\\s*");
    /** Immer mit einer Verneinung: „Du hast 100 $ gezahlt, neues Guthaben 900 $“ ist keine Absage. */
    private static final Pattern ABGELEHNT = Pattern.compile("^(?:(?:fehler|error)\\b.*"
            + "|(?:unknown|unbekannter) .*(?:command|befehl).*"
            + "|(?:du hast|du besitzt|you have|dazu hast du) (?:nicht|zu wenig|keine?|insufficient|not)\\b.*"
            + "|(?:dir fehlt|dir fehlen)\\b.*|du kannst .*nicht.*"
            + "|(?:sorry, )?you (?:do not|don't|dont|can't|cannot|lack)\\b.*"
            + "|(?:nicht|zu wenig|insufficient|not|keine?|no) (?:genug|genügend|ausreichend|enough|geld|guthaben|money|funds|balance|permission|berechtigung).*"
            + "|(?:(?:der|the) )?(?:spieler|player) .*(?:nicht gefunden|not found|nicht online|not online|offline|existiert nicht).*)$");

    private Bezahlbefehl() {
    }

    /** Was an der Vorlage nicht stimmt, oder null. */
    public static String fehler(String vorlage) {
        String v = vorlage == null ? "" : vorlage.strip();
        if (!v.startsWith("/") || v.length() < 2 || v.charAt(1) == ' ') {
            return "Der Befehl muss mit / anfangen.";
        }
        if (!v.contains("{name}") || !v.contains("{betrag}")) {
            return "{name} und {betrag} müssen vorkommen.";
        }
        if (v.length() > 80 || v.chars().anyMatch(c -> c < ' ' || c == '§' || c == 127)) {
            return "Der Befehl ist ungültig.";
        }
        return wort(v).contains("{") ? "Vorne muss der Name des Befehls stehen." : null;
    }

    /** Das erste Wort ohne Schrägstrich, z. B. „pay“. */
    public static String wort(String vorlage) {
        return vorlage.strip().substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
    }

    /** Fertiger Befehl ohne Schrägstrich, oder null, wenn etwas daran nicht sicher ist. */
    public static String bauen(String vorlage, String name, int betrag) {
        if (fehler(vorlage) != null || name == null || !NAME.matcher(name).matches() || betrag <= 0 || betrag > WettSpiel.MAX_EINSATZ) {
            return null;
        }
        return vorlage.strip().substring(1).replace("{name}", name).replace("{betrag}", Integer.toString(betrag));
    }

    /**
     * Sagt der Server gerade, dass die Zahlung nicht ging? Ein Mitspieler könnte denselben Text in den Chat schreiben. Deshalb zählt er nur
     * ganz am Anfang der Zeile, und vor ihm darf kein Name eines Spielers stehen.
     */
    public static boolean abgelehnt(String zeile, Collection<String> spieler) {
        String t = zeile == null ? "" : zeile.replaceAll("§.", "").strip();
        if (t.isEmpty() || t.length() > 200 || t.contains("->") || t.contains("→") || t.startsWith("<")) {
            return false;
        }
        for (int i = 0; i < 2; i++) {
            Matcher m = VORSATZ.matcher(t);
            if (!m.find()) {
                break;
            }
            String vor = (m.group(1) != null ? m.group(1) : m.group(2)).toLowerCase(Locale.ROOT);
            if (vor.equals("fehler") || vor.equals("error")) {
                return true;
            }
            for (String s : spieler) {
                if (vor.contains(s.toLowerCase(Locale.ROOT))) {
                    return false;
                }
            }
            t = t.substring(m.end());
        }
        return ABGELEHNT.matcher(t.toLowerCase(Locale.ROOT)).matches();
    }

    /** 12500 → „12.500“. */
    public static String betrag(long b) {
        return String.format(Locale.GERMANY, "%,d", b);
    }
}
