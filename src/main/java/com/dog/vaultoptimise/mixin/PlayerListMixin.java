package com.dog.vaultoptimise.mixin;

import com.dog.vaultoptimise.lockdown.LockdownHandler;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.net.SocketAddress;

@Mixin(PlayerList.class)
public class PlayerListMixin {

    @Shadow
    @Final
    private MinecraftServer server;

    @Inject(method = "canPlayerLogin", at = @At("HEAD"), cancellable = true)
    private void vaultOptimise$refuseDuringLockdown(SocketAddress address, GameProfile profile, CallbackInfoReturnable<Component> cir) {
        Component refusal = LockdownHandler.refuseLogin(this.server, profile);
        if (refusal != null) {
            cir.setReturnValue(refusal);
        }
    }
}
