package com.dog.vaultoptimise.mixin;

import com.dog.vaultoptimise.vault.VaultLockManager;
import iskallia.vault.block.VaultPortalBlock;
import iskallia.vault.block.entity.VaultPortalTileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VaultPortalBlock.class)
public class VaultPortalBlockMixin {

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void vaultOptimise$blockLockedPortalEntry(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (!(entity instanceof ServerPlayer player)) return;
        if (level.dimension() != Level.OVERWORLD && level.dimension() != Level.NETHER && level.dimension() != Level.END) {
            return;
        }
        if (VaultLockManager.isVaultAccessBlocked(level) && !vaultOptimise$isStartedVaultPortal(level, pos)) {
            VaultLockManager.notifyBlocked(player, level.getServer(), false);
            player.setPortalCooldown();
            ci.cancel();
        }
    }

    @Unique
    private static boolean vaultOptimise$isStartedVaultPortal(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof VaultPortalTileEntity portal)) {
            return false;
        }
        return portal.getData()
                .map(data -> data.getProperties().getVaultId() != null)
                .orElse(false);
    }
}
