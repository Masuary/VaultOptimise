package com.dog.vaultoptimise.ai;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;

/**
 * VaultOptimise's keys in a mob's ForgeData compound, and the migration from the unprefixed 1.4.x keys.
 */
public final class MobAiData {

    public static final String SPAWN_REASON_KEY = "vaultoptimise:spawn_reason";
    public static final String SPAWNER_KEY = "vaultoptimise:spawner";
    public static final String AI_SUPPRESSED_KEY = "vaultoptimise:ai_suppressed";
    static final String LEGACY_SPAWN_REASON_KEY = "CustomSpawnReason";
    static final String LEGACY_SPAWNER_KEY = "spawner";
    static final String LEGACY_SPAWNER_REASON = "SPAWNER";

    private MobAiData() {
    }

    public static boolean isSuppressed(Mob mob) {
        return mob.getPersistentData().getBoolean(AI_SUPPRESSED_KEY);
    }

    public static boolean isSpawnerMob(Mob mob) {
        return mob.getPersistentData().contains(SPAWNER_KEY);
    }

    public static String spawnReason(Mob mob) {
        return mob.getPersistentData().getString(SPAWN_REASON_KEY);
    }

    public static void freeze(Mob mob) {
        mob.setNoAi(true);
        mob.getPersistentData().putBoolean(AI_SUPPRESSED_KEY, true);
    }

    public static void release(Mob mob) {
        mob.setNoAi(false);
        mob.getPersistentData().remove(AI_SUPPRESSED_KEY);
    }

    /**
     * VaultOptimise 1.4.x wrote CustomSpawnReason on every mob it managed and toggled NoAI on all of them except
     * iSpawner mobs, so a frozen legacy mob that is not an iSpawner mob was frozen by VaultOptimise and gets the
     * marker that lets it be released. The legacy "spawner" flag is copied, not removed (the key is unprefixed).
     */
    public static void migrateLegacyKeys(Mob mob) {
        CompoundTag persistentData = mob.getPersistentData();
        boolean legacySpawnerMob = persistentData.getBoolean(LEGACY_SPAWNER_KEY);
        if (legacySpawnerMob && !persistentData.contains(SPAWNER_KEY)) {
            persistentData.putBoolean(SPAWNER_KEY, true);
        }
        if (!persistentData.contains(LEGACY_SPAWN_REASON_KEY)) {
            return;
        }
        String legacySpawnReason = persistentData.getString(LEGACY_SPAWN_REASON_KEY);
        persistentData.putString(SPAWN_REASON_KEY, legacySpawnReason);
        persistentData.remove(LEGACY_SPAWN_REASON_KEY);
        if (mob.isNoAi() && !legacySpawnerMob && !LEGACY_SPAWNER_REASON.equals(legacySpawnReason)) {
            persistentData.putBoolean(AI_SUPPRESSED_KEY, true);
        }
    }

    /**
     * Carries the frozen marker over when a mob converts (lightning, drowning, curing), since the new mob copies NoAI.
     */
    public static void copySuppression(Mob from, Mob to) {
        if (isSuppressed(from) && to.isNoAi()) {
            to.getPersistentData().putBoolean(AI_SUPPRESSED_KEY, true);
        }
    }
}
