package de.ja45.handy.erweiterung.wetten;

import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.messenger.Bitmoji;
import de.ja45.handy.erweiterung.messenger.BrettBild;
import de.ja45.handy.erweiterung.messenger.Freund;
import de.ja45.handy.erweiterung.messenger.Relay;
import de.ja45.handy.erweiterung.messenger.spiel.BrettSpiel;
import de.ja45.handy.erweiterung.ui.Bausteine;
import de.ja45.handy.erweiterung.ui.Rollbereich;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.Toene;
import de.ja45.handy.mod.ui.Farben;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Seite;
import de.ja45.handy.mod.ui.Zeichner;
import java.util.UUID;
import net.minecraft.client.Minecraft;

/** Eine Wette: Angebot, Spiel, Ergebnis und was mit dem Geld ist. */
public final class WettSeite implements Seite {
    private final Rollbereich rolle = new Rollbereich();
    private final BrettBild bild = new BrettBild();
    private final String sid;
    private int wahl = -1;
    private long start;
    /** Frage vor etwas, das sich nicht zurücknehmen lässt. */
    private String frage;

    public WettSeite(String sid) {
        this.sid = sid;
    }

    @Override
    public void zeichnen(Zeichner z, HandyAnzeige anzeige) {
        Wette w = Wetten.wette(sid);
        int y = rolle.beginnen(z, Bausteine.seite(z, w == null ? "Spielhalle" : w.wettArt().name));
        int x = z.x + Bausteine.RAND;
        int b = z.b - 2 * Bausteine.RAND;
        if (w == null || w.spiel() == null) {
            y = Bausteine.absatz(z, "Diese Wette gibt es nicht mehr.", x + 4, y + 8, b - 8, Farben.TEXT_GRAU);
            rolle.beenden(z, y);
            return;
        }
        y = koepfe(z, w, x, y, b);
        y = switch (w.stand()) {
            case ANGEBOT -> angebot(z, w, x, y, b);
            case ABGELEHNT, ZURUECKGEZOGEN, ABGELAUFEN, GEPLATZT -> vorbei(z, w, x, y, b);
            case WARTET -> wartet(z, w, x, y, b);
            case LAEUFT -> brett(z, w, x, y, b);
            default -> ergebnis(z, w, x, y, b);
        };
        rolle.beenden(z, y + 6);
    }

    // ------------------------------------------------------------------ Kopf

    private int koepfe(Zeichner z, Wette w, int x, int y, int b) {
        Freund f = Relay.freund(w.mit);
        BrettSpiel brett = w.spiel().brett();
        boolean laeuft = w.stand() == Wette.Stand.LAEUFT;
        int kb = b / 2 - 3;
        kopf(z, w, x, y, kb, "Du", Minecraft.getInstance().getUser().getProfileId(), Relay.ichSkin(), w.ichBin(), brett, laeuft && w.ichBinDran());
        kopf(z, w, x + b - kb, y, kb, w.mit, f == null ? null : f.uuid(), f == null ? null : f.skin(), 3 - w.ichBin(), brett, laeuft && !w.ichBinDran());
        y += 31;
        String s = w.einsatz() > 0 ? "Einsatz " + Bezahlbefehl.betrag(w.einsatz()) : "Nur zum Spaß";
        int pb = z.font.width(s) + 16;
        z.rund(z.x + (z.b - pb) / 2f, y, pb, 14, 7, w.einsatz() > 0 ? 0xFF4A3A10 : Farben.FLAECHE);
        z.textMitte(s, z.x + z.b / 2, y + 3, w.einsatz() > 0 ? Bausteine.GELB : Farben.TEXT_GRAU);
        return y + 20;
    }

