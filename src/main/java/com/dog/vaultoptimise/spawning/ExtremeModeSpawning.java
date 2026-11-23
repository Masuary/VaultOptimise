package com.dog.vaultoptimise.spawning;

import com.mojang.logging.LogUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class ExtremeModeSpawning {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ScheduledExecutorService SCHEDULER = Executors.newScheduledThreadPool(1);
    private static final int SPAWN_DURATION_SECONDS = 5;
    private static final long NIGHT_START_TIME = 13000L;
    private static final long NIGHT_END_TIME = 23000L;
    private static final long DAWN_END_TIME = 100L;
    private static final long TICKS_PER_DAY = 24000L;

    private static volatile boolean active = true;
    private static boolean spawningEnabled = false;
    private static boolean triggeredThisNight = false;

    private ExtremeModeSpawning() {
    }

    public static boolean toggleActive() {
        active = !active;
        return active;
    }

    public static void start() {
        SCHEDULER.scheduleAtFixedRate(ExtremeModeSpawning::checkNight, 0, 1, TimeUnit.SECONDS);
    }

    private static void checkNight() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        ServerLevel overworld = server.getLevel(Level.OVERWORLD);
        if (overworld == null) return;

        long timeOfDay = overworld.getDayTime() % TICKS_PER_DAY;
        boolean isNight = timeOfDay >= NIGHT_START_TIME && timeOfDay <= NIGHT_END_TIME;
        if (timeOfDay <= DAWN_END_TIME) {
            triggeredThisNight = false;
        }
        if (isNight && !triggeredThisNight) {
            triggeredThisNight = true;
            LOGGER.info("Night has started - Triggering spawn cycle");
            openSpawnWindow(server);
        } else if (!isNight) {
            triggeredThisNight = false;
        }
    }

    private static void openSpawnWindow(MinecraftServer server) {
        if (!active || spawningEnabled) return;
        server.getCommands().performCommand(server.createCommandSourceStack(), "gamerule doMobSpawning true");
        spawningEnabled = true;
        LOGGER.info("Enabled mob spawning");
        SCHEDULER.schedule(() -> {
            server.getCommands().performCommand(server.createCommandSourceStack(), "gamerule doMobSpawning false");
            spawningEnabled = false;
            LOGGER.info("Disabled mob spawning");
        }, SPAWN_DURATION_SECONDS, TimeUnit.SECONDS);
    }
}
