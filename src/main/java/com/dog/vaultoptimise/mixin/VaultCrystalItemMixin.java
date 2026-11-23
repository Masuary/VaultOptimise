package com.dog.vaultoptimise.mixin;

import com.dog.vaultoptimise.vault.VaultLockManager;
import iskallia.vault.item.crystal.VaultCrystalItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VaultCrystalItem.class)
public class VaultCrystalItemMixin {

    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void vaultOptimise$blockLockedPortalOpening(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (context.getLevel().isClientSide() || !(context.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (VaultLockManager.isVaultAccessBlocked(context.getLevel())) {
            VaultLockManager.notifyBlocked(player, context.getLevel().getServer(), true);
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
