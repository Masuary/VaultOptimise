package com.dog.vaultoptimise.mixin;

import com.dog.vaultoptimise.chunksave.ChunkSaveTimeAccess;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ChunkAccess.class)
public class ChunkAccessMixin implements ChunkSaveTimeAccess {

    @Unique
    private long vaultOptimise$saveTimePoint = 0L;

    @Override
    public long vaultOptimise$getNextSaveTime() {
        return this.vaultOptimise$saveTimePoint;
    }

    @Override
    public void vaultOptimise$setSaveTimePoint(long saveTimePoint) {
        this.vaultOptimise$saveTimePoint = saveTimePoint;
    }
}
