package com.dog.vaultoptimise.mixin;

import com.dog.vaultoptimise.ai.MobAiControl;
import com.dog.vaultoptimise.ai.MobAiData;
import iskallia.vault.block.entity.SurvivalSpawnerTileEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = SurvivalSpawnerTileEntity.class, remap = false)
public class SurvivalSpawnerTileEntityMixin {

    @Redirect(
            method = "spawnOne",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V",
                    remap = true
            ),
            remap = false
    )
    private void vaultOptimise$markSurvivalSpawnerMob(ServerLevel level, Entity entity) {
        if (entity != null && !MobAiControl.isVaultDimension(level)) {
            entity.getPersistentData().putBoolean(MobAiData.SPAWNER_KEY, true);
        }
        level.addFreshEntityWithPassengers(entity);
    }
}
