package de.ja45.handy.mod;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import de.ja45.handy.mod.ui.AnpassenScreen;

public final class ModMenuEinbindung implements ModMenuApi {
   public ConfigScreenFactory<?> getModConfigScreenFactory() {
      return AnpassenScreen::new;
   }
}
