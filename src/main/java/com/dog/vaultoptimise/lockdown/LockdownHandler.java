package com.dog.vaultoptimise.lockdown;

import com.dog.vaultoptimise.config.CommonConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber
public final class LockdownHandler {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean lockdownEnabled = false;

    private LockdownHandler() {
    }

    public static boolean isLockdownEnabled() {
        return lockdownEnabled;
    }

    public static void setLockdownEnabled(MinecraftServer server, boolean enabled) {
        lockdownEnabled = enabled;
        LOGGER.info("Lockdown has been {}.", enabled ? "enabled" : "disabled");
        if (enabled) {
            kickPlayers(server);
            server.getCommands().performCommand(server.createCommandSourceStack(), "say Server now in lockdown.");
        }
    }

    private static boolean isExempt(ServerPlayer player) {
        return CommonConfig.VALUES.exemptUsernames.get().contains(player.getName().getString());
    }

    private static void kickPlayers(MinecraftServer server) {
        List<ServerPlayer> players = new ArrayList<>(server.getPlayerList().getPlayers());
        for (ServerPlayer player : players) {
            if (isExempt(player) || player.hasDisconnected()) {
                continue;
            }
            player.connection.disconnect(new TextComponent("The server is now in lockdown. You have been kicked."));
            LOGGER.info("Kicked player: {}", player.getName().getString());
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!lockdownEnabled || !(event.getPlayer() instanceof ServerPlayer player) || isExempt(player)) {
            return;
        }
        player.connection.disconnect(new TextComponent("The server is currently in lockdown. No players are allowed to join."));
        LOGGER.info("Blocked player login attempt: {}", player.getName().getString());
    }
}
