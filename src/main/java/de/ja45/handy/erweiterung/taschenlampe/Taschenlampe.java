package de.ja45.handy.erweiterung.taschenlampe;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.Vec3;

/**
 * Taschenlampe: ein Lichtkegel in Blickrichtung, nur auf deinem Bildschirm (wie Mods mit „dynamischem Licht“).
 * Sie hellt Blöcke so auf wie eine Fackel in der Hand – Licht-Level bis 14, nach 20 Blöcken aus. Durch Wände
 * schaut man damit nicht: beleuchtet wird nur, was man sowieso sehen kann.
 *
 * Technisch: Beim Erzeugen der Chunk-Modelle wird das Blocklicht erhöht ({@link #licht}); bei Bewegung werden
 * die betroffenen Abschnitte neu gebaut (höchstens alle 100 ms).
 */
public final class Taschenlampe {
    public static final double REICHWEITE = 20;
    private static final double KEGEL = Math.cos(Math.toRadians(26));
    private static final double KEGEL_RAND = Math.cos(Math.toRadians(34));
    private static final double KEGEL_BREITE = Math.tan(Math.toRadians(34));
    /** So weit leuchtet sie auch nach hinten und zur Seite. */
    private static final double STREULICHT = 2.2;
    /** Schrittweite entlang des Strahls. */
    private static final double SCHRITT = 1;
    /** Zuschlag in Blöcken: Ein Block färbt auch seine Nachbarn, und zwischen zwei Schritten darf keine Lücke bleiben. */
    private static final double RAND = 2.5;

    /** Unveränderlicher Zustand für die Render-Threads. */
    record Kegel(double x, double y, double z, double dx, double dy, double dz) {
    }

    private static volatile Kegel kegel;
    private static boolean an;
    private static Kegel zuletztGebaut;
    private static long zuletztMs;

    private Taschenlampe() {
    }

    public static boolean an() {
        return an;
    }

    public static void umschalten() {
        setzen(!an);
    }

    public static void setzen(boolean wert) {
        if (an == wert) {
            return;
        }
        an = wert;
        Kegel alt = kegel;
        if (!an) {
            kegel = null;
            neuBauen(alt, null);
            zuletztGebaut = null;
        } else {
            aktualisieren(true);
        }
        try {
            de.ja45.handy.mod.Toene.spielen("tippen");
        } catch (RuntimeException ignored) {
            // Ton ist nicht wichtig
        }
    }

    /** Jeden Client-Tick. */
    public static void tick() {
        if (an) {
            if (Minecraft.getInstance().player == null) {
                an = false;
                kegel = null;
                return;
            }
            aktualisieren(false);
        }
    }

    private static void aktualisieren(boolean sofort) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            return;
        }
        Vec3 auge = p.getEyePosition();
        Vec3 blick = p.getViewVector(1f);
        Kegel neu = new Kegel(auge.x, auge.y, auge.z, blick.x, blick.y, blick.z);
        kegel = neu;
        long jetzt = System.currentTimeMillis();
        Kegel alt = zuletztGebaut;
        boolean bewegt = alt == null || Math.abs(alt.x - neu.x) + Math.abs(alt.y - neu.y) + Math.abs(alt.z - neu.z) > 0.6
                || alt.dx * neu.dx + alt.dy * neu.dy + alt.dz * neu.dz < Math.cos(Math.toRadians(4));
        if (bewegt && (sofort || jetzt - zuletztMs > 100)) {
            neuBauen(alt, neu);
            zuletztGebaut = neu;
            zuletztMs = jetzt;
        }
    }

    /** Licht-Level der Taschenlampe an einer Stelle (0–14). Wird von Render-Threads aufgerufen. */
    public static int licht(BlockPos pos) {
        Kegel k = kegel;
        if (k == null) {
            return 0;
        }
        return licht(k, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    static int licht(Kegel k, double px, double py, double pz) {
        double vx = px - k.x;
        double vy = py - k.y;
        double vz = pz - k.z;
        double d2 = vx * vx + vy * vy + vz * vz;
        if (d2 > REICHWEITE * REICHWEITE) {
            return 0;
        }
        double d = Math.sqrt(d2);
        if (d < STREULICHT) {
            return 10; // Streulicht direkt um dich herum
        }
        double cos = (vx * k.dx + vy * k.dy + vz * k.dz) / d;
        if (cos < KEGEL_RAND) {
            return 0;
        }
        double rand = cos >= KEGEL ? 1 : (cos - KEGEL_RAND) / (KEGEL - KEGEL_RAND);
        double staerke = 14 * rand * (1 - Math.pow(d / REICHWEITE, 1.6));
        return (int) Math.max(0, Math.min(14, Math.round(staerke)));
    }

    /** Setzt das Blocklicht im gepackten Licht-Wert höher, falls die Lampe heller ist. */
    public static int anwenden(int gepackt, BlockPos pos) {
        int lampe = licht(pos);
        if (lampe <= 0) {
            return gepackt;
        }
        int block = (gepackt >> 4) & 0xF;
        if (lampe <= block) {
            return gepackt;
        }
        return (gepackt & ~0xF0) | (lampe << 4);
    }

    /** Markiert alle Abschnitte im alten und neuen Kegel zum Neubau. */
    private static void neuBauen(Kegel alt, Kegel neu) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.levelRenderer == null || mc.level == null) {
            return;
        }
        java.util.Set<Long> erledigt = new java.util.HashSet<>();
        for (Kegel k : new Kegel[] {alt, neu}) {
            if (k == null) {
                continue;
            }
            int r = (int) Math.ceil(REICHWEITE / 16) + 1;
            int sx = SectionPos.blockToSectionCoord(k.x);
            int sy = SectionPos.blockToSectionCoord(k.y);
            int sz = SectionPos.blockToSectionCoord(k.z);
            for (int x = sx - r; x <= sx + r; x++) {
                for (int y = sy - r; y <= sy + r; y++) {
                    for (int z = sz - r; z <= sz + r; z++) {
                        if (!erledigt.add(SectionPos.asLong(x, y, z)) || !betroffen(k, x, y, z)) {
                            continue;
                        }
                        mc.levelExtractor.setSectionDirty(x, y, z);
                    }
                }
            }
        }
    }

    /**
     * Ändert die Lampe in diesem Abschnitt etwas? Der Kegel wird dafür mit Kugeln entlang des Strahls ausgefüllt; jeder
     * Abschnitt zu viel kostet beim Umsehen Leistung, weil er mehrmals pro Sekunde neu gebaut wird.
     */
    static boolean betroffen(Kegel k, int sx, int sy, int sz) {
        if (beruehrt(k.x, k.y, k.z, STREULICHT + RAND, sx, sy, sz)) {
            return true;
        }
        for (double t = SCHRITT; t < REICHWEITE + SCHRITT; t += SCHRITT) {
            if (beruehrt(k.x + k.dx * t, k.y + k.dy * t, k.z + k.dz * t, t * KEGEL_BREITE + RAND, sx, sy, sz)) {
                return true;
            }
        }
        return false;
    }

    private static boolean beruehrt(double x, double y, double z, double radius, int sx, int sy, int sz) {
        double vx = x - Math.max(sx * 16, Math.min(sx * 16 + 16, x));
        double vy = y - Math.max(sy * 16, Math.min(sy * 16 + 16, y));
        double vz = z - Math.max(sz * 16, Math.min(sz * 16 + 16, z));
        return vx * vx + vy * vy + vz * vz <= radius * radius;
    }
}
