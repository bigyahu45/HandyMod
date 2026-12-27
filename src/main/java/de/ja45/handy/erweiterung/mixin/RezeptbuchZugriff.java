package de.ja45.handy.erweiterung.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractRecipeBookScreen.class)
public interface RezeptbuchZugriff {
    @Accessor("recipeBookComponent")
    RecipeBookComponent<?> handyErweiterung$buch();
}
