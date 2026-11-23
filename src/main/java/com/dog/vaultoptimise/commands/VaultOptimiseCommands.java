package com.dog.vaultoptimise.commands;

import com.dog.vaultoptimise.ai.ExcludedEntityTypes;
import com.dog.vaultoptimise.ai.MobAiControl;
import com.dog.vaultoptimise.ai.MobAiData;
import com.dog.vaultoptimise.config.CommonConfig;
import com.dog.vaultoptimise.lockdown.LockdownHandler;
import com.dog.vaultoptimise.spawning.ExtremeModeSpawning;
import com.dog.vaultoptimise.vault.VaultLockManager;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Mod.EventBusSubscriber
public final class VaultOptimiseCommands {

    private static final int OPERATOR_PERMISSION_LEVEL = 2;
    private static final int TOP_ITEM_CHUNK_COUNT = 3;
    private static final double AI_STATUS_LOOK_DISTANCE = 16.0D;

    private VaultOptimiseCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("vaultoptimise")
                .requires(source -> source.hasPermission(OPERATOR_PERMISSION_LEVEL))
                .then(Commands.literal("lockdown")
                        .executes(VaultOptimiseCommands::toggleLockdown))
                .then(Commands.literal("lockvaults")
                        .executes(VaultOptimiseCommands::toggleVaultLock))
                .then(Commands.literal("vaulttpsguard")
                        .executes(VaultOptimiseCommands::showTpsGuardStatus)
                        .then(Commands.literal("status")
                                .executes(VaultOptimiseCommands::showTpsGuardStatus))
                        .then(Commands.literal("enabled")
                                .then(Commands.argument("enabled", BoolArgumentType.bool())
                                        .executes(context -> setTpsGuardEnabled(context, BoolArgumentType.getBool(context, "enabled")))))
                        .then(Commands.literal("threshold")
                                .then(Commands.argument("tps", DoubleArgumentType.doubleArg(1.0D, 20.0D))
                                        .executes(VaultOptimiseCommands::setTpsGuardThreshold))))
                .then(Commands.literal("lag")
                        .then(Commands.literal("iteminfo")
                                .executes(VaultOptimiseCommands::showItemInfo))
                        .then(Commands.literal("mobinfo")
                                .executes(VaultOptimiseCommands::showMobInfo))
                        .then(Commands.literal("extrememode")
                                .executes(VaultOptimiseCommands::toggleExtremeMode)))
                .then(Commands.literal("ai")
                        .then(Commands.literal("status")
                                .executes(VaultOptimiseCommands::showLookedAtMobAiStatus)
                                .then(Commands.argument("entity", EntityArgument.entity())
                                        .executes(context -> showMobAiStatus(context.getSource(), EntityArgument.getEntity(context, "entity")))))));
    }

    private static int toggleLockdown(CommandContext<CommandSourceStack> context) {
        boolean enabled = !LockdownHandler.isLockdownEnabled();
        LockdownHandler.setLockdownEnabled(context.getSource().getServer(), enabled);
        context.getSource().sendSuccess(new TextComponent("Lockdown has been " + (enabled ? "enabled" : "disabled") + "."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int toggleVaultLock(CommandContext<CommandSourceStack> context) {
        boolean vaultsLocked = !VaultLockManager.isManualVaultLockEnabled();
        VaultLockManager.setManualVaultLockEnabled(vaultsLocked);
        context.getSource().sendSuccess(new TextComponent("Vaults have been " + (vaultsLocked ? "locked" : "unlocked") + "."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int showTpsGuardStatus(CommandContext<CommandSourceStack> context) {
        VaultLockManager.TpsSnapshot currentTps = VaultLockManager.getCurrentTpsSnapshot(context.getSource().getServer());
        boolean blocking = VaultLockManager.getBlockReason(context.getSource().getServer()) == VaultLockManager.BlockReason.LOW_TPS;
        context.getSource().sendSuccess(new TextComponent(String.format(Locale.ROOT,
                "Vault TPS guard: %s, threshold %.2f TPS, current %.2f TPS, currently %s.",
                VaultLockManager.isTpsVaultGuardEnabled() ? "enabled" : "disabled",
                VaultLockManager.getTpsVaultGuardThreshold(),
                currentTps.tps(),
                blocking ? "blocking vaults" : "not blocking vaults")), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int setTpsGuardEnabled(CommandContext<CommandSourceStack> context, boolean enabled) {
        VaultLockManager.setTpsVaultGuardEnabled(enabled);
        context.getSource().sendSuccess(new TextComponent("Vault TPS guard has been " + (enabled ? "enabled" : "disabled") + "."), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int setTpsGuardThreshold(CommandContext<CommandSourceStack> context) {
        double threshold = DoubleArgumentType.getDouble(context, "tps");
        VaultLockManager.setTpsVaultGuardThreshold(threshold);
        context.getSource().sendSuccess(new TextComponent(String.format(Locale.ROOT, "Vault TPS guard threshold set to %.2f TPS.", threshold)), true);
        return Command.SINGLE_SUCCESS;
    }

    private static int toggleExtremeMode(CommandContext<CommandSourceStack> context) {
        if (!ExtremeModeSpawning.isStarted()) {
            context.getSource().sendFailure(new TextComponent("Extreme mode is off in the config (extremeMode = false)."));
            return 0;
        }
        boolean active = ExtremeModeSpawning.toggleActive(context.getSource().getServer());
        context.getSource().sendSuccess(new TextComponent("Extreme mode set to " + active), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int showLookedAtMobAiStatus(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Vec3 eyePosition = player.getEyePosition();
        Vec3 lookEnd = eyePosition.add(player.getViewVector(1.0F).scale(AI_STATUS_LOOK_DISTANCE));
        AABB searchBox = player.getBoundingBox().expandTowards(player.getViewVector(1.0F).scale(AI_STATUS_LOOK_DISTANCE)).inflate(1.0D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.getLevel(), player, eyePosition, lookEnd, searchBox,
                entity -> entity instanceof PathfinderMob);
        if (hit == null) {
            context.getSource().sendFailure(new TextComponent("Look at a mob within " + (int) AI_STATUS_LOOK_DISTANCE + " blocks, or name one: /vaultoptimise ai status <entity>"));
            return 0;
        }
        return showMobAiStatus(context.getSource(), hit.getEntity());
    }

    private static int showMobAiStatus(CommandSourceStack source, Entity entity) {
        if (!(entity instanceof PathfinderMob mob)) {
            source.sendFailure(new TextComponent(entity.getName().getString() + " is not a mob AI control manages."));
            return 0;
        }
        Optional<String> exclusion = ExcludedEntityTypes.matchingEntry(mob.getType());
        String spawnReason = MobAiData.spawnReason(mob);
        source.sendSuccess(new TextComponent(mob.getName().getString() + " (" + EntityType.getKey(mob.getType()) + ")").withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(new TextComponent("  AI control: " + (CommonConfig.VALUES.mobAiControl.get() ? "on" : "off in the config")), false);
        source.sendSuccess(new TextComponent("  NoAI: " + mob.isNoAi() + (MobAiData.isSuppressed(mob) ? " (frozen by VaultOptimise)" : mob.isNoAi() ? " (set by something else, left alone)" : "")), false);
        source.sendSuccess(new TextComponent("  Excluded: " + exclusion.map(entry -> "yes, by " + entry).orElse("no")), false);
        source.sendSuccess(new TextComponent("  Player in activation range: " + MobAiControl.isPlayerNearby(mob)), false);
        source.sendSuccess(new TextComponent("  iSpawner mob: " + MobAiData.isSpawnerMob(mob)), false);
        source.sendSuccess(new TextComponent("  Spawn reason: " + (spawnReason.isEmpty() ? "none" : spawnReason)), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int showMobInfo(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!CommonConfig.VALUES.mobAiControl.get()) {
            source.sendSuccess(new TextComponent("This feature is not enabled in your config."), false);
            return Command.SINGLE_SUCCESS;
        }
        MobAiCounts counts = new MobAiCounts();
        for (ServerLevel level : source.getServer().getAllLevels()) {
            countMobs(level, counts);
        }
        source.sendSuccess(new TextComponent("Vault Dimensions:").withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(new TextComponent("  AI on: " + counts.vaultAiOn).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(new TextComponent("  AI off: " + counts.vaultAiOff).withStyle(ChatFormatting.RED), false);
        source.sendSuccess(new TextComponent("Other Dimensions:").withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(new TextComponent("  AI on: " + counts.otherAiOn).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(new TextComponent("  AI off: " + counts.otherAiOff).withStyle(ChatFormatting.RED), false);
        source.sendSuccess(new TextComponent("iSpawner mobs: " + counts.spawnerMobs).withStyle(ChatFormatting.RED), false);
        return Command.SINGLE_SUCCESS;
    }

    private static void countMobs(ServerLevel level, MobAiCounts counts) {
        boolean isVault = level.dimension().location().getPath().toLowerCase(Locale.ROOT).contains("vault");
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof PathfinderMob mob)) continue;
            if (!mob.getPersistentData().contains(MobAiData.SPAWN_REASON_KEY)) continue;
            if (MobAiData.isSuppressed(mob)) {
                if (isVault) counts.vaultAiOff++;
                else counts.otherAiOff++;
            } else if (MobAiData.isSpawnerMob(mob)) {
                counts.spawnerMobs++;
            } else if (isVault) {
                counts.vaultAiOn++;
            } else {
                counts.otherAiOn++;
            }
        }
    }

    private static int showItemInfo(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerLevel overworld = context.getSource().getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) {
            return Command.SINGLE_SUCCESS;
        }
        ServerPlayer player = context.getSource().getPlayerOrException();

        int totalItems = 0;
        int totalStacks = 0;
        Map<ChunkPos, Integer> itemCountPerChunk = new HashMap<>();
        for (Entity entity : overworld.getEntities().getAll()) {
            if (!(entity instanceof ItemEntity itemEntity)) continue;
            int itemCount = itemEntity.getItem().getCount();
            totalItems += itemCount;
            totalStacks++;
            itemCountPerChunk.merge(new ChunkPos(itemEntity.blockPosition()), itemCount, Integer::sum);
        }

        List<Map.Entry<ChunkPos, Integer>> topChunks = itemCountPerChunk.entrySet().stream()
                .sorted(Map.Entry.<ChunkPos, Integer>comparingByValue(Comparator.reverseOrder()))
                .limit(TOP_ITEM_CHUNK_COUNT)
                .toList();

        player.sendMessage(new TextComponent("Total individual items: " + totalItems), player.getUUID());
        player.sendMessage(new TextComponent("Total item stacks: " + totalStacks), player.getUUID());
        if (topChunks.isEmpty()) {
            player.sendMessage(new TextComponent("No items found in any chunks."), player.getUUID());
            return Command.SINGLE_SUCCESS;
        }
        for (int rank = 0; rank < topChunks.size(); rank++) {
            ChunkPos chunkPos = topChunks.get(rank).getKey();
            TextComponent message = new TextComponent("#" + (rank + 1) + " location: " + topChunks.get(rank).getValue()
                    + " items at [" + chunkPos.getMinBlockX() + ", " + chunkPos.getMinBlockZ() + "]");
            message.setStyle(Style.EMPTY
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                            "/tp " + player.getName().getString() + " " + chunkPos.getMinBlockX() + " ~ " + chunkPos.getMinBlockZ()))
                    .withColor(ChatFormatting.RED)
                    .withBold(false));
            player.sendMessage(message, player.getUUID());
        }
        return Command.SINGLE_SUCCESS;
    }

    private static final class MobAiCounts {
        private int vaultAiOn;
        private int vaultAiOff;
        private int otherAiOn;
        private int otherAiOff;
        private int spawnerMobs;
    }
}
