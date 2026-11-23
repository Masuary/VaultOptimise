package com.dog.vaultoptimise.vault;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class VaultRaidEffectCleanup {

    private VaultRaidEffectCleanup() {
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if ("the_vault".equals(event.getFrom().location().getNamespace()) && event.getTo().equals(Level.OVERWORLD)) {
            event.getPlayer().removeEffect(MobEffects.BAD_OMEN);
            event.getPlayer().removeEffect(MobEffects.HERO_OF_THE_VILLAGE);
        }
    }
}
