package de.ja45.handy.erweiterung.spiele.blockblast;

import de.ja45.handy.erweiterung.integration.HandyIntegration;
import de.ja45.handy.erweiterung.ui.Bausteine;
import de.ja45.handy.erweiterung.ui.TastenSpiel;
import de.ja45.handy.mod.ui.Farben;
import de.ja45.handy.mod.ui.HandyAnzeige;
import de.ja45.handy.mod.ui.Zeichner;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import com.mojang.blaze3d.platform.InputConstants;

/**
 * Block Blast auf dem Handy.
 *
 * Bedienung: Teil unten antippen (auswählen), dann auf das Feld tippen, oder das Teil gleich aufs Feld ziehen. Die
 * Vorschau zeigt, wo das Teil landet und welche Linien verschwinden. Tastatur: 1–3 wählen, Pfeiltasten bewegen, Enter/Leertaste setzt.
 */
public final class BlockBlastSeite implements TastenSpiel {
    /** Spielfarben 1..7 (Index 0 ungenutzt). */
    static final int[] FARBE = {0, 0xFFFF4D5E, 0xFFFF9F1C, 0xFFFFD23F, 0xFF3DDC84, 0xFF2EC4F1, 0xFF4D7CFE, 0xFFB05CFF};
    private static final int HINTERGRUND_OBEN = 0xFF1B2656;
    private static final int HINTERGRUND_UNTEN = 0xFF0E1533;
    private static final int BRETT = 0xFF141C42;
    private static final int ZELLE_LEER = 0xFF222D63;
    private static final int GOLD = 0xFFFFC83D;

    private record Effekt(String text, int farbe, long start, int x, int y, float skala) {
    }

    private final long[] gesetztUm = new long[BlockBlastSpiel.GROESSE * BlockBlastSpiel.GROESSE];
    private final List<Effekt> effekte = new ArrayList<>();
    private int[] geleert;
    private long geleertUm;
    private long rundeUm = System.currentTimeMillis();
    private long vorbeiSeit;
    private long neuBestaetigenBis;

    private int auswahl = -1;
    private int vorschauZeile = -1;
    private int vorschauSpalte = -1;
    private boolean tastaturModus;
    private int cursorZeile = 3;
    private int cursorSpalte = 3;
    private int letzteMausX;
    private int letzteMausY;
    /** Ziehen aus der Ablage: Platz des Teils beim Drücken (−1 = daneben) und ob die Maus sich schon bewegt hat. */
    private boolean mausWarUnten;
    private int zugTeil = -1;
    private boolean gezogen;
    private int zugX;
    private int zugY;

    public BlockBlastSeite() {
        auswahlNachZug();
    }

