package com.dog.vaultoptimise.spawning;

/**
 * Fires once per Minecraft night: the first check that sees a time of day between dusk and dawn triggers a spawn
 * wave, and daytime re-arms it.
 */
public final class NightSpawnTrigger {

    static final long NIGHT_START_TIME = 13000L;
    static final long NIGHT_END_TIME = 23000L;
    private static final long TICKS_PER_DAY = 24000L;

    private boolean triggeredThisNight = false;

    public boolean shouldTrigger(long dayTime) {
        long timeOfDay = Math.floorMod(dayTime, TICKS_PER_DAY);
        boolean isNight = timeOfDay >= NIGHT_START_TIME && timeOfDay <= NIGHT_END_TIME;
        if (!isNight) {
            triggeredThisNight = false;
            return false;
        }
        if (triggeredThisNight) {
            return false;
        }
        triggeredThisNight = true;
        return true;
    }
}