    private static void kopf(Zeichner z, Wette w, int x, int y, int b, String name, UUID uuid, String skin, int spieler, BrettSpiel brett, boolean dran) {
        Bausteine.karte(z, x, y, b, 26, dran ? Farben.FLAECHE_HELL : Farben.FLAECHE);
        if (dran) {
            z.rund(x, y + 24, b, 2, 1f, Bausteine.GELB);
        }
        Bitmoji.kopf(z, uuid, skin, x + 5, y + 5, 16, 0);
        z.text(z.gekuerzt(name, b - 44), x + 25, y + 9, Farben.TEXT);
        if (brett != null) {
            BrettBild.stein(z, brett.art(), x + b - 11, y + 13, w.spiel().brettNummer(spieler));
        } else {
            z.kreis(x + b - 11, y + 13, 4, WettBild.farbe(spieler));
        }
    }

    // ------------------------------------------------------------------ Vor dem Spiel

    private int angebot(Zeichner z, Wette w, int x, int y, int b) {
        long rest = Math.max(0, Wette.ANGEBOT_MS - (System.currentTimeMillis() - w.erstellt));
        WettBild.symbol(z, w.wettArt(), z.x + z.b / 2f, y + 24, 21);
        y += 54;
        if (w.gastgeber) {
            z.textMitte("Warte auf " + z.gekuerzt(w.mit, 80) + " …", z.x + z.b / 2, y, Farben.TEXT);
            z.textKleinMitte("Das Angebot gilt noch " + zeit(rest), z.x + z.b / 2, y + 12, 0.85f, Farben.TEXT_GRAU);
            y += 28;
            return knopf(z, x, y, b, "Zurückziehen", Farben.FLAECHE, Farben.ROT, () -> Wetten.ablehnen(w));
        }
        z.textMitte(z.gekuerzt(w.mit, 70) + " fordert dich heraus", z.x + z.b / 2, y, Farben.TEXT);
        z.textKleinMitte("Noch " + zeit(rest), z.x + z.b / 2, y + 12, 0.85f, Farben.TEXT_GRAU);
        y += 24;
        if (w.wettArt() == WettArt.SSP) {
            y = WettNeuSeite.wahl(z, rolle, x, y, b, wahl, i -> wahl = i);
        }
        y = WettNeuSeite.warnung(z, w.mit, w.einsatz(), x, y, b);
        String nein = Wetten.hindernis(w.mit, w.einsatz(), w.sid);
        if (nein == null && w.wettArt() == WettArt.SSP && wahl < 0) {
            nein = "Wähle zuerst. " + w.mit + " hat sich schon festgelegt.";
        }
        if (nein != null) {
            y = Bausteine.absatz(z, nein, x + 2, y, b - 4, Bausteine.ORANGE) + 4;
        } else if (w.einsatz() > 0) {
            y = Bausteine.absatz(z, "Verlierst du, zahlt dein Handy von selbst " + Bezahlbefehl.betrag(w.einsatz()) + " an " + w.mit + ".", x + 2, y, b - 4,
                    Farben.TEXT_GRAU) + 4;
        }
        boolean geht = nein == null;
        y = knopf(z, x, y, b, w.einsatz() > 0 ? "Annehmen um " + Bezahlbefehl.betrag(w.einsatz()) : "Annehmen", geht ? Farben.GRUEN : Farben.FLAECHE,
                geht ? Farben.WEISS : Farben.TEXT_GRAU, () -> {
                    if (geht && Wetten.annehmen(w, Math.max(0, wahl))) {
                        ton("tropfen");
                    }
                });
        y = knopf(z, x, y, b, "Anderer Betrag", Farben.FLAECHE_HELL, Farben.TEXT, () -> {
            HandyIntegration.zurueck();
            HandyIntegration.oeffnen(new WettNeuSeite(w.wettArt(), w.mit, w.sid));
        });
        return knopf(z, x, y, b, "Ablehnen", Farben.FLAECHE, Farben.ROT, () -> Wetten.ablehnen(w));
    }

