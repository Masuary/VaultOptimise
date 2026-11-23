package com.dog.vaultoptimise.mixin;

import com.dog.vaultoptimise.config.ServerConfig;
import net.minecraft.server.level.ServerChunkCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static com.dog.vaultoptimise.VaultOptimise.LOGGER;

@Mixin({ServerChunkCache.class})
public class ServerChunkCacheMixin {

    @Inject(method = "save", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerChunkCache;runDistanceManagerUpdates()Z",
            shift = At.Shift.AFTER), cancellable = true)
    public void onSaveAllChunks(boolean force, CallbackInfo ci) {
        if (force) {
            return;
        }

        ci.cancel();

        if (ServerConfig.CONFIG_VALUES.debugLogging.get()) {
            LOGGER.info("A triggered chunk save has been canceled.");
        }
    }
}
