package de.ja45.handy.mod;

import com.mojang.blaze3d.platform.TextInputManager;
import de.ja45.handy.mod.ui.AnpassenScreen;
import de.ja45.handy.mod.ui.BedienScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

/**
 * Seit Minecraft 26.3 kommen getippte Zeichen nur an, solange die Texteingabe eingeschaltet ist. Die Textfelder des Spiels
 * machen das selbst, die Felder im Handy nicht: Hier wird sie eingeschaltet, solange im Handy geschrieben wird.
 */
final class Texteingabe {
    private static final Object HANDY = new Object();
    private static boolean an;

    private Texteingabe() {
    }

    /** Pro Spieltick. Ein Bildschirmwechsel schaltet die Eingabe ab, deshalb wird sie jedes Mal neu verlangt. */
    static void tick(Minecraft mc) {
        TextInputManager eingabe = mc.textInputManager();
        Screen screen = mc.gui.screen();
        boolean schreibt = screen instanceof AnpassenScreen a ? a.schreibt()
                : (screen instanceof BedienScreen || screen instanceof AbstractContainerScreen<?>) && HandyMod.anzeige().tippt();
        if (schreibt) {
            eingabe.startTextInput(HANDY);
        } else if (an) {
            if (screen != null && screen.getFocused() instanceof EditBox feld && feld.canConsumeInput()) {
                eingabe.startTextInput(feld); // z. B. die Suche im Kreativ-Inventar: dort geht es weiter
            } else {
                eingabe.stopTextInput(HANDY);
            }
        }
        an = schreibt;
    }
}
