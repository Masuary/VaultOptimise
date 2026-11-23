package com.dog.vaultoptimise.spawning;

import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

/**
 * Extreme mode: natural mob spawning only during a short wave at the start of each night. Runs on the server
 * thread from the server tick. While it is active doMobSpawning is false outside the waves; switching it off or
 * stopping the server sets doMobSpawning back to true, so a server without extreme mode spawns normally.
 */
public final class ExtremeModeSpawning {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int CHECK_INTERVAL_TICKS = 20;
    private static final int SPAWN_WINDOW_TICKS = 5 * 20;

    private static boolean started = false;
    private static boolean active = false;
    private static NightSpawnTrigger nightTrigger = new NightSpawnTrigger();
    private static int spawnWindowEndTick = -1;

    private ExtremeModeSpawning() {
    }

    public static void start(MinecraftServer server) {
        started = true;
        activate(server);
    }

    public static boolean isStarted() {
        return started;
    }

    public static boolean toggleActive(MinecraftServer server) {
        if (active) {
            deactivate(server);
        } else {
            activate(server);
        }
        return active;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !active) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        int tick = server.getTickCount();
        if (spawnWindowEndTick >= 0 && tick >= spawnWindowEndTick) {
            setMobSpawning(server, false);
            spawnWindowEndTick = -1;
            LOGGER.info("Disabled mob spawning");
        }
        if (tick % CHECK_INTERVAL_TICKS != 0) return;

        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld != null && nightTrigger.shouldTrigger(overworld.getDayTime()) && spawnWindowEndTick < 0) {
            LOGGER.info("Night has started - Triggering spawn cycle");
            setMobSpawning(server, true);
            spawnWindowEndTick = tick + SPAWN_WINDOW_TICKS;
            LOGGER.info("Enabled mob spawning");
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        deactivate(event.getServer());
        started = false;
    }

    private static void activate(MinecraftServer server) {
        active = true;
        nightTrigger = new NightSpawnTrigger();
        spawnWindowEndTick = -1;
        setMobSpawning(server, false);
    }

    private static void deactivate(MinecraftServer server) {
        if (!active) return;
        active = false;
        spawnWindowEndTick = -1;
        setMobSpawning(server, true);
        LOGGER.info("Extreme mode off: doMobSpawning set back to true");
    }

    private static void setMobSpawning(MinecraftServer server, boolean enabled) {
        server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(enabled, server);
    }
}