    @Override
    public void zeichnen(Zeichner z, HandyAnzeige anzeige) {
        BlockBlastSpiel spiel = BlockBlast.spiel();
        long jetzt = System.currentTimeMillis();
        Bausteine.frame();

        // Hintergrund (zweifarbig) und Kopfzeile der HandyMod
        z.rechteck(z.x, z.y, z.b, z.h / 2, HINTERGRUND_OBEN);
        z.rechteck(z.x, z.y + z.h / 2, z.b, z.h - z.h / 2, HINTERGRUND_UNTEN);
        int y = z.y + z.kopf("", HandyIntegration::zurueck) + 3;

        // Rekord links, "Neu" rechts
        int x = z.x + Bausteine.RAND;
        int b = z.b - 2 * Bausteine.RAND;
        int rekord = spiel.rekord();
        z.text("Rekord " + rekord, x + 2, y + 3, GOLD);
        boolean best = jetzt < neuBestaetigenBis;
        String neu = best ? "Sicher?" : "Neu";
        int nb = Bausteine.pillenBreite(z, neu);
        Bausteine.pille(z, x + b - nb, y, neu, best ? Farben.ROT : 0x40FFFFFF, Farben.WEISS, () -> {
            if (spiel.vorbei() || spiel.punkte() == 0 || System.currentTimeMillis() < neuBestaetigenBis) {
                neuesSpiel();
            } else {
                neuBestaetigenBis = System.currentTimeMillis() + 2500;
            }
        });
        y += 16;

        // Große Punktzahl, zählt hoch
        float angezeigt = Bausteine.animiert("bb:punkte", spiel.punkte(), 10f);
        String punkte = String.valueOf(Math.round(angezeigt));
        mitte(z, punkte, z.x + z.b / 2, y, 2.2f, Farben.WEISS);
        y += 22;

        // Brett: so groß wie möglich, aber Platz für die drei Teile lassen
        int ablage = 78;
        int platz = Math.min(b, z.y + z.h - y - ablage - 8);
        int zelle = Math.max(8, (platz - 6) / BlockBlastSpiel.GROESSE);
        int brett = zelle * BlockBlastSpiel.GROESSE + 6;
        int bx = z.x + (z.b - brett) / 2;
        int by = y;
        brettZeichnen(z, spiel, bx, by, zelle, jetzt);
        y += brett + 8;

        // Ablage mit den drei Teilen
        ablageZeichnen(z, spiel, x, y, b, ablage - 4, jetzt);
        teilZiehen(z, spiel, x, y, b, ablage - 4, bx + 3, by + 3, zelle);

        // Schwebende Texte
        effekteZeichnen(z, jetzt);

        // Spielende
        if (spiel.vorbei()) {
            if (vorbeiSeit == 0) {
                vorbeiSeit = jetzt;
            }
            vorbeiZeichnen(z, spiel, bx, by, brett, jetzt);
        } else {
            vorbeiSeit = 0;
        }
    }

    // ------------------------------------------------------------------ Brett

