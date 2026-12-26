package de.ja45.handy.erweiterung.mixin;

import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Font.class)
public interface FontZugriff {
    @Accessor("provider")
    Font.Provider handyErweiterung$quelle();
}
