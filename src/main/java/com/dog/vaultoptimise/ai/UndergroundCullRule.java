package com.dog.vaultoptimise.ai;

public final class UndergroundCullRule {

    private UndergroundCullRule() {
    }

    /**
     * A freshly spawned mob below the cull level with no player near is dropped. Mobs loaded from disk and mobs a
     * player cares about (tamed, named, persistent) are never culled.
     */
    public static boolean shouldCull(double cullYLevel, MobFacts mob) {
        if (cullYLevel < 0 || mob.inVault() || mob.loadedFromDisk()) {
            return false;
        }
        if (mob.tamed() || mob.named() || mob.persistenceRequired()) {
            return false;
        }
        return mob.y() < cullYLevel && !mob.playerNearby();
    }

    public record MobFacts(double y, boolean inVault, boolean loadedFromDisk, boolean tamed, boolean named,
                           boolean persistenceRequired, boolean playerNearby) {
    }
}
