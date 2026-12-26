package de.ja45.handy.erweiterung.wetten;

import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.messenger.FreundeSeite;
import de.ja45.handy.erweiterung.messenger.Relay;
import de.ja45.handy.erweiterung.ui.Bausteine;
import de.ja45.handy.erweiterung.ui.Rollbereich;
import de.ja45.handy.mod.ui.Farben;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import java.util.List;

/** Startseite der Spielhalle: was offen ist, neue Spiele, die Kasse und der Verlauf. */
public final class SpielhalleSeite implements Seite {
    private final Rollbereich rolle = new Rollbereich();

    @Override
    public void zeichnen(Zeichner z, HandyAnzeige anzeige) {
        int y = rolle.beginnen(z, Bausteine.seite(z, "Spielhalle"));
        int x = z.x + Bausteine.RAND;
        int b = z.b - 2 * Bausteine.RAND;
        if (!Relay.angemeldet()) {
            y = Bausteine.absatz(z, "Keine Verbindung zum Messenger. Ohne ihn geht es nicht gegen Freunde.", x + 2, y, b - 4, Bausteine.ORANGE) + 6;
        } else if (Relay.freunde().isEmpty()) {
            y = Bausteine.absatz(z, "Hier spielst du gegen deine Freunde aus dem Messenger. Füge zuerst jemanden hinzu.", x + 2, y, b - 4, Farben.TEXT_GRAU) + 4;
            Bausteine.karte(z, x, y, b, 18, Farben.BLAU);
            z.textMitte("Freunde hinzufügen", x + b / 2, y + 5, Farben.WEISS);
            rolle.klickbar(z, x, y, b, 18, () -> HandyIntegration.oeffnen(new FreundeSeite()));
            y += 26;
        }
        List<Wette> alle = Wetten.alle();
        List<Wette> offen = alle.stream().filter(w -> w.offen() || w.ichSchulde() || w.erSchuldet()).toList();
        if (!offen.isEmpty()) {
            y = Bausteine.abschnitt(z, "Offen", y);
            for (Wette w : offen) {
                y = zeile(z, w, x, y, b);
            }
            y += 4;
        }
        y = Bausteine.abschnitt(z, "Neues Spiel", y);
        int kb = (b - 5) / 2;
        WettArt[] arten = WettArt.values();
        for (int i = 0; i < arten.length; i++) {
            WettArt a = arten[i];
            boolean ganz = i == arten.length - 1 && i % 2 == 0;
            int kx = x + i % 2 * (kb + 5);
            int kw = ganz ? b : kb;
            if (rolle.sichtbar(y, 48)) {
                Bausteine.karte(z, kx, y, kw, 48, z.ueber(kx, y, kw, 48) ? Farben.FLAECHE_HELL : Farben.FLAECHE);
                WettBild.symbol(z, a, kx + kw / 2f, y + 18, 12);
                Bausteine.kleinMitte(z, kx + kw / 2, y + 36, kw - 6, 0.85f, Farben.TEXT, a.name, a == WettArt.SSP ? "Schere Stein Papier" : a.name, a.kurz);
                rolle.klickbar(z, kx, y, kw, 48, () -> HandyIntegration.oeffnen(new WettNeuSeite(a, null)));
            }
            if (i % 2 == 1 || ganz) {
                y += 53;
            }
        }
        y = Bausteine.abschnitt(z, "Kasse", y + 3);
        Bausteine.karte(z, x, y, b, 28);
        z.text("Bezahlbefehl", x + 7, y + 5, Farben.TEXT);
        boolean ok = Kasse.befehlBekannt() || Kasse.vertraut();
        z.text(z.gekuerzt(ok ? Kasse.vorlage() : "Auf diesem Server nicht gefunden", b - 24), x + 7, y + 16, ok ? Farben.TEXT_GRAU : Bausteine.ORANGE);
        Bausteine.pfeil(z, x + b - 7, y + 10);
        rolle.klickbar(z, x, y, b, 28, () -> HandyIntegration.oeffnen(new KasseSeite()));
        y += 36;
        List<Wette> fertig = alle.stream().filter(w -> !offen.contains(w)).limit(12).toList();
        if (!fertig.isEmpty()) {
            y = Bausteine.abschnitt(z, "Verlauf", y);
            for (Wette w : fertig) {
                y = zeile(z, w, x, y, b);
            }
        }
        rolle.beenden(z, y + 6);
    }

    private int zeile(Zeichner z, Wette w, int x, int y, int b) {
        if (rolle.sichtbar(y, 28)) {
            boolean ruft = w.ichBinDran() || w.ichSchulde();
            Bausteine.karte(z, x, y, b, 28, ruft ? Farben.FLAECHE_HELL : Farben.FLAECHE);
            WettBild.symbol(z, w.wettArt(), x + 15, y + 14, 9);
            z.text(z.gekuerzt(w.mit, b - 34), x + 30, y + 5, Farben.TEXT);
            String s = w.ichSchulde() ? "Noch zu zahlen: " + Bezahlbefehl.betrag(w.einsatz())
                    : w.erSchuldet() ? "Schuldet dir " + Bezahlbefehl.betrag(w.einsatz()) : Wetten.stand(w);
            int f = switch (w.stand()) {
                case GEWONNEN -> Farben.GRUEN;
                case VERLOREN -> Farben.ROT;
                default -> ruft ? Bausteine.GELB : Farben.TEXT_GRAU;
            };
            z.text(z.gekuerzt(s, b - 34), x + 30, y + 16, f);
            rolle.klickbar(z, x, y, b, 28, () -> HandyIntegration.oeffnen(new WettSeite(w.sid)));
        }
        return y + 32;
    }

    @Override
    public boolean rad(double delta, HandyAnzeige anzeige) {
        return rolle.rad(delta);
    }
}
