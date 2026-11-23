package com.dog.vaultoptimise.ai;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UndergroundCullRuleTest {

    private static final double CULL_LEVEL = 40.0;

    private static UndergroundCullRule.MobFacts freshWildMobAt(double y) {
        return new UndergroundCullRule.MobFacts(y, false, false, false, false, false, false);
    }

    @Test
    void cullsAFreshWildMobBelowTheLevelWithNoPlayerNear() {
        assertTrue(UndergroundCullRule.shouldCull(CULL_LEVEL, freshWildMobAt(12.0)));
    }

    @Test
    void keepsMobsAtOrAboveTheLevel() {
        assertFalse(UndergroundCullRule.shouldCull(CULL_LEVEL, freshWildMobAt(40.0)));
    }

    @Test
    void negativeLevelDisablesTheCull() {
        assertFalse(UndergroundCullRule.shouldCull(-1.0, freshWildMobAt(-50.0)));
    }

    @Test
    void neverCullsMobsLoadedFromDisk() {
        assertFalse(UndergroundCullRule.shouldCull(CULL_LEVEL, new UndergroundCullRule.MobFacts(12.0, false, true, false, false, false, false)));
    }

    @Test
    void neverCullsTamedNamedOrPersistentMobs() {
        assertFalse(UndergroundCullRule.shouldCull(CULL_LEVEL, new UndergroundCullRule.MobFacts(12.0, false, false, true, false, false, false)));
        assertFalse(UndergroundCullRule.shouldCull(CULL_LEVEL, new UndergroundCullRule.MobFacts(12.0, false, false, false, true, false, false)));
        assertFalse(UndergroundCullRule.shouldCull(CULL_LEVEL, new UndergroundCullRule.MobFacts(12.0, false, false, false, false, true, false)));
    }

    @Test
    void neverCullsInVaultsOrWithAPlayerNear() {
        assertFalse(UndergroundCullRule.shouldCull(CULL_LEVEL, new UndergroundCullRule.MobFacts(12.0, true, false, false, false, false, false)));
        assertFalse(UndergroundCullRule.shouldCull(CULL_LEVEL, new UndergroundCullRule.MobFacts(12.0, false, false, false, false, false, true)));
    }
}
