package de.ja45.handy.mod;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLMouse;

/**
 * Tasten und Maustasten seit Minecraft 26.3: Das Spiel benutzt SDL statt GLFW, damit haben alle Tasten andere Nummern
 * (Escape 41 statt 256, linke Maustaste 1 statt 0). Überall gelten die Nummern aus {@link InputConstants}.
 */
public final class Tastatur {
    /** Eigene Kennung für „keine Taste“ (die Nummern des Spiels sind nie negativ). */
    public static final int KEINE = -1;

    /** Maustasten, die ein Test gedrückt hält (die echte Maus kann er nicht bewegen). */
    private static volatile int testMaus;

    private Tastatur() {
    }

    /** Für Tests. */
    public static void testMaus(int knopf, boolean unten) {
        int bit = 1 << knopf - 1;
        testMaus = unten ? testMaus | bit : testMaus & ~bit;
    }

    /** Ist die Taste gerade wirklich gedrückt? */
    public static boolean unten(int taste) {
        return taste > 0 && InputConstants.isKeyDown(taste);
    }

    /** Ist die Maustaste gerade wirklich gedrückt? */
    public static boolean mausUnten(int knopf) {
        return knopf > 0 && ((SDLMouse.SDL_GetMouseState(null, null) | testMaus) & 1 << knopf - 1) != 0;
    }

    public static boolean enter(int taste) {
        return taste == InputConstants.KEY_RETURN || taste == InputConstants.KEY_NUMPADENTER;
    }

    /** Strg oder (auf dem Mac) Befehl. */
    public static boolean strg(int mods) {
        return (mods & (InputConstants.MOD_CONTROL | InputConstants.MOD_SUPER)) != 0;
    }

    /** Umschalt, Strg, Alt oder Windows/Befehl, links oder rechts. */
    public static boolean zusatztaste(int taste) {
        return zusatzBit(taste) != 0;
    }

    /** 1 Umschalt, 2 Strg, 4 Alt, 8 Windows/Befehl, 0 = keine Zusatztaste. */
    public static int zusatzBit(int taste) {
        return switch (taste) {
            case InputConstants.KEY_LSHIFT, InputConstants.KEY_RSHIFT -> 1;
            case InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL -> 2;
            case InputConstants.KEY_LALT, InputConstants.KEY_RALT -> 4;
            case InputConstants.KEY_LGUI, InputConstants.KEY_RGUI -> 8;
            default -> 0;
        };
    }

    /** Zusatztasten eines Ereignisses (das Spiel trennt links und rechts) als 1 Umschalt, 2 Strg, 4 Alt, 8 Windows/Befehl. */
    public static int zusatzBits(int mods) {
        return ((mods & InputConstants.MOD_SHIFT) != 0 ? 1 : 0) | ((mods & InputConstants.MOD_CONTROL) != 0 ? 2 : 0)
                | ((mods & InputConstants.MOD_ALT) != 0 ? 4 : 0) | ((mods & InputConstants.MOD_SUPER) != 0 ? 8 : 0);
    }

    /** Alle gerade gedrückten Zusatztasten, gezählt wie in {@link #zusatzBits}. */
    public static int zusatzUnten() {
        int bits = 0;
        for (int t = InputConstants.KEY_LCONTROL; t <= InputConstants.KEY_RGUI; t++) {
            if (unten(t)) {
                bits |= zusatzBit(t);
            }
        }
        return bits;
    }
}