    private void brettZeichnen(Zeichner z, BlockBlastSpiel spiel, int bx, int by, int zelle, long jetzt) {
        int n = BlockBlastSpiel.GROESSE;
        int brett = zelle * n + 6;
        letzteBrettMitteX = bx + brett / 2;
        letzteBrettMitteY = by + brett / 2 - 10;
        z.rund(bx, by, brett, brett, 8f, BRETT);
        int ox = bx + 3;
        int oy = by + 3;

        // Vorschau bestimmen (Maus oder Tastatur)
        vorschauZeile = -1;
        vorschauSpalte = -1;
        BlockBlastSpiel.Teil teil = auswahl >= 0 ? spiel.teil(auswahl) : null;
        boolean ueberBrett = z.ueber(ox, oy, zelle * n, zelle * n);
        if (z.mausX != letzteMausX || z.mausY != letzteMausY) {
            letzteMausX = z.mausX;
            letzteMausY = z.mausY;
            if (ueberBrett) {
                tastaturModus = false; // wer die Maus bewegt, zielt wieder mit ihr
            }
        }
        if (teil != null && !spiel.vorbei()) {
            int mz;
            int ms;
            if (ueberBrett && !tastaturModus) {
                mz = (z.mausY - oy) / zelle;
                ms = (z.mausX - ox) / zelle;
                cursorZeile = mz;
                cursorSpalte = ms;
            } else {
                mz = cursorZeile;
                ms = cursorSpalte;
            }
            if (ueberBrett || tastaturModus) {
                vorschauAn(teil.form(), mz, ms);
            }
        }
        boolean vorschauOk = teil != null && vorschauZeile >= 0 && spiel.passt(teil.form(), vorschauZeile, vorschauSpalte);
        boolean[] leuchten = new boolean[n * n];
        if (vorschauOk) {
            List<List<Integer>> voll = spiel.wuerdeLeeren(teil.form(), vorschauZeile, vorschauSpalte);
            for (int r : voll.get(0)) {
                for (int s = 0; s < n; s++) {
                    leuchten[r * n + s] = true;
                }
            }
            for (int s : voll.get(1)) {
                for (int r = 0; r < n; r++) {
                    leuchten[r * n + s] = true;
                }
            }
        }

        // Zellen
        for (int r = 0; r < n; r++) {
            for (int s = 0; s < n; s++) {
                int cx = ox + s * zelle;
                int cy = oy + r * zelle;
                int f = spiel.feld(r, s);
                if (f == 0) {
                    z.rund(cx + 1, cy + 1, zelle - 2, zelle - 2, 2.5f, ZELLE_LEER);
                } else {
                    long t = gesetztUm[r * n + s];
                    float pop = t == 0 ? 1f : Math.min(1f, (jetzt - t) / 160f);
                    float skala = 0.7f + 0.3f * ease(pop);
                    int farbe = leuchten[r * n + s] ? Zeichner.heller(FARBE[f]) : FARBE[f];
                    block(z, cx, cy, zelle, skala, farbe, 0xFF);
                }
            }
        }

        // Vorschau des ausgewählten Teils
        if (teil != null && vorschauZeile >= 0) {
            for (int[] c : teil.form().zellen()) {
                int cx = ox + (vorschauSpalte + c[1]) * zelle;
                int cy = oy + (vorschauZeile + c[0]) * zelle;
                if (vorschauOk) {
                    block(z, cx, cy, zelle, 1f, FARBE[teil.farbe()], 0x90);
                } else if (spiel.feld(vorschauZeile + c[0], vorschauSpalte + c[1]) == 0) {
                    z.rund(cx + 2, cy + 2, zelle - 4, zelle - 4, 2f, Farben.mitAlpha(Farben.ROT, 0x70));
                }
            }
            if (vorschauOk) {
                for (int k = 0; k < leuchten.length; k++) {
                    if (leuchten[k] && spiel.feld(k / n, k % n) == 0 && !teil.form().belegt(k / n - vorschauZeile, k % n - vorschauSpalte)) {
                        z.rund(ox + (k % n) * zelle + 1, oy + (k / n) * zelle + 1, zelle - 2, zelle - 2, 2.5f, 0x30FFFFFF);
                    }
                }
            }
        }

        // Verschwindende Blöcke
        if (geleert != null) {
            float t = (jetzt - geleertUm) / 380f;
            if (t >= 1f) {
                geleert = null;
            } else {
                for (int k = 0; k < geleert.length; k++) {
                    if (geleert[k] == 0) {
                        continue;
                    }
                    int cx = ox + (k % n) * zelle;
                    int cy = oy + (k / n) * zelle;
                    float verz = Math.min(1f, Math.max(0f, t * 1.3f - ((k % n) + (k / n)) * 0.015f));
                    int alpha = (int) (255 * (1f - verz));
                    if (alpha > 8) {
                        int farbe = verz < 0.25f ? Farben.WEISS : FARBE[geleert[k]];
                        block(z, cx, cy, zelle, 1f - 0.5f * verz, farbe, alpha);
                    }
                }
            }
        }

        // Klick aufs Brett = Teil setzen
        if (!spiel.vorbei()) {
            z.klickbar(ox, oy, zelle * n, zelle * n, () -> {
                tastaturModus = false;
                BlockBlastSpiel.Teil t = auswahl >= 0 ? spiel.teil(auswahl) : null;
                if (t != null && ueberBrett) {
                    // Die Vorschau kann noch von den Pfeiltasten stammen: gesetzt wird dort, wo geklickt wurde
                    vorschauAn(t.form(), (z.mausY - oy) / zelle, (z.mausX - ox) / zelle);
                }
                setzenAnVorschau();
            });
        }
    }

    /** Vorschau so legen, dass die Mitte des Teils auf diesem Feld liegt, aber nichts über den Rand ragt. */
    private void vorschauAn(Form f, int zeile, int spalte) {
        vorschauZeile = klemmen(zeile - (f.hoehe() - 1) / 2, 0, BlockBlastSpiel.GROESSE - f.hoehe());
        vorschauSpalte = klemmen(spalte - (f.breite() - 1) / 2, 0, BlockBlastSpiel.GROESSE - f.breite());
    }

