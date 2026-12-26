package de.ja45.handy.erweiterung.wetten;

import com.mojang.blaze3d.platform.InputConstants;
import de.ja45.handy.erweiterung.messenger.Relay;
import de.ja45.handy.erweiterung.ui.Bausteine;
import de.ja45.handy.erweiterung.ui.Rollbereich;
import de.ja45.handy.mod.ui.Eingabe;
import de.ja45.handy.mod.ui.Farben;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;

/** Bezahlbefehl für den Server, auf dem man gerade ist, und wie das Bezahlen funktioniert. */
public final class KasseSeite implements Seite {
    private final Rollbereich rolle = new Rollbereich();
    private final Eingabe befehl = new Eingabe(80, Bezahlbefehl.STANDARD);
    private String hinweis;
    private boolean gut;

    public KasseSeite() {
        befehl.setzen(Kasse.vorlage());
    }

    @Override
    public void zeichnen(Zeichner z, HandyAnzeige anzeige) {
        int y = rolle.beginnen(z, Bausteine.seite(z, "Kasse"));
        int x = z.x + Bausteine.RAND;
        int b = z.b - 2 * Bausteine.RAND;
        String welt = Relay.welt();
        y = Bausteine.abschnitt(z, "Bezahlbefehl", y);
        befehl.zeichnen(z, x, y, b, 18);
        rolle.klickbar(z, x, y, b, 18, () -> befehl.fokus(true));
        y += 23;
        Bausteine.karte(z, x, y, b, 18, Farben.BLAU);
        z.textMitte("Speichern", x + b / 2, y + 5, Farben.WEISS);
        rolle.klickbar(z, x, y, b, 18, this::speichern);
        y += 23;
        if (hinweis != null) {
            y = Bausteine.absatz(z, hinweis, x + 2, y, b - 4, gut ? Farben.GRUEN : Bausteine.ORANGE) + 3;
        }
        y = Bausteine.absatz(z, "{name} wird zum Gewinner, {betrag} zum Einsatz. Gilt für: " + (welt.isEmpty() ? "gerade kein Server" : welt), x + 2, y, b - 4,
                Farben.TEXT_GRAU) + 6;
        boolean bekannt = Kasse.befehlBekannt();
        if (!welt.isEmpty() && (hinweis == null || gut)) {
            Bausteine.statusPunkt(z, x + 2, y + 1, bekannt);
            y = Bausteine.absatz(z, bekannt ? "Der Server kennt diesen Befehl." : "Der Server nennt diesen Befehl nicht. Manche Server verstecken ihre Befehle.",
                    x + 13, y, b - 15, bekannt ? Farben.GRUEN : Bausteine.ORANGE) + 4;
            if (!bekannt) {
                Bausteine.karte(z, x, y, b, 24);
                z.text(z.gekuerzt("Trotzdem benutzen", b - 40), x + 7, y + 8, Farben.TEXT);
                Bausteine.schalter(z, "kasse", x + b - 29, y + 5, Kasse.vertraut(), true, null);
                rolle.klickbar(z, x, y, b, 24, () -> Kasse.vertraut(!Kasse.vertraut()));
                y += 30;
            }
        }
        y = Bausteine.abschnitt(z, "So läuft es", y + 4);
        for (String s : new String[] {
                "Beide sagen denselben Betrag zu. Erst dann gilt die Wette.",
                "Gelost wird von beiden Handys zusammen. Jedes legt sich fest, bevor es die Zahl des anderen sieht. Keiner kann das Ergebnis lenken.",
                "Zeigt ein Handy das Ergebnis nicht, platzt die Wette und keiner zahlt. Wie oft das bei jemandem war, steht vor der nächsten Wette dabei.",
                "Wer verliert, dessen Handy zahlt von selbst, sobald beide auf dem Server sind.",
                "Reicht sein Geld nicht oder benutzt er eine veränderte Mod, kann ihn niemand zwingen. Dann bleibt die Schuld stehen, und ihr könnt nicht mehr "
                        + "um Geld gegeneinander spielen, bis sie bezahlt ist.",
                "Es geht nur um Spielgeld auf dem Server. Manche Server verbieten Glücksspiel, lies vorher die Regeln."}) {
            z.kreis(x + 4, y + 4, 1.5f, Farben.TEXT_GRAU);
            y = Bausteine.absatz(z, s, x + 11, y, b - 13, Farben.TEXT_GRAU) + 4;
        }
        rolle.beenden(z, y + 4);
    }

    private void speichern() {
        String v = befehl.text().isBlank() ? Bezahlbefehl.STANDARD : befehl.text();
        hinweis = Relay.welt().isEmpty() ? "Das geht nur auf einem Server." : Bezahlbefehl.fehler(v);
        gut = hinweis == null;
        if (gut) {
            Kasse.vorlage(v);
            befehl.setzen(Kasse.vorlage());
            befehl.fokus(false);
            hinweis = "Gespeichert.";
        }
    }

    @Override
    public boolean rad(double delta, HandyAnzeige anzeige) {
        return rolle.rad(delta);
    }

    @Override
    public boolean taste(int taste, int mods, HandyAnzeige anzeige) {
        if (befehl.fokus() && (taste == InputConstants.KEY_RETURN || taste == InputConstants.KEY_NUMPADENTER)) {
            speichern();
            return true;
        }
        return befehl.fokus() && befehl.taste(taste, mods);
    }

    @Override
    public boolean zeichen(String zeichen, HandyAnzeige anzeige) {
        return befehl.fokus() && befehl.zeichen(zeichen);
    }

    @Override
    public boolean textAktiv() {
        return befehl.fokus();
    }

    @Override
    public void fokusLoesen() {
        befehl.fokus(false);
    }
}
