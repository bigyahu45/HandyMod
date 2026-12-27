package de.ja45.handy.erweiterung.hand;

import de.ja45.handy.mod.Fassung;
import com.mojang.blaze3d.platform.InputConstants;
import de.ja45.handy.erweiterung.mixin.RezeptbuchZugriff;
import de.ja45.handy.erweiterung.ui.Maus;
import de.ja45.handy.erweiterung.webapp.KleinesFenster;
import de.ja45.handy.erweiterung.webapp.QuerHandy;
import de.ja45.handy.mod.HandyMod;
import de.ja45.handy.mod.ModEinstellungen;
import de.ja45.handy.mod.ui.Gehaeuse;
import de.ja45.handy.mod.ui.HandyAnzeige;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;

/**
 * Das Handy im Inventar (und in Truhen, Werkbank, Öfen …): Es steht flach neben dem Inventar und lässt sich
 * mit der Maus bedienen. Die Handy-Taste öffnet und schließt es auch hier.
 */
public final class InventarHandy {
    /** So weit ragt das aufgeklappte Rezeptbuch samt Reitern links über das Inventar hinaus. */
    private static final int REZEPTBUCH = 147 + 37;
    private static int x;
    private static int y;
    private static int b;
    private static int h;
    private static boolean gezeichnet;

    private InventarHandy() {
    }

    private static boolean mausDrauf;
    /** Der letzte Klick galt dem Handy: Dann gehört ihm auch das Loslassen. */
    private static boolean klickVerbraucht;