    /** Teil mit gedrückter Maustaste aus der Ablage aufs Brett ziehen; losgelassen wird es dort gesetzt, wo die Vorschau liegt. */
    private void teilZiehen(Zeichner z, BlockBlastSpiel spiel, int x, int y, int b, int h, int ox, int oy, int zelle) {
        boolean unten = de.ja45.handy.mod.Tastatur.mausUnten(InputConstants.MOUSE_BUTTON_LEFT);
        boolean gueltig = z.mausX >= 0 && z.mausY >= 0;
        if (unten && !mausWarUnten) {
            int platz = gueltig && z.ueber(x, y, b, h) ? Math.min(2, (z.mausX - x) / (b / 3)) : -1;
            zugTeil = platz >= 0 && spiel.teil(platz) != null && !spiel.vorbei() ? platz : -1;
            gezogen = false;
            zugX = z.mausX;
            zugY = z.mausY;
        }
        if (unten && zugTeil >= 0 && gueltig && !gezogen && Math.abs(z.mausX - zugX) + Math.abs(z.mausY - zugY) > 6) {
            gezogen = true;
            auswahl = zugTeil;
            tastaturModus = false;
        }
        BlockBlastSpiel.Teil t = gezogen && zugTeil >= 0 ? spiel.teil(zugTeil) : null;
        boolean ueberBrett = z.ueber(ox, oy, zelle * BlockBlastSpiel.GROESSE, zelle * BlockBlastSpiel.GROESSE);
        if (t != null && unten && gueltig && !ueberBrett) {
            Form f = t.form();
            for (int[] c : f.zellen()) {
                block(z, z.mausX - f.breite() * zelle / 2 + c[1] * zelle, z.mausY - f.hoehe() * zelle / 2 + c[0] * zelle, zelle, 1f, FARBE[t.farbe()], 0xC0);
            }
        }
        if (!unten && mausWarUnten) {
            if (t != null && ueberBrett) {
                vorschauAn(t.form(), (z.mausY - oy) / zelle, (z.mausX - ox) / zelle);
                setzenAnVorschau();
            }
            zugTeil = -1;
            gezogen = false;
        }
        mausWarUnten = unten;
    }

    /** Ein Block mit Glanz oben und Schatten unten. */
    private static void block(Zeichner z, int x, int y, int groesse, float skala, int farbe, int alpha) {
        int s = Math.max(2, Math.round((groesse - 2) * skala));
        int px = x + 1 + (groesse - 2 - s) / 2;
        int py = y + 1 + (groesse - 2 - s) / 2;
        int a = Math.max(0, Math.min(255, alpha));
        z.rund(px, py, s, s, 2.5f, Farben.mitAlpha(dunkler(farbe), a));
        z.rund(px, py, s, s - Math.max(1, s / 7), 2.5f, Farben.mitAlpha(farbe, a));
        if (s >= 6) {
            z.rund(px + 2, py + 1.5f, s - 4, Math.max(1, s / 4f), 1.5f, Farben.mitAlpha(Zeichner.heller(farbe), a * 3 / 5));
        }
    }

