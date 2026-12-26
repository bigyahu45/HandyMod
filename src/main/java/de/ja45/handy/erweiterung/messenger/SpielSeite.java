package de.ja45.handy.erweiterung.messenger;

import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.messenger.spiel.BrettSpiel;
import de.ja45.handy.erweiterung.ui.Bausteine;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ui.Farben;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import net.minecraft.client.Minecraft;

/** Brett für Vier gewinnt und Tic-Tac-Toe gegen einen Freund. Züge laufen über den Messenger. */
public final class SpielSeite implements Seite {
    private final String sid;
    /** Gleich nach dem Öffnen liegt „Aufgeben“ dort, wo eben noch „Nochmal spielen“ war: Schnelle Klicks zählen nicht. */
    private static final long KLICK_SPERRE_MS = 800;
    private final long geoeffnet = System.currentTimeMillis();
    private boolean aufgebenFrage;
    private long frageSeit;
    private int gesehen = -1;
    private final BrettBild bild = new BrettBild();

    public SpielSeite(String sid) {
        this.sid = sid;
    }

    public String sid() {
        return sid;
    }

    @Override
    public void zeichnen(Zeichner z, HandyAnzeige anzeige) {
        MessengerDaten.Partie p = Spiele.partie(sid);
        BrettSpiel b = Spiele.brett(p);
        int y = Bausteine.seite(z, b == null ? "Spiel" : b.art().name);
        int x = z.x + Bausteine.RAND;
        int w = z.b - 2 * Bausteine.RAND;
        if (p == null || b == null) {
            Bausteine.absatz(z, "Dieses Spiel gibt es nicht mehr.", x + 4, y + 8, w - 8, Farben.TEXT_GRAU);
            return;
        }
        if (gesehen != b.zuege().size()) {
            gesehen = b.zuege().size();
            aufgebenFrage = false;
        }
        boolean dran = Spiele.ichBinDran(p, b);
        boolean vorbei = Spiele.vorbei(p, b);
        // Spieler
        Freund f = Relay.freund(p.mit);
        spieler(z, x, y, w / 2 - 3, "Du", Minecraft.getInstance().getUser().getProfileId(), Relay.ichSkin(), p.ichBin, b, dran);
        spieler(z, x + w / 2 + 3, y, w / 2 - 3, p.mit, f == null ? null : f.uuid(), f == null ? null : f.skin(), 3 - p.ichBin, b, !dran && !vorbei);
        y += 32;
        String stand = Spiele.stand(p);
        z.textMitte(stand, z.x + z.b / 2, y, !vorbei ? dran ? Farben.TEXT : Farben.TEXT_GRAU : Spiele.gewonnen(p, b) ? 0xFF30D158
                : b.sieger() == BrettSpiel.UNENTSCHIEDEN && p.aufgegeben == null ? Farben.TEXT : 0xFFFF6B61);
        y += 14;
        y = bild.zeichnen(z, b, p.ichBin, x, y, w, dran, zug -> zug(p, zug));
        y += 10;
        if (vorbei) {
            Bausteine.karte(z, x, y, w, 20, 0xFF30D158);
            z.textMitte("Nochmal spielen", x + w / 2, y + 6, Farben.WEISS);
            z.klickbar(x, y, w, 20, () -> {
                MessengerDaten.Partie neu = Spiele.einladen(p.mit, b.art());
                HandyIntegration.zurueck();
                HandyIntegration.oeffnen(new SpielSeite(neu.sid));
            });
        } else {
            Bausteine.karte(z, x, y, w, 18);
            z.textMitte(aufgebenFrage ? "Wirklich aufgeben?" : "Aufgeben", x + w / 2, y + 5, Farben.ROT);
            z.klickbar(x, y, w, 18, () -> {
                long jetzt = System.currentTimeMillis();
                if (jetzt - geoeffnet < KLICK_SPERRE_MS || aufgebenFrage && jetzt - frageSeit < KLICK_SPERRE_MS / 2) {
                    return;
                }
                if (aufgebenFrage) {
                    Spiele.aufgeben(p);
                }
                aufgebenFrage = !aufgebenFrage;
                frageSeit = jetzt;
            });
        }
        y += 24;
        if (!Relay.angemeldet()) {
            Bausteine.absatz(z, "Keine Verbindung – dein Zug geht raus, sobald du wieder verbunden bist.", x + 2, y, w - 4, 0xFFFF9F0A);
        } else if (!vorbei && !dran) {
            Bausteine.absatz(z, "Du bekommst eine Mitteilung, wenn " + p.mit + " gezogen hat – du kannst das Handy zumachen.", x + 2, y, w - 4,
                    Farben.TEXT_GRAU);
        }
    }

    private void spieler(Zeichner z, int x, int y, int b, String name, java.util.UUID uuid, String skin, int nr, BrettSpiel brett, boolean dran) {
        Bausteine.karte(z, x, y, b, 26, dran ? Farben.FLAECHE_HELL : Farben.FLAECHE);
        if (dran) {
            z.rund(x, y + 24, b, 2, 1f, brett.art() == BrettSpiel.Art.VIER ? BrettBild.farbe(nr) : MessengerSeite.BLAU);
        }
        Bitmoji.kopf(z, uuid, skin, x + 5, y + 5, 16, 0);
        z.text(z.gekuerzt(name, b - 44), x + 25, y + 9, Farben.TEXT);
        BrettBild.stein(z, brett.art(), x + b - 11, y + 13, nr);
    }

    private void zug(MessengerDaten.Partie p, int zug) {
        if (Spiele.ziehen(p, zug)) {
            try {
                de.ja45.handy.mod.Toene.spielen("tippen");
            } catch (RuntimeException ignored) {
                // Ton ist nicht wichtig
            }
        }
    }

    /** Für Tests. */
    public boolean testZug(int zug) {
        return Spiele.ziehen(Spiele.partie(sid), zug);
    }

    /** Ist gerade dieses Spiel zu sehen? */
    static boolean offen(String sid) {
        return HandyMod.anzeige() != null && HandyMod.anzeige().offen() && HandyMod.anzeige().aktuelle() instanceof SpielSeite s && s.sid.equals(sid);
    }
}