    public static void registrieren() {
        ScreenEvents.AFTER_INIT.register((mc, screen, breite, hoehe) -> {
            if (!(screen instanceof AbstractContainerScreen<?>)) {
                return;
            }
            Fassung.nachBildschirm(screen, (s, g, mx, my) -> {
                HandyAnzeige handy = HandyMod.anzeige();
                gezeichnet = false;
                KleinesFenster.zeichnen(g);
                if (handy == null || !handy.offen()) {
                    return;
                }
                platz(s);
                if (QuerHandy.zeichnen(handy, g, HandyMod.einstellungen(), x, y, b)) {
                    return;
                }
                HandHalter.gerade(handy, g, HandyMod.einstellungen(), x, y, b, mx, my);
                mausDrauf = mx >= x && mx < x + b && my >= y && my < y + h;
                gezeichnet = true;
            });
            klickVerbraucht = false;
            ScreenMouseEvents.allowMouseClick(screen).register((s, klick) -> {
                klickVerbraucht = klick(klick.x(), klick.y(), klick.button());
                return !klickVerbraucht;
            });
            // Sonst wirft das Inventar den Gegenstand an der Maus weg, sobald man die Taste über dem Handy loslässt
            ScreenMouseEvents.allowMouseRelease(screen).register((s, klick) -> {
                boolean handy = klickVerbraucht;
                klickVerbraucht = false;
                return !handy;
            });
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, hor, ver) -> {
                if (ueber(mx, my) || QuerHandy.ueber(mx, my)) {
                    HandyMod.anzeige().rad(ver);
                    return false;
                }
                return !KleinesFenster.rad(mx, my, ver);
            });
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, taste) -> {
                HandyAnzeige handy = HandyMod.anzeige();
                if (handy == null) {
                    return true;
                }
                boolean da = gezeichnet || QuerHandy.aktiv();
                if (HandyMod.taste().matches(taste) && !(da && handy.tippt())) {
                    handy.umschalten();
                    return false;
                }
                if (da && (handy.tippt() || handy.faengtTaste())) {
                    if (taste.key() == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE && !handy.tippt()) {
                        return true;
                    }
                    handy.taste(taste.key(), taste.modifiers(), false);
                    return false;
                }
                // Spiele im Handy: nur solange die Maus darauf zeigt, sonst gehören 1–9 und WASD dem Inventar
                return !(da && (mausDrauf || QuerHandy.aktiv() && mausAufQuer()) && de.ja45.handy.erweiterung.ui.TastenSpiel.verbraucht(taste.key(), taste.modifiers()));
            });
            ScreenKeyboardEvents.afterKeyRelease(screen).register((s, taste) -> de.ja45.handy.erweiterung.ui.TastenSpiel.GEHALTEN.remove(taste.key()));
        });
    }

    /** @return true, wenn der Klick dem Handy oder dem kleinen Video galt */
    private static boolean klick(double mx, double my, int knopf) {
        if (QuerHandy.ueber(mx, my)) {
            return knopf == InputConstants.MOUSE_BUTTON_RIGHT ? QuerHandy.rechtsklick(mx, my) : QuerHandy.klick(mx, my);
        }
        if (ueber(mx, my)) {
            if (knopf == InputConstants.MOUSE_BUTTON_RIGHT) {
                HandyMod.anzeige().zurueck();
            } else {
                HandyMod.anzeige().klick(mx, my);
            }
            return true;
        }
        if ((gezeichnet || QuerHandy.aktiv()) && HandyMod.anzeige().tippt()) {
            HandyMod.anzeige().aktuelle().fokusLoesen(); // daneben geklickt: Tasten gehören wieder dem Inventar
        }
        return knopf == InputConstants.MOUSE_BUTTON_LEFT && KleinesFenster.klick(mx, my);
    }

    private static boolean mausAufQuer() {
        double[] m = Maus.ort();
        return m != null && QuerHandy.ueber(m[0], m[1]);
    }

    /** Für Tests: Lage des Handys im Inventar {x, y, breite, höhe}, oder null. */
    public static int[] lage() {
        return gezeichnet ? new int[] {x, y, b, h} : null;
    }

    /** Vom Tastatur-Mixin: Zeichen ins Handy, wenn dort gerade geschrieben wird. */
    public static boolean zeichen(String text) {
        Minecraft mc = Minecraft.getInstance();
        HandyAnzeige handy = HandyMod.anzeige();
        if (!gezeichnet && !QuerHandy.aktiv() || handy == null || !(mc.gui.screen() instanceof AbstractContainerScreen<?>) || !handy.tippt()) {
            return false;
        }
        handy.zeichen(text);
        return true;
    }

    private static boolean ueber(double mx, double my) {
        return gezeichnet && mx >= x && mx < x + b && my >= y && my < y + h;
    }

    /**
     * Größe wie in der Hand, soweit neben dem Inventar Platz ist. Es steht auf der eingestellten Seite, außer dort ist es zu eng
     * und auf der anderen nicht; aufgeklapptes Rezeptbuch und Effekte bleiben frei.
     */
    private static void platz(Screen s) {
        AbstractContainerScreen<?> c = (AbstractContainerScreen<?>) s;
        int links = ((ContainerZugriff) c).handyErweiterung$links();
        int breite = ((ContainerZugriff) c).handyErweiterung$breite();
        int rechtsAb = links + breite + effekte(c, s.width - links - breite);
        int freiLinks = c instanceof AbstractRecipeBookScreen<?> r && ((RezeptbuchZugriff) r).handyErweiterung$buch().isVisible() ? links - REZEPTBUCH : links;
        int freiRechts = s.width - rechtsAb;
        ModEinstellungen e = HandyMod.einstellungen();
        float verhaeltnis = Gehaeuse.verhaeltnis(e.modell);
        int wunsch = Math.round(HandyAnzeige.hoehe(s.height, e) / verhaeltnis);
        int genug = Math.min(wunsch, 100) + 8;
        boolean rechts = "rechts".equals(e.position) ? freiRechts >= genug || freiRechts >= freiLinks : freiLinks < genug && freiRechts > freiLinks;
        int frei = rechts ? freiRechts : freiLinks;
        b = Math.max(60, Math.min(frei - 8, wunsch));
        h = Math.round(b * verhaeltnis);
        x = rechts ? rechtsAb + (freiRechts - b) / 2 : (freiLinks - b) / 2;
        x = Math.max(4, Math.min(s.width - b - 4, x));
        y = (s.height - h) / 2;
    }

    /** So viel Platz nimmt die Liste der Effekte rechts neben dem Inventar ein (wie Minecraft sie dort aufteilt). */
    private static int effekte(AbstractContainerScreen<?> c, int frei) {
        Minecraft mc = Minecraft.getInstance();
        if (!c.showsActiveEffects() || mc.player == null || mc.player.getActiveEffects().isEmpty() || frei < 34) {
            return 0;
        }
        if (frei < 122) {
            return 36; // nur die Symbole
        }
        int text = mc.player.getActiveEffects().stream().mapToInt(w -> mc.font.width(w.getEffect().value().getDisplayName())).max().orElse(0);
        return Math.max(120, text + 56);
    }

    /** Zugriff auf leftPos/imageWidth (Mixin-Accessor). */
    public interface ContainerZugriff {
        int handyErweiterung$links();

        int handyErweiterung$breite();
    }
}
