package com.dog.vaultoptimise.lockdown;

import com.dog.vaultoptimise.config.CommonConfig;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Lockdown refuses non-exempt logins in PlayerList.canPlayerLogin (before any player data is loaded, see
 * PlayerListMixin) and kicks non-exempt players when it is switched on. The state is kept in the config file.
 */
@Mod.EventBusSubscriber
public final class LockdownHandler {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String LOCKDOWN_LOGIN_MESSAGE = "The server is currently in lockdown. No players are allowed to join.";

    private LockdownHandler() {
    }

    public static boolean isLockdownEnabled() {
        return CommonConfig.VALUES.lockdownEnabled.get();
    }

    public static void setLockdownEnabled(MinecraftServer server, boolean enabled) {
        CommonConfig.VALUES.lockdownEnabled.set(enabled);
        CommonConfig.VALUES.lockdownEnabled.save();
        LOGGER.info("Lockdown has been {}.", enabled ? "enabled" : "disabled");
        if (enabled) {
            kickPlayers(server);
            server.getCommands().performCommand(server.createCommandSourceStack(), "say Server now in lockdown.");
        }
    }

    /**
     * Returns the refusal message for a login during lockdown, or null when the player may join.
     */
    @Nullable
    public static Component refuseLogin(MinecraftServer server, GameProfile profile) {
        if (!isLockdownEnabled() || isExempt(server, profile)) {
            return null;
        }
        LOGGER.info("Blocked player login attempt: {}", profile.getName());
        return new TextComponent(LOCKDOWN_LOGIN_MESSAGE);
    }

    private static boolean isExempt(MinecraftServer server, GameProfile profile) {
        LockdownExemptions exemptions = LockdownExemptions.parse(CommonConfig.VALUES.lockdownExemptUuids.get());
        return exemptions.isExempt(profile.getId(), server.getProfilePermissions(profile));
    }

    private static void kickPlayers(MinecraftServer server) {
        List<ServerPlayer> players = new ArrayList<>(server.getPlayerList().getPlayers());
        for (ServerPlayer player : players) {
            if (player.hasDisconnected() || isExempt(server, player.getGameProfile())) {
                continue;
            }
            player.connection.disconnect(new TextComponent("The server is now in lockdown. You have been kicked."));
            LOGGER.info("Kicked player: {}", player.getName().getString());
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        Component refusal = refuseLogin(player.getServer(), player.getGameProfile());
        if (refusal != null) {
            player.connection.disconnect(refusal);
        }
    }
}
