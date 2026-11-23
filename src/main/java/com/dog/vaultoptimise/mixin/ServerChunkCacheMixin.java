package com.dog.vaultoptimise.mixin;

import com.dog.vaultoptimise.config.CommonConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerChunkCache;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerChunkCache.class)
public class ServerChunkCacheMixin {

    @Unique
    private static final Logger vaultOptimise$LOGGER = LogUtils.getLogger();

    @Inject(method = "save", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerChunkCache;runDistanceManagerUpdates()Z",
            shift = At.Shift.AFTER), cancellable = true)
    private void vaultOptimise$skipUnforcedChunkSave(boolean force, CallbackInfo ci) {
        if (force || !CommonConfig.VALUES.smoothChunkSaving.get()) {
            return;
        }
        ci.cancel();
        if (CommonConfig.VALUES.debugLogging.get()) {
            vaultOptimise$LOGGER.info("A triggered chunk save has been canceled.");
        }
    }
}
