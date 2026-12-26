package de.ja45.handy.mod;

import de.ja45.handy.kern.Sitzung;
import java.util.UUID;
import net.minecraft.client.Minecraft;

final class MinecraftSitzung implements Sitzung {
   public String name() {
      return Minecraft.getInstance().getUser().getName();
   }

   public UUID uuid() {
      return Minecraft.getInstance().getUser().getProfileId();
   }

   public void beitreten(String serverId) throws Exception {
      Minecraft mc = Minecraft.getInstance();
      mc.services().sessionService().joinServer(mc.getUser().getProfileId(), mc.getUser().getAccessToken(), serverId);
   }
}
