package com.dog.vaultoptimise.chunksave;

import net.minecraft.world.level.ChunkPos;

public record ScheduledChunkSave(long saveGameTime, ChunkPos position) {
}
