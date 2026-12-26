package de.ja45.handy.erweiterung.wetten;

import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.messenger.Bitmoji;
import de.ja45.handy.erweiterung.messenger.Freund;
import de.ja45.handy.erweiterung.messenger.Relay;
import de.ja45.handy.erweiterung.networking.MinecraftTransport;
import de.ja45.handy.erweiterung.ui.Bausteine;
import de.ja45.handy.erweiterung.ui.Rollbereich;
import de.ja45.handy.mod.ui.Eingabe;
import de.ja45.handy.mod.ui.Farben;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import java.util.List;

/** Jemanden herausfordern: Freund, Einsatz und bei Schere, Stein, Papier die eigene Wahl. */
public final class WettNeuSeite implements Seite {
    private static final int[] SCHNELL = {0, 10, 100, 1000};
    private final Rollbereich rolle = new Rollbereich();
    private final WettArt art;
    private final Eingabe einsatz = new Eingabe(10, "0 = nur zum Spaß");
    /** Das Angebot, auf das hier mit einem anderen Betrag geantwortet wird, sonst null. */
    private final String statt;
    private String mit;
    private int wahl = -1;

    public WettNeuSeite(WettArt art, String mit) {
        this(art, mit, null);
    }

    /** Gegenangebot: Das alte wird abgelehnt, sobald das neue rausgeht. */
    WettNeuSeite(WettArt art, String mit, String statt) {
        this.art = art;
        this.mit = mit;
        this.statt = statt;
        Wette alt = Wetten.wette(statt);
        int letzter = alt != null ? alt.einsatz() : Wetten.daten().einsatz;
        einsatz.setzen(letzter > 0 ? String.valueOf(letzter) : "");
        einsatz.fokus(statt != null);
    }

    @Override
    public void zeichnen(Zeichner z, HandyAnzeige anzeige) {
        int y = rolle.beginnen(z, Bausteine.seite(z, art.name));
        int x = z.x + Bausteine.RAND;
        int b = z.b - 2 * Bausteine.RAND;
        WettBild.symbol(z, art, z.x + z.b / 2f, y + 18, 16);
        z.textKleinMitte(art.kurz, z.x + z.b / 2, y + 39, 0.85f, Farben.TEXT_GRAU);
        y += 52;
        y = Bausteine.abschnitt(z, "Gegen wen?", y);
        List<Freund> freunde = Relay.freunde().stream().sorted(java.util.Comparator.comparing((Freund f) -> !f.online())).toList();
        if (freunde.isEmpty()) {
            y = Bausteine.absatz(z, Relay.angemeldet() ? "Du hast noch keine Freunde im Messenger." : "Keine Verbindung zum Messenger.", x + 2, y, b - 4, Farben.TEXT_GRAU) + 4;
        }
        for (Freund f : freunde) {
            if (rolle.sichtbar(y, 22)) {
                boolean an = f.name().equalsIgnoreCase(mit);
                Bausteine.karte(z, x, y, b, 22, an ? 0xFF1D3A66 : Farben.FLAECHE);
                Bitmoji.kopf(z, f.uuid(), f.skin(), x + 5, y + 3, 16, 0);
                String wo = !f.online() ? "offline" : MinecraftTransport.info(f.name()) != null ? "hier auf dem Server" : "online";
                int wb = z.font.width(wo);
                z.text(z.gekuerzt(f.name(), b - 40 - wb), x + 26, y + 7, f.online() ? Farben.TEXT : Farben.TEXT_GRAU);
                z.text(wo, x + b - 6 - wb, y + 7, f.online() ? Farben.GRUEN : Farben.TEXT_GRAU);
                rolle.klickbar(z, x, y, b, 22, () -> mit = f.name());
            }
            y += 25;
        }
        y = Bausteine.abschnitt(z, "Einsatz", y + 4);
        einsatz.zeichnen(z, x, y, b, 18);
        rolle.klickbar(z, x, y, b, 18, () -> einsatz.fokus(true));
        y += 22;
        int pb = (b - 9) / 4;
        for (int i = 0; i < SCHNELL.length; i++) {
            int wert = SCHNELL[i];
            int px = x + i * (pb + 3);
            z.rund(px, y, pb, 15, 7, betrag() == wert ? 0xFF1D3A66 : Farben.FLAECHE_HELL);
            Bausteine.kleinMitte(z, px + pb / 2, y + 4, pb - 4, 0.9f, Farben.TEXT, wert == 0 ? "Spaß" : Bezahlbefehl.betrag(wert));
            rolle.klickbar(z, px, y, pb, 15, () -> einsatz.setzen(wert == 0 ? "" : String.valueOf(wert)));
        }
        y += 22;
        if (art == WettArt.SSP) {
            y = Bausteine.abschnitt(z, "Deine Wahl", y);
            y = wahl(z, rolle, x, y, b, wahl, w -> wahl = w);
        }
        y = warnung(z, mit, betrag(), x, y, b);
        String nein = grund();
        if (nein != null) {
            y = Bausteine.absatz(z, nein, x + 2, y, b - 4, Bausteine.ORANGE) + 4;
        } else if (betrag() > 0) {
            y = Bausteine.absatz(z, "Verlierst du, zahlt dein Handy von selbst " + Bezahlbefehl.betrag(betrag()) + " an " + mit
                    + ". Verliert " + mit + ", bekommst du dasselbe.", x + 2, y, b - 4, Farben.TEXT_GRAU) + 4;
        }
        Bausteine.karte(z, x, y, b, 20, nein == null ? Farben.GRUEN : Farben.FLAECHE);
        z.textMitte(betrag() > 0 ? "Um " + Bezahlbefehl.betrag(betrag()) + " herausfordern" : "Herausfordern", x + b / 2, y + 6, nein == null ? Farben.WEISS : Farben.TEXT_GRAU);
        rolle.klickbar(z, x, y, b, 20, this::los);
        rolle.beenden(z, y + 28);
    }

