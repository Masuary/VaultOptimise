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
 * thread from the server tick; the doMobSpawning value it found is restored when the mode is switched off and
 * when the server stops.
 */
public final class ExtremeModeSpawning {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int CHECK_INTERVAL_TICKS = 20;
    private static final int SPAWN_WINDOW_TICKS = 5 * 20;

    private static boolean started = false;
    private static boolean active = true;
    private static NightSpawnTrigger nightTrigger = new NightSpawnTrigger();
    private static int spawnWindowEndTick = -1;
    private static Boolean ruleValueBeforeExtremeMode = null;

    private ExtremeModeSpawning() {
    }

    public static void start() {
        started = true;
        active = true;
        nightTrigger = new NightSpawnTrigger();
        spawnWindowEndTick = -1;
        ruleValueBeforeExtremeMode = null;
    }

    public static boolean isStarted() {
        return started;
    }

    public static boolean toggleActive(MinecraftServer server) {
        active = !active;
        if (!active) {
            restoreGameRule(server);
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
        restoreGameRule(event.getServer());
        started = false;
    }

    private static void setMobSpawning(MinecraftServer server, boolean enabled) {
        GameRules.BooleanValue rule = server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        if (ruleValueBeforeExtremeMode == null) {
            ruleValueBeforeExtremeMode = rule.get();
        }
        rule.set(enabled, server);
    }

    private static void restoreGameRule(MinecraftServer server) {
        spawnWindowEndTick = -1;
        if (ruleValueBeforeExtremeMode == null) return;
        server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(ruleValueBeforeExtremeMode, server);
        LOGGER.info("Restored doMobSpawning to {}", ruleValueBeforeExtremeMode);
        ruleValueBeforeExtremeMode = null;
    }
}
