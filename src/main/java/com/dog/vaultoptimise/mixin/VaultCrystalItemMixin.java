package com.dog.vaultoptimise.mixin;

import com.dog.vaultoptimise.vault.VaultLockManager;
import iskallia.vault.block.VaultPortalBlock;
import iskallia.vault.block.VaultPortalFloorSize;
import iskallia.vault.block.VaultPortalSize;
import iskallia.vault.item.crystal.VaultCrystalItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VaultCrystalItem.class)
public class VaultCrystalItemMixin {

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void vaultOptimise$blockLockedPortalOpening(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        Level level = context.getLevel();
        if (level.isClientSide() || !(context.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (VaultLockManager.isVaultAccessBlocked(level) && vaultOptimise$isPortalFrame(level, context.getClickedPos().relative(context.getClickedFace()))) {
            VaultLockManager.notifyBlocked(player, level.getServer(), true);
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Unique
    private static boolean vaultOptimise$isPortalFrame(Level level, BlockPos portalPos) {
        return VaultPortalSize.getPortalSize(level, portalPos, Direction.Axis.X, VaultPortalBlock.FRAME).isPresent()
                || VaultPortalFloorSize.getPortalSize(level, portalPos, VaultPortalBlock.FRAME).isPresent();
    }
}