    private int vorbei(Zeichner z, Wette w, int x, int y, int b) {
        WettBild.symbol(z, w.wettArt(), z.x + z.b / 2f, y + 24, 21);
        z.textMitte(Wetten.stand(w), z.x + z.b / 2, y + 56, Farben.TEXT_GRAU);
        y += 74;
        if (w.stand() == Wette.Stand.GEPLATZT && Wette.hat(w.meine, 'X')) {
            y = Bausteine.absatz(z, "Das Handy von " + w.mit + " hat das Ergebnis nicht gezeigt. Kommt es in den nächsten Minuten doch noch, zählt es.", x + 2, y - 2, b - 4,
                    Farben.TEXT_GRAU) + 4;
        }
        return knopf(z, x, y, b, "Neues Angebot", Farben.BLAU, Farben.WEISS, () -> nochmal(w));
    }

    private int wartet(Zeichner z, Wette w, int x, int y, int b) {
        Bausteine.laden(z, z.x + z.b / 2, y + 26, Bausteine.GELB);
        z.textMitte("Es wird ausgelost …", z.x + z.b / 2, y + 48, Farben.TEXT);
        y += 66;
        if (Wetten.haengt(w)) {
            y = Bausteine.absatz(z, "Das Handy von " + w.mit + " antwortet nicht. Solange das Ergebnis fehlt, schuldet keiner etwas.", x + 2, y, b - 4,
                    Bausteine.ORANGE) + 4;
            y = knopf(z, x, y, b, "Wette auflösen", Farben.FLAECHE, Farben.ROT, () -> Wetten.aufloesen(w));
        }
        return y;
    }

    // ------------------------------------------------------------------ Brett

    private int brett(Zeichner z, Wette w, int x, int y, int b) {
        WettSpiel s = w.spiel();
        boolean dran = w.ichBinDran();
        z.textMitte(dran ? "Du bist dran" : z.gekuerzt(w.mit, 90) + " ist dran", z.x + z.b / 2, y, dran ? Farben.TEXT : Farben.TEXT_GRAU);
        y = bild.zeichnen(z, s.brett(), s.brettNummer(w.ichBin()), x, y + 13, b, dran, zug -> {
            if (Wetten.ziehen(w, zug)) {
                frage = null;
                ton("tropfen");
            }
        }) + 8;
        if (dran) {
            long rest = Math.max(0, Wetten.ZUG_MS - (System.currentTimeMillis() - w.zugSeit));
            z.textMitte("Noch " + zeit(rest) + " für deinen Zug", z.x + z.b / 2, y, rest < 2 * 60_000 ? Farben.ROT : Farben.TEXT_GRAU);
        } else if (jetzt() - w.zeit > Wetten.ZUG_MS + 30_000) {
            y = Bausteine.absatz(z, "Die Zeit von " + w.mit + " ist um. Meldet sich das Handy wieder, hast du gewonnen.", x + 2, y, b - 4, Bausteine.ORANGE) - 10;
        } else {
            z.textMitte("Du bekommst eine Mitteilung", z.x + z.b / 2, y, Farben.TEXT_GRAU);
        }
        y += 14;
        if (!Relay.angemeldet()) {
            y = Bausteine.absatz(z, "Keine Verbindung. Dein Zug geht raus, sobald sie wieder da ist.", x + 2, y, b - 4, Bausteine.ORANGE) + 4;
        }
        return sicher(z, x, y, b, "Aufgeben", w.einsatz() > 0 ? "Aufgeben und " + Bezahlbefehl.betrag(w.einsatz()) + " zahlen?" : "Wirklich aufgeben?",
                () -> Wetten.aufgeben(w));
    }

    // ------------------------------------------------------------------ Ergebnis

