package com.dog.vaultoptimise.ai;

import com.dog.vaultoptimise.config.CommonConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class MobAiControl {

    public static final String SPAWN_REASON_KEY = "CustomSpawnReason";
    public static final String SPAWNER_KEY = "spawner";
    private static final int CHECK_INTERVAL_TICKS = 100;
    private static final double VAULT_VERTICAL_RADIUS = 50.0;

    private MobAiControl() {
    }

    public static boolean isVaultDimension(Level level) {
        return level.dimension().location().getPath().contains("vault");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onNaturalSpawnCheck(LivingSpawnEvent.CheckSpawn event) {
        if (!(event.getEntity() instanceof PathfinderMob mob) || isIgnored(mob)) return;
        if (isVaultDimension(mob.getLevel()) || !mob.isAlive()) return;
        mob.setCanPickUpLoot(false);
        mob.getPersistentData().putString(SPAWN_REASON_KEY, mob.getClass().getSimpleName());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.getEntity() instanceof Bat) {
            event.setCanceled(true);
            return;
        }
        if (!(event.getEntity() instanceof PathfinderMob mob) || isIgnored(mob)) return;

        CompoundTag persistentData = mob.getPersistentData();
        boolean isVault = isVaultDimension(mob.getLevel());

        if (!isVault && persistentData.contains(SPAWNER_KEY)) {
            persistentData.putString(SPAWN_REASON_KEY, "SPAWNER");
            removeGoals(mob);
            return;
        }

        double undergroundCullY = CommonConfig.VALUES.undergroundCullYLevel.get();
        if (!isVault && undergroundCullY >= 0 && mob.getY() < undergroundCullY && !isPlayerNearby(mob)) {
            event.setCanceled(true);
            return;
        }

        if (!isVault) return;
        mob.setCanPickUpLoot(false);
        if (!persistentData.contains(SPAWN_REASON_KEY)) {
            persistentData.putString(SPAWN_REASON_KEY, "VAULT");
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEntityTeleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof EnderMan enderMan
                && !isVaultDimension(enderMan.getLevel())
                && enderMan.getPersistentData().contains(SPAWNER_KEY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof PathfinderMob mob) || isIgnored(mob)) return;

        CompoundTag persistentData = mob.getPersistentData();
        boolean isVault = isVaultDimension(mob.getLevel());
        if (!isVault && persistentData.contains(SPAWNER_KEY)) {
            removeGoals(mob);
            return;
        }

        if (mob.tickCount % CHECK_INTERVAL_TICKS != 0) return;

        if (!persistentData.contains(SPAWN_REASON_KEY)) {
            persistentData.putString(SPAWN_REASON_KEY, isVault ? "VAULT" : mob.getClass().getSimpleName());
        }
        mob.setNoAi(!isPlayerNearby(mob));
    }

    private static boolean isPlayerNearby(PathfinderMob mob) {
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

    private static boolean isIgnored(PathfinderMob mob) {
        return mob.getClass().getSimpleName().contains("SandSnapper");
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
