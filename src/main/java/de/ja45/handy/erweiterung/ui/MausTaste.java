package de.ja45.handy.erweiterung.ui;

import de.ja45.handy.mod.Tastatur;
import com.mojang.blaze3d.platform.InputConstants;

/** Zustand der Maustasten, aus den Maus-Ereignissen des Spiels (funktioniert auch im Spieltest). */
public final class MausTaste {
    private static volatile boolean links;
    private static volatile int zusatz = -1;

    private MausTaste() {
    }

    public static void melden(int taste, int aktion) {
        if (taste == InputConstants.MOUSE_BUTTON_LEFT) {
            links = aktion != InputConstants.RELEASE;
        } else if (taste != InputConstants.MOUSE_BUTTON_RIGHT && aktion == InputConstants.PRESS) {
            zusatz = taste;
        }
    }

    /** Zuletzt gedrückte Mittel- oder Seitentaste (2, 4, 5 …) seit dem letzten Aufruf, sonst -1. Für die Tastenbelegung. */
    public static int zusatzNehmen() {
        int t = zusatz;
        zusatz = -1;
        return t;
    }

    /** true, solange die linke Maustaste gedrückt ist. */
    public static boolean links() {
        if (links) {
            return true;
        }
        return Tastatur.mausUnten(InputConstants.MOUSE_BUTTON_LEFT);
    }
}
