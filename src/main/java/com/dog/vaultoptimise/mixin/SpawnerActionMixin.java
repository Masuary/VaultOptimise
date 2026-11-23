package com.dog.vaultoptimise.mixin;

import com.dog.vaultoptimise.ai.MobAiControl;
import com.dog.vaultoptimise.ai.MobAiData;
import iskallia.ispawner.world.spawner.SpawnerAction;
import iskallia.ispawner.world.spawner.SpawnerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;

@Mixin(SpawnerAction.class)
public class SpawnerActionMixin {

    @Inject(method = "applyEggOverride",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V",
                    shift = At.Shift.BEFORE),
            locals = LocalCapture.CAPTURE_FAILHARD)
    private void vaultOptimise$markSpawnerMob(Level world, ItemStack stack, SpawnerContext context, CallbackInfoReturnable<Boolean> cir,
                                              BlockState state, EntityType<?> type, BlockPos pos, Entity entity) {
        if (entity != null && !MobAiControl.isVaultDimension(entity.getLevel())) {
            entity.getPersistentData().putBoolean(MobAiData.SPAWNER_KEY, true);
        }
    }
}