    private static int dunkler(int farbe) {
        int r = (int) (((farbe >> 16) & 255) * 0.62f);
        int g = (int) (((farbe >> 8) & 255) * 0.62f);
        int b = (int) ((farbe & 255) * 0.62f);
        return (farbe & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ Ablage

    private void ablageZeichnen(Zeichner z, BlockBlastSpiel spiel, int x, int y, int b, int h, long jetzt) {
        int slotB = b / 3;
        float rein = Bausteine.einblenden(rundeUm, 260);
        for (int i = 0; i < 3; i++) {
            int sx = x + i * slotB;
            BlockBlastSpiel.Teil t = spiel.teil(i);
            boolean gewaehlt = i == auswahl && t != null;
            boolean ueber = z.ueber(sx + 2, y, slotB - 4, h);
            if (gewaehlt) {
                z.rund(sx + 2, y, slotB - 4, h, 9f, 0x40FFFFFF);
            } else if (ueber && t != null) {
                z.rund(sx + 2, y, slotB - 4, h, 9f, 0x1EFFFFFF);
            }
            if (t == null) {
                continue;
            }
            Form f = t.form();
            boolean setzbar = spiel.setzbar(i);
            int zelle = Math.min(gewaehlt ? 14 : 12, Math.min((slotB - 12) / f.breite(), (h - 12) / f.hoehe()));
            int fb = zelle * f.breite();
            int fh = zelle * f.hoehe();
            int fx = sx + (slotB - fb) / 2;
            int fy = y + (h - fh) / 2 + Math.round((1f - rein) * 14);
            int alpha = setzbar ? 0xFF : 0x55;
            for (int[] c : f.zellen()) {
                block(z, fx + c[1] * zelle, fy + c[0] * zelle, zelle, 1f, FARBE[t.farbe()], alpha);
            }
            final int index = i;
            z.klickbar(sx + 2, y, slotB - 4, h, () -> {
                auswahl = auswahl == index ? -1 : index;
            });
        }
    }

    // ------------------------------------------------------------------ Effekte

    private void effekteZeichnen(Zeichner z, long jetzt) {
        Iterator<Effekt> it = effekte.iterator();
        while (it.hasNext()) {
            Effekt e = it.next();
            float t = (jetzt - e.start()) / 1000f;
            if (t >= 1f) {
                it.remove();
                continue;
            }
            int alpha = (int) (255 * Math.min(1f, (1f - t) * 2.2f));
            int dy = Math.round(-22 * ease(t));
            float skala = e.skala() * (t < 0.12f ? 0.7f + 0.3f * (t / 0.12f) : 1f);
            mitte(z, e.text(), e.x(), e.y() + dy, skala, Farben.mitAlpha(e.farbe(), Math.max(0, alpha)));
        }
    }

    private void vorbeiZeichnen(Zeichner z, BlockBlastSpiel spiel, int bx, int by, int brett, long jetzt) {
        float t = Bausteine.einblenden(vorbeiSeit, 400);
        z.rund(bx, by, brett, brett, 8f, Farben.mitAlpha(0xFF0A0F26, (int) (0xD8 * t)));
        int cx = bx + brett / 2;
        int cy = by + brett / 2 - 30 + Math.round((1f - t) * 10);
        int a = (int) (255 * t);
        boolean rekord = spiel.neuerRekord();
        mitte(z, rekord ? "Neuer Rekord!" : "Keine Züge mehr", cx, cy, 1.2f, Farben.mitAlpha(rekord ? GOLD : Farben.WEISS, a));
        mitte(z, String.valueOf(spiel.punkte()), cx, cy + 16, 2.2f, Farben.mitAlpha(Farben.WEISS, a));
        mitte(z, "Rekord " + spiel.rekord(), cx, cy + 40, 1f, Farben.mitAlpha(GOLD, a));
        if (t > 0.6f) {
            int kb = Math.min(brett - 40, 90);
            int ky = cy + 54;
            z.knopf(cx - kb / 2, ky, kb, 18, "Nochmal", Farben.BLAU, this::neuesSpiel);
        }
    }

    // ------------------------------------------------------------------ Aktionen

    private void setzenAnVorschau() {
        BlockBlastSpiel spiel = BlockBlast.spiel();
        if (auswahl < 0 || vorschauZeile < 0 || spiel.vorbei()) {
            return;
        }
        BlockBlastSpiel.Teil teil = spiel.teil(auswahl);
        if (teil == null) {
            return;
        }
        int zeile = vorschauZeile;
        int spalte = vorschauSpalte;
        BlockBlastSpiel.Zug zug = spiel.setzen(auswahl, zeile, spalte);
        if (zug == null) {
            return;
        }
        long jetzt = System.currentTimeMillis();
        for (int[] c : teil.form().zellen()) {
            gesetztUm[(zeile + c[0]) * BlockBlastSpiel.GROESSE + spalte + c[1]] = jetzt;
        }
        if (zug.linien() > 0) {
            geleert = zug.geleerteFarben();
            geleertUm = jetzt;
        }
        // Texte über dem Brett
        int mx = letzteBrettMitteX;
        int my = letzteBrettMitteY;
        effekte.add(new Effekt("+" + zug.punkte(), Farben.WEISS, jetzt, mx, my, 1.4f));
        if (zug.feldLeer()) {
            effekte.add(new Effekt("Feld leer!", GOLD, jetzt + 80, mx, my - 22, 1.5f));
        } else if (zug.linien() >= 3) {
            effekte.add(new Effekt("Unglaublich!", GOLD, jetzt + 80, mx, my - 22, 1.4f));
        } else if (zug.linien() == 2) {
            effekte.add(new Effekt("Super!", 0xFF8EF0C8, jetzt + 80, mx, my - 22, 1.3f));
        }
        if (zug.linien() > 0 && zug.combo() >= 2) {
            effekte.add(new Effekt("Combo ×" + zug.combo(), 0xFFFF9F1C, jetzt + 160, mx, my + 18, 1.2f));
        }
        if (zug.neueRunde()) {
            rundeUm = jetzt;
        }
        auswahlNachZug();
        BlockBlast.speichern();
    }

    private int letzteBrettMitteX;
    private int letzteBrettMitteY;

    private void auswahlNachZug() {
        BlockBlastSpiel spiel = BlockBlast.spiel();
        auswahl = -1;
        if (spiel == null) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            if (spiel.teil(i) != null && spiel.setzbar(i)) {
                auswahl = i;
                return;
            }
        }
    }

    private void neuesSpiel() {
        BlockBlast.neuesSpiel();
        java.util.Arrays.fill(gesetztUm, 0);
        geleert = null;
        effekte.clear();
        rundeUm = System.currentTimeMillis();
        neuBestaetigenBis = 0;
        auswahlNachZug();
    }

    // ------------------------------------------------------------------ Tastatur

    @Override
    public boolean taste(int taste, int mods, HandyAnzeige anzeige) {
        BlockBlastSpiel spiel = BlockBlast.spiel();
        if (taste >= InputConstants.KEY_1 && taste <= InputConstants.KEY_3) {
            int i = taste - InputConstants.KEY_1;
            if (spiel.teil(i) != null) {
                auswahl = i;
                tastaturModus = true;
            }
            return true;
        }
        int dz = 0;
        int ds = 0;
        switch (taste) {
            case InputConstants.KEY_UP -> dz = -1;
            case InputConstants.KEY_DOWN -> dz = 1;
            case InputConstants.KEY_LEFT -> ds = -1;
            case InputConstants.KEY_RIGHT -> ds = 1;
            case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER, InputConstants.KEY_SPACE -> {
                if (spiel.vorbei()) {
                    neuesSpiel();
                } else {
                    tastaturModus = true;
                    setzenAnVorschau();
                }
                return true;
            }
            default -> {
                return false;
            }
        }
        tastaturModus = true;
        cursorZeile = klemmen(cursorZeile + dz, 0, BlockBlastSpiel.GROESSE - 1);
        cursorSpalte = klemmen(cursorSpalte + ds, 0, BlockBlastSpiel.GROESSE - 1);
        return true;
    }

    // ------------------------------------------------------------------ Hilfen

    /** Zentrierter Text in beliebiger Größe. */
    private void mitte(Zeichner z, String text, int cx, int y, float skala, int farbe) {
        int w = Math.round(z.font.width(text) * skala);
        Bausteine.textSkaliert(z, text, cx - w / 2, y, skala, farbe);
    }

    private static int klemmen(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    /** Für Tests: Teil auswählen und an Stelle setzen, als hätte man getippt. */
    public boolean testSetzen(int teil, int zeile, int spalte) {
        auswahl = teil;
        vorschauZeile = zeile;
        vorschauSpalte = spalte;
        int vorher = BlockBlast.spiel().punkte();
        setzenAnVorschau();
        return BlockBlast.spiel().punkte() != vorher;
    }
}