    private int ergebnis(Zeichner z, Wette w, int x, int y, int b) {
        WettSpiel s = w.spiel();
        long jetzt = System.currentTimeMillis();
        if (s.brett() != null) {
            y = bild.zeichnen(z, s.brett(), s.brettNummer(w.ichBin()), x, y, b, false, i -> { }) + 8;
            merken(w);
        } else {
            if (start == 0) {
                start = w.gesehen ? jetzt - 60_000 : jetzt;
            }
            long ms = jetzt - start;
            y = WettBild.auslosen(z, w, x, y, b, ms) + 6;
            if (ms < WettBild.DAUER_MS) {
                return y;
            }
            merken(w);
        }
        Wette.Stand st = w.stand();
        boolean gewonnen = st == Wette.Stand.GEWONNEN;
        boolean gleich = st == Wette.Stand.UNENTSCHIEDEN;
        String text = gleich ? "Unentschieden" : gewonnen ? "Du hast gewonnen!" : "Du hast verloren";
        Bausteine.karte(z, x, y, b, w.einsatz() > 0 ? 34 : 22, gleich ? Farben.FLAECHE : gewonnen ? 0xFF16452A : 0xFF4A1C1C);
        z.textMitte(text, z.x + z.b / 2, y + 7, Farben.WEISS);
        if (w.einsatz() > 0) {
            z.textMitte(gleich ? "Keiner zahlt" : (gewonnen ? "+" : "−") + Bezahlbefehl.betrag(w.einsatz()), z.x + z.b / 2, y + 20,
                    gleich ? Farben.TEXT_GRAU : gewonnen ? 0xFF6EE79A : 0xFFFF9A94);
        }
        y += w.einsatz() > 0 ? 39 : 27;
        String warum = Wette.hat(w.meine, 'T') ? "Deine Zeit war um." : Wette.hat(w.seine, 'T') ? "Die Zeit von " + w.mit + " war um."
                : Wette.hat(w.meine, 'G') ? "Du hast aufgegeben." : Wette.hat(w.seine, 'G') ? w.mit + " hat aufgegeben." : null;
        if (warum != null) {
            z.textMitte(z.gekuerzt(warum, b), z.x + z.b / 2, y, Farben.TEXT_GRAU);
            y += 13;
        }
        if (w.einsatz() > 0 && !gleich) {
            y = gewonnen ? bekomme(z, w, x, y, b) : zahle(z, w, x, y, b);
        }
        if (s.brett() == null) {
            Bausteine.kleinMitte(z, z.x + z.b / 2, y + 1, b, 0.72f, Farben.TEXT_GRAU, "Von beiden Handys gelost und geprüft", "Gemeinsam gelost und geprüft");
            y += 12;
        }
        return knopf(z, x, y, b, "Revanche", Farben.BLAU, Farben.WEISS, () -> nochmal(w));
    }

    private int zahle(Zeichner z, Wette w, int x, int y, int b) {
        String betrag = Bezahlbefehl.betrag(w.einsatz());
        if (!w.ichSchulde()) {
            boolean wartet = Kasse.zahltGerade(w);
            y = Bausteine.absatz(z, Wette.hat(w.seine, 'E') ? w.mit + " sagt, es ist erledigt." : wartet ? "Dein Handy zahlt gerade …"
                    : "Bezahlt: " + betrag + " an " + w.mit + ".", x + 2, y, b - 4, wartet ? Farben.TEXT_GRAU : Farben.GRUEN) + 2;
            return antwort(z, w, x, y, b);
        }
        String hindernis = Kasse.hindernis(w);
        boolean kamNichtAn = Wette.hat(w.seine, 'N');
        if (kamNichtAn) {
            y = Bausteine.absatz(z, w.mit + " sagt, das Geld kam nicht an. Schau erst nach, ob es wirklich noch bei dir ist.", x + 2, y, b - 4, Bausteine.ORANGE) + 2;
        } else if (w.fehlschlag) {
            y = Bausteine.absatz(z, "Das Bezahlen ging nicht.", x + 2, y, b - 4, Bausteine.ORANGE) + 2;
        } else if (hindernis == null) {
            return Bausteine.absatz(z, "Dein Handy zahlt gleich " + betrag + " an " + w.mit + ".", x + 2, y, b - 4, Farben.TEXT_GRAU) + 4;
        }
        y = antwort(z, w, x, y, b);
        if (hindernis != null) {
            return Bausteine.absatz(z, "Offen: " + betrag + ". " + hindernis, x + 2, y, b - 4, Bausteine.ORANGE) + 4;
        }
        return sicher(z, x, y, b, betrag + " bezahlen", "Wirklich nochmal " + betrag + " zahlen?", () -> Kasse.zahlen(w));
    }

