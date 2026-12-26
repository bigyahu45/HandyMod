package de.ja45.handy.erweiterung.wetten;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Baut den Befehl zum Bezahlen und liest aus der Antwort des Servers, ob er abgelehnt wurde (ohne Minecraft). */
public final class Bezahlbefehl {
    public static final String STANDARD = "/pay {name} {betrag}";
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    /** Höchstens zwei Vorsätze wie „[Geld]“ oder „Bank »“. */
    private static final Pattern VORSATZ = Pattern.compile("^(?:\\[([^\\]]{1,24})\\](?:\\s*[»|>:])?|([\\p{L}0-9_ ]{1,20}?)\\s*([»|>:]))\\s*");
    /** Steht vor einem Doppelpunkt etwas anderes, ist es fast immer Chat: „Spitzname: …“. */
    private static final Set<String> AMT = Set.of("bank", "geld", "money", "eco", "economy", "essentials", "system", "server", "info", "konto", "wirtschaft", "pay", "kasse",
            "warnung", "warning", "achtung");
    private static final Set<String> FEHLER = Set.of("fehler", "error", "usage", "verwendung", "benutzung", "syntax");
    /** Immer mit einer Verneinung: „Du hast 100 $ gezahlt, neues Guthaben 900 $“ ist keine Absage. */
    private static final Pattern ABGELEHNT = Pattern.compile("^(?:(?:fehler|error|invalid|ungültige[rs]?|falsches argument|incorrect argument)\\b.*"
            + "|(?:unknown|unbekannter) .*(?:command|befehl).*"
            + "|(?:du (?:hast|besitzt)|(?:dazu|dafür|hierfür) hast du)(?: \\p{L}+)?? (?:nicht (?:genug|genügend|ausreichend|so ?viel|die)"
            + "|zu wenig|keine?n? (?:geld|guthaben|berechtigung|rechte?|erlaubnis|konto|münzen|coins))\\b.*"
            + "|dir fehl(?:t|en)\\b.*"
            + "|du kannst .*\\b(?:nicht|keine?n?|nur|höchstens|maximal)\\b.*(?:zahl|geld|überweis|leisten|schick|betrag).*"
            + "|(?:sorry, )?you (?:do not|don't|dont) have (?:enough|sufficient|that much|the money|any money|permission|access|an account)\\b(?!.*\\b(?:build|break|place|interact)\\b).*"
            + "|(?:sorry, )?you (?:have (?:insufficient|not enough|no money|no funds)|lack|(?:can't|cannot|can not|may not) (?:pay|send|afford|transfer|give))\\b.*"
            + "|(?:nicht|zu wenig|insufficient|not|keine?|no) (?:genug|genügend|ausreichend|enough|geld|guthaben|money|funds|balance|permission|berechtigung).*"
            + "|(?:dein|your) (?:guthaben|geld|kontostand|konto|balance)\\b.*(?:nicht|zu niedrig|zu gering|too low|insufficient|not enough).*"
            + "|(?:kein|no) (?:spieler|player)\\b.*"
            + "|(?:(?:der|dieser|the|this|that) )?(?:spieler|player)\\b.*(?:nicht gefunden|not found|nicht online|not online|offline|existiert nicht|does not exist|doesn't exist).*)$",
            Pattern.UNICODE_CHARACTER_CLASS);
    /** Nach dem Namen des Empfängers: „Alex ist nicht online.“ */
    private static final Pattern NICHT_DA = Pattern.compile("^(?:ist|is|wurde|was|konnte|could)\\b.*(?:nicht|not|offline).*$");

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
        List<String> teile = List.of(v.split(" +"));
        if (!teile.contains("{name}") || !teile.contains("{betrag}")) {
            return "Zwischen {name} und {betrag} gehört ein Leerzeichen.";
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
     *
     * @param an wer das Geld bekommen soll
     */
    public static boolean abgelehnt(String zeile, Collection<String> spieler, String an) {
        String t = ohneVorsatz(zeile, spieler);
        if (t == null) {
            return false;
        }
        String name = an.toLowerCase(Locale.ROOT) + " ";
        return t.equals("fehler") || ABGELEHNT.matcher(t).matches() || t.startsWith(name) && NICHT_DA.matcher(t.substring(name.length())).matches();
    }

    /** Nennt der Server den Empfänger und den Betrag, z. B. „Du hast 1.000,00 $ an Alex gezahlt“? */
    public static boolean bestaetigt(String zeile, Collection<String> spieler, String an, int betrag) {
        String t = ohneVorsatz(zeile, spieler);
        if (t == null || abgelehnt(zeile, spieler, an) || !Pattern.compile("(?<![a-z0-9_])" + Pattern.quote(an.toLowerCase(Locale.ROOT)) + "(?![a-z0-9_])").matcher(t).find()) {
            return false;
        }
        String ohnePunkte = t.replaceAll("(?<=[0-9])[.,' ](?=[0-9]{3}(?![0-9]))", "");
        return Pattern.compile("(?<![0-9a-z_.,])" + betrag + "(?:[.,]0{1,2})?(?![0-9]|[.,][0-9])").matcher(ohnePunkte).find();
    }

    /** Die Zeile klein geschrieben und ohne „[Geld]“ davor, „fehler“ bei einem Vorsatz wie „Fehler:“, oder null, wenn sie wohl von einem Spieler kommt. */
    private static String ohneVorsatz(String zeile, Collection<String> spieler) {
        String t = zeile == null ? "" : zeile.replaceAll("§.", "").strip();
        if (t.isEmpty() || t.length() > 200 || t.contains("->") || t.contains("→") || t.startsWith("<")) {
            return null;
        }
        for (int i = 0; i < 2; i++) {
            Matcher m = VORSATZ.matcher(t);
            if (!m.find()) {
                break;
            }
            String vor = (m.group(1) != null ? m.group(1) : m.group(2)).strip().toLowerCase(Locale.ROOT);
            for (String s : spieler) {
                if (vor.contains(s.toLowerCase(Locale.ROOT))) {
                    return null;
                }
            }
            if (FEHLER.contains(vor)) {
                return "fehler";
            }
            // „[VIP] Spitzname: …“ und „Spitzname: …“ sind Chat, „MeinServer » …“ ist der Server
            if (m.group(2) != null && !AMT.contains(vor) && (i > 0 || m.group(3).equals(":"))) {
                return null;
            }
            t = t.substring(m.end());
        }
        return t.toLowerCase(Locale.ROOT);
    }

    /** Eingetippter Einsatz: „1000“ oder „1.000“. Leer ist 0, Unsinn wie „10.50“ ist −1. */
    public static int lesen(String text) {
        String t = text == null ? "" : text.strip();
        if (t.isEmpty()) {
            return 0;
        }
        if (!t.matches("[0-9]{1,10}|[0-9]{1,3}(\\.[0-9]{3}){1,3}")) {
            return -1;
        }
        long w = Long.parseLong(t.replace(".", ""));
        return w > WettSpiel.MAX_EINSATZ ? -1 : (int) w;
    }

    /** 12500 → „12.500“. */
    public static String betrag(long b) {
        return String.format(Locale.GERMANY, "%,d", b);
    }
}
