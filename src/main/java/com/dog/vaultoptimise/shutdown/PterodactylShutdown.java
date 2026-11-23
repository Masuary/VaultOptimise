package com.dog.vaultoptimise.shutdown;

import com.mojang.logging.LogUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class PterodactylShutdown extends AbstractAppender {

    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();
    private static final int EXIT_DELAY_SECONDS = 5;
    private static final ScheduledExecutorService EXIT_SCHEDULER = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "VaultOptimise-PterodactylShutdown");
        thread.setDaemon(true);
        return thread;
    });

    private boolean shuttingDown = false;

    private PterodactylShutdown() {
        super("VaultOptimiseLogListener", null, null, true, Property.EMPTY_ARRAY);
    }

    public static void register() {
        Logger rootLogger = (Logger) LogManager.getRootLogger();
        PterodactylShutdown listener = new PterodactylShutdown();
        rootLogger.addAppender(listener);
        listener.start();
    }

    @Override
    public void append(LogEvent event) {
        String message = event.getMessage().getFormattedMessage();

        if (event.getLoggerName().contains("net.minecraft.server.MinecraftServer") && message.contains("Stopping server")) {
            LOGGER.warn("Stopping server detected");
            shuttingDown = true;
        }

        if (shuttingDown && message.contains("All dimensions are saved")) {
            LOGGER.warn("Instance will shut down in {} seconds.", EXIT_DELAY_SECONDS);
            EXIT_SCHEDULER.schedule(PterodactylShutdown::exitProcess, EXIT_DELAY_SECONDS, TimeUnit.SECONDS);
        }
    }

    private static void exitProcess() {
        LOGGER.warn("Stopping instance.");
        LOGGER.warn("Forcing process termination. PID: {}", ProcessHandle.current().pid());
        System.exit(0);
    }
}
