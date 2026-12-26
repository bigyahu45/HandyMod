package de.ja45.handy.erweiterung.wetten;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class BezahlbefehlTest {
    private static final List<String> SPIELER = List.of("Alex", "Steve");

    @Test
    void befehlWirdSicherGebaut() {
        assertEquals("pay Alex 250", Bezahlbefehl.bauen("/pay {name} {betrag}", "Alex", 250));
        assertEquals("money send 1000000 Alex", Bezahlbefehl.bauen(" /money send {betrag} {name} ", "Alex", 1_000_000));
        assertNull(Bezahlbefehl.bauen("/pay {name} {betrag}", "Alex 999999", 1), "Name mit Leerzeichen");
        assertNull(Bezahlbefehl.bauen("/pay {name} {betrag}", "*", 1));
        assertNull(Bezahlbefehl.bauen("/pay {name} {betrag}", "@a", 1));
        assertNull(Bezahlbefehl.bauen("/pay {name} {betrag}", "Alex", 0));
        assertNull(Bezahlbefehl.bauen("/pay {name} {betrag}", "Alex", -5));
        assertNull(Bezahlbefehl.bauen("pay {name} {betrag}", "Alex", 5));
        assertNull(Bezahlbefehl.bauen("/pay {name}", "Alex", 5));
        assertNull(Bezahlbefehl.bauen("/{name} {betrag}", "op", 5), "der Name darf nicht zum Befehl werden");
        assertNotNull(Bezahlbefehl.fehler("/ pay {name} {betrag}"));
        assertNull(Bezahlbefehl.fehler(Bezahlbefehl.STANDARD));
        assertEquals("pay", Bezahlbefehl.wort("/Pay {name} {betrag}"));
    }

    @Test
    void absagenVomServer() {
        for (String s : List.of("Du hast nicht genug Geld.", "§cDu hast nicht genügend Geld!", "Fehler: Du hast nicht genug Geld.",
                "Error: You do not have sufficient funds.", "You don't have enough money.", "[Bank] Dir fehlen 50 $.", "Geld » Du hast zu wenig Geld",
                "Unbekannter oder unvollständiger Befehl, siehe unten für den Fehler", "Unknown or incomplete command, see below for error",
                "Unknown command. Type \"/help\" for help.", "Insufficient funds.", "Spieler Alex wurde nicht gefunden.", "Player not found.",
                "Du hast keine Berechtigung.", "Dazu hast du keine Berechtigung!", "You do not have permission to use this command",
                "Du hast leider nicht genug Geld!", "Dafür hast du nicht genug Geld.", "Dein Guthaben reicht nicht aus.", "Alex ist nicht online.",
                "Dieser Spieler ist nicht online.", "CityBau » Du hast nicht genug Geld", "[CityBau] » Du hast nicht genug Geld", "Usage: /pay <player> <amount>",
                "Du kannst Alex kein Geld senden.", "You can't pay yourself.", "No player was found", "Ungültiger Betrag.")) {
            assertTrue(Bezahlbefehl.abgelehnt(s, SPIELER, "Alex"), s);
        }
    }

    @Test
    void erfolgUndChatSindKeineAbsagen() {
        for (String s : List.of("Du hast 100 $ an Alex gezahlt. Neues Guthaben: 900 $", "$100 has been sent to Alex.", "You have sent $100 to Alex. Balance: $5",
                "Du hast Alex 100 Coins überwiesen.", "Steve hat 100 $ an Alex gezahlt",
                // Der Gewinner tippt eine falsche Absage in den Chat, damit nochmal gezahlt wird
                "<Alex> Du hast nicht genug Geld.", "Alex: Du hast nicht genug Geld.", "[VIP] Alex: Du hast nicht genug Geld.", "[Alex -> mir] Du hast nicht genug Geld.",
                "Alex » Fehler: nicht genug Geld", "[Alex] Du hast nicht genug Geld.", "[Admin Alex] Fehler: Zahlung fehlgeschlagen", "",
                // Chat von jemandem mit Spitznamen, der so nicht in der Spielerliste steht
                "[VIP] Spitzname: Nicht genug Geld dabei, schade", "Spitzname: Du hast nicht genug Geld", "[VIP] Spitzname » Du hast nicht genug Geld",
                "Du kannst hier nichts abbauen.", "You can't build here!", "You don't have permission to build here.", "Du hast keine neuen Nachrichten.",
                "Steve ist nicht online.", "Alex ist dem Spiel beigetreten")) {
            assertFalse(Bezahlbefehl.abgelehnt(s, SPIELER, "Alex"), s);
        }
    }

    @Test
    void bestaetigungNenntNameUndBetrag() {
        for (String s : List.of("Du hast 1000 $ an Alex gezahlt.", "$1,000.00 has been sent to Alex.", "[Geld] Du hast Alex 1.000,00 $ überwiesen", "Alex +1000", "Bank: 1.000 Coins an alex")) {
            assertTrue(Bezahlbefehl.bestaetigt(s, SPIELER, "Alex", 1000), s);
        }
        for (String s : List.of("Du hast 100 $ an Alex gezahlt.", "Du hast 10.000 $ an Alex gezahlt.", "Du hast 1000 $ an Alexa gezahlt.", "Du hast 1000 $ gezahlt",
                "Steve: Alex bekommt 1000", "<Steve> Alex 1000", "Du kannst Alex keine 1000 zahlen", "Alex 21000", "Alex 1000.50")) {
            assertFalse(Bezahlbefehl.bestaetigt(s, SPIELER, "Alex", 1000), s);
        }
    }

    @Test
    void vorlageBrauchtLeerzeichen() {
        assertNotNull(Bezahlbefehl.fehler("/pay {name}{betrag}"), "sonst wird aus Nele und 25 „Nele25“");
        assertNull(Bezahlbefehl.fehler("/geld senden {name}  {betrag} bestätigen"));
    }

    @Test
    void einsatzLesen() {
        assertEquals(0, Bezahlbefehl.lesen(" "));
        assertEquals(1000, Bezahlbefehl.lesen("1.000"));
        assertEquals(1000, Bezahlbefehl.lesen("1000"));
        assertEquals(1_000_000_000, Bezahlbefehl.lesen("1.000.000.000"));
        for (String s : List.of("10.50", "1.00", "1000.000", ".5", "2000000000", "abc", "-5", "1..000")) {
            assertEquals(-1, Bezahlbefehl.lesen(s), s);
        }
    }

    @Test
    void betragLesbar() {
        assertEquals("12.500", Bezahlbefehl.betrag(12_500));
        assertEquals("0", Bezahlbefehl.betrag(0));
    }
}
