package com.dog.vaultoptimise.ai;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Registered while MobAIControl is off: mobs that AI control froze earlier get their AI back when they load.
 */
public final class SuppressedMobRelease {

    private SuppressedMobRelease() {
    }

    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld().isClientSide || !(event.getEntity() instanceof PathfinderMob mob)) return;
        MobAiData.migrateLegacyKeys(mob);
        if (MobAiData.isSuppressed(mob)) {
            MobAiData.release(mob);
        }
    }
}
