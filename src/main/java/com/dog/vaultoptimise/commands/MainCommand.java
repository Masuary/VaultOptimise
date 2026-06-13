package com.dog.vaultoptimise.commands;

import com.dog.vaultoptimise.util.VaultLockManager;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.Command;
import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import com.dog.vaultoptimise.events.LockdownHandler;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.concurrent.TimeUnit;

@Mod.EventBusSubscriber
public class MainCommand {

    private static final Logger LOGGER = LogUtils.getLogger();

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("vaultoptimise")
                .requires(source -> source.hasPermission(2)) // Requires permission level 2
                .then(Commands.literal("lockdown")
                        .executes(MainCommand::toggleLockdown))
                .then(Commands.literal("lockvaults")
                        .executes(MainCommand::lockVaults))
                .then(Commands.literal("vaulttpsguard")
                        .executes(MainCommand::vaultTpsGuardStatus)
                        .then(Commands.literal("status")
                                .executes(MainCommand::vaultTpsGuardStatus))
                        .then(Commands.literal("enabled")
                                .then(Commands.argument("enabled", BoolArgumentType.bool())
                                        .executes(context -> setVaultTpsGuardEnabled(context, BoolArgumentType.getBool(context, "enabled")))))
                        .then(Commands.literal("threshold")
                                .then(Commands.argument("tps", DoubleArgumentType.doubleArg(1.0D, 20.0D))
                                        .executes(MainCommand::setVaultTpsGuardThreshold))))
        );
    }

    // ** // ** // ** //
    // ** // ** // ** //
    // ** COMMANDS ** //
    // ** // ** // ** //
    // ** // ** // ** //

    private static int lockVaults(CommandContext<CommandSourceStack> context) {
        boolean vaultsLocked = !VaultLockManager.isManualVaultLockEnabled();
        VaultLockManager.setManualVaultLockEnabled(vaultsLocked);
        context.getSource().sendSuccess(
                new TextComponent("Vaults have been " + (vaultsLocked ? "locked" : "unlocked") + "."),
                true
        );
        return Command.SINGLE_SUCCESS;
    }

    private static int vaultTpsGuardStatus(CommandContext<CommandSourceStack> context) {
        VaultLockManager.TpsSnapshot currentTps = VaultLockManager.getCurrentTpsSnapshot(context.getSource().getServer());
        double threshold = VaultLockManager.getTpsVaultGuardThreshold();
        boolean enabled = VaultLockManager.isTpsVaultGuardEnabled();
        boolean blocking = VaultLockManager.getBlockReason(context.getSource().getServer()) == VaultLockManager.BlockReason.LOW_TPS;

        context.getSource().sendSuccess(
                new TextComponent(String.format(
                        java.util.Locale.ROOT,
                        "Vault TPS guard: %s, threshold %.2f TPS, current %.2f TPS, currently %s.",
                        enabled ? "enabled" : "disabled",
                        threshold,
                        currentTps.tps(),
                        blocking ? "blocking vaults" : "not blocking vaults"
                )),
                false
        );
        return Command.SINGLE_SUCCESS;
    }

    private static int setVaultTpsGuardEnabled(CommandContext<CommandSourceStack> context, boolean enabled) {
        VaultLockManager.setTpsVaultGuardEnabled(enabled);
        context.getSource().sendSuccess(
                new TextComponent("Vault TPS guard has been " + (enabled ? "enabled" : "disabled") + "."),
                true
        );
        return Command.SINGLE_SUCCESS;
    }

    private static int setVaultTpsGuardThreshold(CommandContext<CommandSourceStack> context) {
        double threshold = DoubleArgumentType.getDouble(context, "tps");
        VaultLockManager.setTpsVaultGuardThreshold(threshold);
        context.getSource().sendSuccess(
                new TextComponent(String.format(java.util.Locale.ROOT, "Vault TPS guard threshold set to %.2f TPS.", threshold)),
                true
        );
        return Command.SINGLE_SUCCESS;
    }

    public static boolean ChunkLogs = true;
    private static int toggleSaveLogs(CommandContext<CommandSourceStack> context) {
        ChunkLogs = !ChunkLogs;
        if (context.getSource().getEntity() instanceof Player player) {
            player.sendMessage(new TextComponent("Logs have been " + (ChunkLogs ? "disabled" : "enabled") + "."), player.getUUID());
        }
        return Command.SINGLE_SUCCESS;
    }


    private static int executeManualSave(CommandContext<CommandSourceStack> context) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();

        com.dog.vaultoptimise.VaultOptimise.sendMessageToOppedPlayers("Manual Save starting...");

        for (ServerLevel level : server.getAllLevels()) {
            // Only save the main 3 minecraft dimensions
            if (level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER || level.dimension() == Level.END) {
                String dimensionName = level.dimension().location().toString();
                LOGGER.info("Saving chunks for dimension: " + dimensionName);

                long levelStartTime = System.nanoTime(); // Record the start time for this dimension
                try {
                    level.save(null, false, false);
                } catch (Exception e) {
                    LOGGER.debug("Error while saving dimension: " + e.getMessage());
                    com.dog.vaultoptimise.VaultOptimise.sendMessageToOppedPlayers("An error occurred while attempting to save.");
                    e.printStackTrace();
                }

                long levelEndTime = System.nanoTime(); // Record end time for this dimension
                long levelDuration = TimeUnit.NANOSECONDS.toMillis(levelEndTime - levelStartTime);
                LOGGER.info("Completed saving dimension: " + dimensionName + " in " + levelDuration + " ms");
            } else {
                LOGGER.info("Skipping dimension: " + level.dimension().location().toString());

            }
        }

        server.getPlayerList().saveAll();
        com.dog.vaultoptimise.VaultOptimise.sendMessageToOppedPlayers("Manual Save completed.");
        return Command.SINGLE_SUCCESS;

    }

    private static int toggleLockdown(CommandContext<CommandSourceStack> context) {
        boolean currentState = LockdownHandler.isLockdownEnabled();
        LockdownHandler.setLockdownEnabled(!currentState);

        context.getSource().sendSuccess(
                new TextComponent("Lockdown has been " + (!currentState ? "enabled" : "disabled") + "."),
                true
        );

        return Command.SINGLE_SUCCESS;
    }

}