    private int bekomme(Zeichner z, Wette w, int x, int y, int b) {
        String betrag = Bezahlbefehl.betrag(w.einsatz());
        if (Wette.hat(w.meine, 'E')) {
            return Bausteine.absatz(z, "Erledigt.", x + 2, y, b - 4, Farben.TEXT_GRAU) + 4;
        }
        if (w.erSchuldet()) {
            y = Bausteine.absatz(z, Wette.hat(w.meine, 'N') ? w.mit + " weiß Bescheid, dass das Geld fehlt." : "Das Handy von " + w.mit + " zahlt dir " + betrag
                    + ", sobald ihr beide auf dem Server seid. Bis dahin könnt ihr nicht mehr um Geld spielen.", x + 2, y, b - 4, Farben.TEXT_GRAU) + 4;
            return sicher(z, x, y, b, "Schulden erlassen", "Auf " + betrag + " verzichten?", () -> Wetten.erledigt(w));
        }
        y = Bausteine.absatz(z, "Das Handy von " + w.mit + " sagt: " + betrag + " gezahlt. Schau nach, ob das Geld da ist.", x + 2, y, b - 4, Farben.GRUEN) + 2;
        return Wette.zahl(w.meine, 'N') >= Wette.MAX_MELDUNGEN ? y + 2 : sicher(z, x, y, b, "Geld nicht angekommen", "Wirklich nicht angekommen?", () -> Wetten.nichtAngekommen(w));
    }

    private static int antwort(Zeichner z, Wette w, int x, int y, int b) {
        return w.antwort == null ? y + 2 : Bausteine.absatz(z, "Server: „" + w.antwort + "“", x + 2, y, b - 4, Farben.TEXT_GRAU) + 4;
    }

    private void merken(Wette w) {
        if (!w.gesehen) {
            w.gesehen = true;
            Wetten.speichern();
            ton(w.stand() == Wette.Stand.GEWONNEN ? "glas" : "puls");
        }
    }

    private void nochmal(Wette w) {
        HandyIntegration.zurueck();
        HandyIntegration.oeffnen(new WettNeuSeite(w.wettArt(), w.mit));
    }

    // ------------------------------------------------------------------ Bausteine

    private int knopf(Zeichner z, int x, int y, int b, String text, int farbe, int schrift, Runnable aktion) {
        Bausteine.karte(z, x, y, b, 19, farbe);
        z.textMitte(z.gekuerzt(text, b - 8), x + b / 2, y + 6, schrift);
        rolle.klickbar(z, x, y, b, 19, aktion);
        return y + 23;
    }

    /** Knopf, der erst nachfragt. */
    private int sicher(Zeichner z, int x, int y, int b, String text, String rueckfrage, Runnable aktion) {
        boolean fragt = text.equals(frage);
        return knopf(z, x, y, b, fragt ? rueckfrage : text, fragt ? 0xFF4A1C1C : Farben.FLAECHE, fragt ? Farben.WEISS : Farben.ROT, () -> {
            frage = fragt ? null : text;
            if (fragt) {
                aktion.run();
            }
        });
    }

    private static long jetzt() {
        return System.currentTimeMillis();
    }

    private static String zeit(long ms) {
        long s = (ms + 999) / 1000;
        return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    private static void ton(String id) {
        try {
            Toene.spielen(id);
        } catch (RuntimeException ignored) {
            // Ton ist nicht wichtig
        }
    }

    @Override
    public boolean rad(double delta, HandyAnzeige anzeige) {
        return rolle.rad(delta);
    }

    /** Ist gerade diese Wette zu sehen? */
    static boolean offen(String sid) {
        return HandyMod.anzeige() != null && HandyMod.anzeige().offen() && HandyMod.anzeige().aktuelle() instanceof WettSeite s && s.sid.equals(sid);
    }
}
