package de.ja45.handy.erweiterung.test;

import com.mojang.authlib.GameProfile;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ScoreHolderArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.MinecraftServer;

/** Was echte Server haben und der Testserver nicht: Geld mit /pay und andere Spieler in der Tab-Liste. */
public final class TestServer {
    /** „Name Betrag“ in der Reihenfolge der Zahlungen. */
    public static final List<String> GEZAHLT = new CopyOnWriteArrayList<>();
    public static final AtomicInteger GELD = new AtomicInteger(1000);

    private TestServer() {
    }

    static void registrieren() {
        CommandRegistrationCallback.EVENT.register((d, c, u) -> d.register(Commands.literal("pay")
                // ein Wort und eine Zahl: Die Argumente dafür heißen je nach Minecraft-Version anders, dieses gibt es überall
                .then(Commands.argument("wer", ScoreHolderArgument.scoreHolder()).then(Commands.argument("betrag", ScoreHolderArgument.scoreHolder()).executes(x -> {
                    String[] teile = x.getInput().split(" ");
                    String wer = teile[1];
                    int b = Integer.parseInt(teile[2]);
                    if (GELD.get() < b) {
                        x.getSource().sendSystemMessage(Component.literal("§cDu hast nicht genug Geld."));
                        return 0;
                    }
                    GELD.addAndGet(-b);
                    GEZAHLT.add(wer + " " + b);
                    x.getSource().sendSystemMessage(Component.literal("Du hast " + b + " $ an " + wer + " gezahlt. Neues Guthaben: " + GELD.get() + " $"));
                    return 1;
                })))));
    }

    /** Ein Spieler, der nur in der Tab-Liste steht. */
    public static void inTabListe(MinecraftServer server, String name) {
        UUID id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        FakePlayer p = FakePlayer.get(server.overworld(), new GameProfile(id, name));
        server.getPlayerList().broadcastAll(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(p)));
    }
}
