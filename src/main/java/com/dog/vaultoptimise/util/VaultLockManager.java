package com.dog.vaultoptimise.util;

import com.dog.vaultoptimise.VaultOptimise;
import com.dog.vaultoptimise.config.ServerConfig;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VaultLockManager {
    private static final String SPARK_MOD_ID = "spark";
    private static final String SPARK_CLASS = "me.lucko.spark.api.Spark";
    private static final String SPARK_PROVIDER_CLASS = "me.lucko.spark.api.SparkProvider";
    private static final String TICKS_PER_SECOND_WINDOW_CLASS =
            "me.lucko.spark.api.statistic.StatisticWindow$TicksPerSecond";
    private static final String DOUBLE_STATISTIC_CLASS =
            "me.lucko.spark.api.statistic.types.DoubleStatistic";
    private static final String TPS_WINDOW = "SECONDS_10";

    private static final Map<UUID, Long> LAST_VAULT_LOCKED_MESSAGE_TIME = new ConcurrentHashMap<>();
    private static final long MESSAGE_INTERVAL_MS = 5000L;
    private static boolean loggedSparkAvailable = false;
    private static boolean loggedSparkFailure = false;

    private VaultLockManager() {
    }

    public enum BlockReason {
        NONE,
        MANUAL,
        LOW_TPS
    }

    public static boolean isManualVaultLockEnabled() {
        return ServerConfig.CONFIG_VALUES.manualVaultLock.get();
    }

    public static void setManualVaultLockEnabled(boolean enabled) {
        ServerConfig.CONFIG_VALUES.manualVaultLock.set(enabled);
        ServerConfig.CONFIG_VALUES.manualVaultLock.save();
    }

    public static boolean isTpsVaultGuardEnabled() {
        return ServerConfig.CONFIG_VALUES.tpsVaultGuard.get();
    }

    public static void setTpsVaultGuardEnabled(boolean enabled) {
        ServerConfig.CONFIG_VALUES.tpsVaultGuard.set(enabled);
        ServerConfig.CONFIG_VALUES.tpsVaultGuard.save();
    }

    public static double getTpsVaultGuardThreshold() {
        return ServerConfig.CONFIG_VALUES.tpsVaultGuardThreshold.get();
    }

    public static TpsSnapshot getCurrentTpsSnapshot(@Nullable MinecraftServer server) {
        TpsSnapshot sparkSnapshot = getSparkTpsSnapshot();
        if (sparkSnapshot != null) {
            return sparkSnapshot;
        }

        return getMinecraftTpsSnapshot(server);
    }

    public static void setTpsVaultGuardThreshold(double threshold) {
        ServerConfig.CONFIG_VALUES.tpsVaultGuardThreshold.set(threshold);
        ServerConfig.CONFIG_VALUES.tpsVaultGuardThreshold.save();
    }

    public static boolean isVaultAccessBlocked(Level level) {
        return getBlockReason(level.getServer()) != BlockReason.NONE;
    }

    public static BlockReason getBlockReason(@Nullable MinecraftServer server) {
        if (isManualVaultLockEnabled()) {
            return BlockReason.MANUAL;
        }

        if (isTpsVaultGuardEnabled() && getCurrentTpsSnapshot(server).tps() < getTpsVaultGuardThreshold()) {
            return BlockReason.LOW_TPS;
        }

        return BlockReason.NONE;
    }

    public static double getCurrentTps(@Nullable MinecraftServer server) {
        return getCurrentTpsSnapshot(server).tps();
    }

    private static TpsSnapshot getSparkTpsSnapshot() {
        if (!ModList.get().isLoaded(SPARK_MOD_ID)) {
            return null;
        }

        try {
            ClassLoader classLoader = VaultLockManager.class.getClassLoader();
            Object spark = Class.forName(SPARK_PROVIDER_CLASS, false, classLoader)
                    .getMethod("get")
                    .invoke(null);

            Class<?> sparkClass = Class.forName(SPARK_CLASS, false, classLoader);
            Object tpsStatistic = sparkClass.getMethod("tps").invoke(spark);
            if (tpsStatistic == null) {
                return null;
            }

            double tps = pollSparkTps(classLoader, tpsStatistic);
            if (!Double.isFinite(tps) || tps < 0.0D) {
                return null;
            }

            if (!loggedSparkAvailable) {
                VaultOptimise.LOGGER.info("Using Spark {} TPS for vault TPS guard", TPS_WINDOW);
                loggedSparkAvailable = true;
            }
            return new TpsSnapshot(Math.min(tps, 20.0D), "spark");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            if (!loggedSparkFailure) {
                VaultOptimise.LOGGER.warn("Spark is installed but TPS metrics are unavailable; falling back to Minecraft tick time: {}",
                        exception.getMessage());
                loggedSparkFailure = true;
            }
            return null;
        }
    }

    private static double pollSparkTps(ClassLoader classLoader, Object tpsStatistic)
            throws ReflectiveOperationException {
        Object window = enumConstant(classLoader, TICKS_PER_SECOND_WINDOW_CLASS, TPS_WINDOW);
        Method poll = Class.forName(DOUBLE_STATISTIC_CLASS, false, classLoader)
                .getMethod("poll", Enum.class);
        Object value = poll.invoke(tpsStatistic, window);
        return ((Number) value).doubleValue();
    }

    private static Object enumConstant(ClassLoader classLoader, String className, String constantName)
            throws ReflectiveOperationException {
        Class<?> enumClass = Class.forName(className, false, classLoader);
        Object[] constants = enumClass.getEnumConstants();
        if (constants == null) {
            throw new NoSuchFieldException(className + " is not an enum");
        }

        for (Object constant : constants) {
            if (constant instanceof Enum<?> enumValue && enumValue.name().equals(constantName)) {
                return constant;
            }
        }

        throw new NoSuchFieldException(className + "." + constantName);
    }

    private static TpsSnapshot getMinecraftTpsSnapshot(@Nullable MinecraftServer server) {
        if (server == null) {
            return new TpsSnapshot(20.0D, "minecraft");
        }

        double meanTickTime = server.getAverageTickTime();
        if (meanTickTime <= 0.0D) {
            return new TpsSnapshot(20.0D, "minecraft");
        }

        return new TpsSnapshot(Math.min(1000.0D / meanTickTime, 20.0D), "minecraft");
    }

    public static void notifyBlocked(ServerPlayer player, @Nullable MinecraftServer server, boolean openingPortal) {
        long now = System.currentTimeMillis();
        UUID playerUuid = player.getUUID();
        long lastSent = LAST_VAULT_LOCKED_MESSAGE_TIME.getOrDefault(playerUuid, 0L);
        if (now - lastSent < MESSAGE_INTERVAL_MS) {
            return;
        }

        LAST_VAULT_LOCKED_MESSAGE_TIME.put(playerUuid, now);
        Component message = Component.nullToEmpty(getBlockedMessage(server, openingPortal))
                .copy().withStyle(style -> style.withColor(TextColor.fromRgb(0xAAAAAA)));
        player.sendMessage(message, ChatType.GAME_INFO, playerUuid);
        player.sendMessage(message, ChatType.CHAT, playerUuid);

        VaultOptimise.LOGGER.warn(
                "Denying vault {} for {} - {}",
                openingPortal ? "opening" : "entry",
                player.getName().getString(),
                getReasonSummary(server)
        );
    }

    public static String getReasonSummary(@Nullable MinecraftServer server) {
        BlockReason reason = getBlockReason(server);
        if (reason == BlockReason.MANUAL) {
            return "vaults are manually locked";
        }

        if (reason == BlockReason.LOW_TPS) {
            TpsSnapshot tps = getCurrentTpsSnapshot(server);
            return String.format(Locale.ROOT, "%s TPS %.2f is below %.2f", tps.source(), tps.tps(), getTpsVaultGuardThreshold());
        }

        return "vaults are unlocked";
    }

    private static String getBlockedMessage(@Nullable MinecraftServer server, boolean openingPortal) {
        BlockReason reason = getBlockReason(server);
        if (reason == BlockReason.LOW_TPS) {
            TpsSnapshot tps = getCurrentTpsSnapshot(server);
            String action = openingPortal ? "opening new vaults" : "entering new vaults";
            String suffix = openingPortal ? " Your crystal was not consumed." : " Try again when server performance improves.";
            return String.format(
                    Locale.ROOT,
                    "Temporarily paused %s: server TPS is %.2f below the %.2f limit.%s",
                    action,
                    tps.tps(),
                    getTpsVaultGuardThreshold(),
                    suffix
            );
        }

        if (openingPortal) {
            return "Vaults are currently locked. Your crystal was not consumed.";
        }

        return "Vaults are currently locked, you may not enter at this time.";
    }

    public record TpsSnapshot(double tps, String source) {
    }
}
