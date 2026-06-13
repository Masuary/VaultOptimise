package com.dog.vaultoptimise.mixin;


import com.dog.vaultoptimise.util.VaultLockManager;
import iskallia.vault.block.VaultPortalBlock;
import iskallia.vault.block.entity.VaultPortalTileEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = VaultPortalBlock.class)
public class MixinVaultPortalBlock {

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void onEntityInside(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (!(entity instanceof Player player)) return;

        if (level.dimension() != Level.OVERWORLD && level.dimension() != Level.NETHER && level.dimension() != Level.END) {
            return;
        }

        if (player instanceof ServerPlayer serverPlayer && VaultLockManager.isVaultAccessBlocked(level)) {
            if (isExistingVaultPortal(level, pos)) {
                return;
            }

            VaultLockManager.notifyBlocked(serverPlayer, level.getServer(), false);
            serverPlayer.setPortalCooldown();
            ci.cancel();
        }
    }

    private static boolean isExistingVaultPortal(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof VaultPortalTileEntity portal)) {
            return false;
        }

        return portal.getData()
                .map(data -> data.getProperties().getVaultId() != null)
                .orElse(false);
    }
}