    /** Hat dieser Freund schon Wetten platzen lassen? Das soll man wissen, bevor man um Geld spielt. */
    static int warnung(Zeichner z, String mit, int einsatz, int x, int y, int b) {
        int n = einsatz > 0 ? Wetten.geplatzt(mit) : 0;
        return n == 0 ? y : Bausteine.absatz(z, "Achtung: " + (n == 1 ? "Eine Wette" : n + " Wetten") + " mit " + mit + (n == 1 ? " ist" : " sind")
                + " geplatzt, ohne dass ein Ergebnis kam.", x + 2, y, b - 4, Bausteine.ORANGE) + 4;
    }

    /** Schere, Stein oder Papier wählen. */
    static int wahl(Zeichner z, Rollbereich rolle, int x, int y, int b, int jetzt, java.util.function.IntConsumer waehlen) {
        int wb = (b - 8) / 3;
        for (int i = 0; i < 3; i++) {
            int wx = x + i * (wb + 4);
            int w = i;
            Bausteine.karte(z, wx, y, wb, 42, jetzt == i ? 0xFF1D3A66 : Farben.FLAECHE);
            WettBild.hand(z, i, wx + wb / 2f, y + 16, 11);
            z.textKleinMitte(WettBild.SSP[i], wx + wb / 2, y + 31, 0.85f, Farben.TEXT);
            Runnable r = () -> waehlen.accept(w);
            if (rolle != null) {
                rolle.klickbar(z, wx, y, wb, 42, r);
            } else {
                z.klickbar(wx, y, wb, 42, r);
            }
        }
        return y + 48;
    }

    private int betrag() {
        return Bezahlbefehl.lesen(einsatz.text());
    }

    private String grund() {
        if (!Relay.angemeldet()) {
            return "Keine Verbindung zum Messenger.";
        }
        if (mit == null) {
            return "Such dir oben einen Freund aus.";
        }
        if (betrag() < 0) {
            return "Der Einsatz muss eine ganze Zahl bis " + Bezahlbefehl.betrag(WettSpiel.MAX_EINSATZ) + " sein.";
        }
        if (art == WettArt.SSP && wahl < 0) {
            return "Wähle Schere, Stein oder Papier. " + mit + " sieht es erst am Ende.";
        }
        return Wetten.hindernis(mit, betrag(), statt);
    }

    private void los() {
        if (grund() != null) {
            return;
        }
        Wette alt = Wetten.wette(statt);
        if (alt != null) {
            Wetten.ablehnen(alt);
        }
        Wette w = Wetten.herausfordern(art, mit, betrag(), Math.max(0, wahl));
        if (w != null) {
            HandyIntegration.zurueck();
            HandyIntegration.oeffnen(new WettSeite(w.sid));
        }
    }

    @Override
    public boolean rad(double delta, HandyAnzeige anzeige) {
        return rolle.rad(delta);
    }

    @Override
    public boolean taste(int taste, int mods, HandyAnzeige anzeige) {
        return einsatz.fokus() && einsatz.taste(taste, mods);
    }

    @Override
    public boolean zeichen(String zeichen, HandyAnzeige anzeige) {
        return einsatz.fokus() && (!zeichen.matches("[0-9.]+") || einsatz.zeichen(zeichen));
    }

    @Override
    public boolean textAktiv() {
        return einsatz.fokus();
    }

    @Override
    public void fokusLoesen() {
        einsatz.fokus(false);
    }
}
