package com.dog.vaultoptimise.chunksave;

public interface ChunkSaveTimeAccess {

    long vaultOptimise$getNextSaveTime();

    void vaultOptimise$setSaveTimePoint(long saveTimePoint);
}
