package com.dog.vaultoptimise.spawning;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NightSpawnTriggerTest {

    @Test
    void triggersOncePerNight() {
        NightSpawnTrigger trigger = new NightSpawnTrigger();
        assertFalse(trigger.shouldTrigger(6000L));
        assertTrue(trigger.shouldTrigger(13000L));
        assertFalse(trigger.shouldTrigger(13020L));
        assertFalse(trigger.shouldTrigger(22000L));
    }

    @Test
    void daytimeRearmsForTheNextNight() {
        NightSpawnTrigger trigger = new NightSpawnTrigger();
        assertTrue(trigger.shouldTrigger(14000L));
        assertFalse(trigger.shouldTrigger(24000L + 500L));
        assertTrue(trigger.shouldTrigger(24000L + 13500L));
    }

    @Test
    void usesTimeOfDayFromTheTotalDayTime() {
        NightSpawnTrigger trigger = new NightSpawnTrigger();
        assertTrue(trigger.shouldTrigger(5 * 24000L + 18000L));
    }

    @Test
    void nightBoundariesAreInclusive() {
        assertTrue(new NightSpawnTrigger().shouldTrigger(NightSpawnTrigger.NIGHT_START_TIME));
        assertTrue(new NightSpawnTrigger().shouldTrigger(NightSpawnTrigger.NIGHT_END_TIME));
        assertFalse(new NightSpawnTrigger().shouldTrigger(NightSpawnTrigger.NIGHT_END_TIME + 1));
    }
}
