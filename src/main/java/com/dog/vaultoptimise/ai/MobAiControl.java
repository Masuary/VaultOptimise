package com.dog.vaultoptimise.ai;

import com.dog.vaultoptimise.config.CommonConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class MobAiControl {

    private static final int CHECK_INTERVAL_TICKS = 100;
    private static final double VAULT_VERTICAL_RADIUS = 50.0;
    private static final String VAULT_SPAWN_REASON = "VAULT";
    private static final String SPAWNER_SPAWN_REASON = "SPAWNER";

    private MobAiControl() {
    }

    public static boolean isVaultDimension(Level level) {
        return level.dimension().location().getPath().contains("vault");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onNaturalSpawnCheck(LivingSpawnEvent.CheckSpawn event) {
        if (!(event.getEntity() instanceof PathfinderMob mob) || mob.level.isClientSide) return;
        if (isVaultDimension(mob.getLevel()) || !mob.isAlive() || ExcludedEntityTypes.isExcluded(mob.getType())) return;
        mob.setCanPickUpLoot(false);
        mob.getPersistentData().putString(MobAiData.SPAWN_REASON_KEY, mob.getClass().getSimpleName());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld().isClientSide) return;
        if (event.getEntity() instanceof Bat) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof PathfinderMob mob)) return;

        MobAiData.migrateLegacyKeys(mob);
        if (ExcludedEntityTypes.isExcluded(mob.getType())) {
            if (MobAiData.isSuppressed(mob)) {
                MobAiData.release(mob);
            }
            return;
        }

        CompoundTag persistentData = mob.getPersistentData();
        boolean isVault = isVaultDimension(mob.getLevel());
        if (!isVault && MobAiData.isSpawnerMob(mob)) {
            persistentData.putString(MobAiData.SPAWN_REASON_KEY, SPAWNER_SPAWN_REASON);
            removeGoals(mob);
            return;
        }

        if (shouldCullUnderground(mob, isVault, event.loadedFromDisk())) {
            event.setCanceled(true);
            return;
        }

        if (!isVault) return;
        mob.setCanPickUpLoot(false);
        if (!persistentData.contains(MobAiData.SPAWN_REASON_KEY)) {
            persistentData.putString(MobAiData.SPAWN_REASON_KEY, VAULT_SPAWN_REASON);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEntityTeleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof EnderMan enderMan
                && !enderMan.level.isClientSide
                && !isVaultDimension(enderMan.getLevel())
                && MobAiData.isSpawnerMob(enderMan)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof PathfinderMob mob) || mob.level.isClientSide) return;

        boolean isVault = isVaultDimension(mob.getLevel());
        if (!isVault && MobAiData.isSpawnerMob(mob)) {
            if (!ExcludedEntityTypes.isExcluded(mob.getType())) {
                removeGoals(mob);
            }
            return;
        }
        if (mob.tickCount % CHECK_INTERVAL_TICKS != 0) return;

        boolean excluded = ExcludedEntityTypes.isExcluded(mob.getType());
        CompoundTag persistentData = mob.getPersistentData();
        if (!excluded && !persistentData.contains(MobAiData.SPAWN_REASON_KEY)) {
            persistentData.putString(MobAiData.SPAWN_REASON_KEY, isVault ? VAULT_SPAWN_REASON : mob.getClass().getSimpleName());
        }
        boolean suppressed = MobAiData.isSuppressed(mob);
        boolean playerNearby = !excluded && (suppressed || !mob.isNoAi()) && isPlayerNearby(mob);
        switch (AiSuppression.decide(excluded, mob.isNoAi(), suppressed, playerNearby)) {
            case FREEZE -> MobAiData.freeze(mob);
            case RELEASE -> MobAiData.release(mob);
            case NONE -> {
            }
        }
    }

    @SubscribeEvent
    public static void onLivingConversion(LivingConversionEvent.Post event) {
        if (event.getEntityLiving() instanceof Mob from && event.getOutcome() instanceof Mob to && !from.level.isClientSide) {
            MobAiData.copySuppression(from, to);
        }
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        ExcludedEntityTypes.clearTagCache();
    }

    public static boolean isPlayerNearby(PathfinderMob mob) {
        boolean isVault = isVaultDimension(mob.getLevel());
        double horizontalRadius = isVault ? CommonConfig.VALUES.vaultActivationRadius.get() : CommonConfig.VALUES.activationRadius.get();
        double radiusSquared = horizontalRadius * horizontalRadius;
        double maxVerticalDistance = isVault ? VAULT_VERTICAL_RADIUS : CommonConfig.VALUES.activationHeight.get();

        for (Player player : mob.getLevel().players()) {
            if (Math.abs(player.getY() - mob.getY()) > maxVerticalDistance) continue;
            if (player.distanceToSqr(mob) <= radiusSquared) return true;
        }
        return mob.fallDistance > 0;
    }

    private static boolean shouldCullUnderground(PathfinderMob mob, boolean isVault, boolean loadedFromDisk) {
        double cullYLevel = CommonConfig.VALUES.undergroundCullYLevel.get();
        if (cullYLevel < 0 || isVault || loadedFromDisk || mob.getY() >= cullYLevel) {
            return false;
        }
        boolean tamed = mob instanceof TamableAnimal tamable && tamable.isTame()
                || mob instanceof AbstractHorse horse && horse.isTamed();
        return UndergroundCullRule.shouldCull(cullYLevel, new UndergroundCullRule.MobFacts(
                mob.getY(), false, false, tamed, mob.hasCustomName(), mob.isPersistenceRequired(), isPlayerNearby(mob)));
    }

    private static void removeGoals(PathfinderMob mob) {
        mob.goalSelector.getAvailableGoals().clear();
        mob.targetSelector.getAvailableGoals().clear();
        mob.getNavigation().stop();
        mob.setSpeed(0);
        mob.xxa = 0;
        mob.zza = 0;
        mob.yHeadRot = mob.getYRot();
    }
}
