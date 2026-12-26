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
                "Du hast keine Berechtigung.", "Dazu hast du keine Berechtigung!", "You do not have permission to use this command")) {
            assertTrue(Bezahlbefehl.abgelehnt(s, SPIELER), s);
        }
    }

    @Test
    void erfolgUndChatSindKeineAbsagen() {
        for (String s : List.of("Du hast 100 $ an Alex gezahlt. Neues Guthaben: 900 $", "$100 has been sent to Alex.", "You have sent $100 to Alex. Balance: $5",
                "Du hast Alex 100 Coins überwiesen.", "Steve hat 100 $ an Alex gezahlt",
                // Der Gewinner tippt eine falsche Absage in den Chat, damit nochmal gezahlt wird
                "<Alex> Du hast nicht genug Geld.", "Alex: Du hast nicht genug Geld.", "[VIP] Alex: Du hast nicht genug Geld.", "[Alex -> mir] Du hast nicht genug Geld.",
                "Alex » Fehler: nicht genug Geld", "[Alex] Du hast nicht genug Geld.", "[Admin Alex] Fehler: Zahlung fehlgeschlagen", "", "Alex ist dem Spiel beigetreten")) {
            assertFalse(Bezahlbefehl.abgelehnt(s, SPIELER), s);
        }
    }

    @Test
    void betragLesbar() {
        assertEquals("12.500", Bezahlbefehl.betrag(12_500));
        assertEquals("0", Bezahlbefehl.betrag(0));
    }
}
