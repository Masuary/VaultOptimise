package com.dog.vaultoptimise.mixin;

import com.dog.vaultoptimise.chunksave.ChunkSaveTimeAccess;
import com.dog.vaultoptimise.chunksave.ScheduledChunkSave;
import com.dog.vaultoptimise.config.CommonConfig;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectCollection;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayDeque;
import java.util.Random;

/**
 * With smoothChunkSaving on, replaces vanilla's spare-time chunk saving in processUnloads: a changed chunk is saved
 * once, chunkSaveDelay seconds (plus up to 19 s of jitter) after it was first seen unsaved, at most chunksPerTick
 * chunks per tick.
 */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {

    @Unique
    private static final Logger vaultOptimise$LOGGER = LogUtils.getLogger();
    @Unique
    private static final long vaultOptimise$SCHEDULE_INTERVAL_TICKS = 64L;
    @Unique
    private static final int vaultOptimise$MAX_JITTER_SECONDS = 20;
    @Unique
    private static final Random vaultOptimise$RANDOM = new Random();

    @Shadow
    @Final
    private ServerLevel level;

    @Shadow
    private volatile Long2ObjectLinkedOpenHashMap<ChunkHolder> visibleChunkMap;

    @Unique
    private final Long2ObjectLinkedOpenHashMap<ChunkHolder> vaultOptimise$emptyMap = new Long2ObjectLinkedOpenHashMap<>();
    @Unique
    private final ArrayDeque<ScheduledChunkSave> vaultOptimise$scheduledSaves = new ArrayDeque<>();

    @Shadow
    protected abstract boolean saveChunkIfNeeded(ChunkHolder chunkHolder);

    @Redirect(
            method = "processUnloads",
            at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/longs/Long2ObjectLinkedOpenHashMap;values()Lit/unimi/dsi/fastutil/objects/ObjectCollection;", remap = false)
    )
    private ObjectCollection<ChunkHolder> vaultOptimise$saveScheduledChunks(Long2ObjectLinkedOpenHashMap<ChunkHolder> visibleChunks) {
        if (!CommonConfig.VALUES.smoothChunkSaving.get()) {
            this.vaultOptimise$scheduledSaves.clear();
            return visibleChunks.values();
        }
        long currentGameTime = this.level.getGameTime();
        if (currentGameTime % vaultOptimise$SCHEDULE_INTERVAL_TICKS == 0L) {
            vaultOptimise$scheduleUnsavedChunks(currentGameTime);
        }
        int chunksSaved = vaultOptimise$saveDueChunks(currentGameTime);
        if (chunksSaved > 0 && CommonConfig.VALUES.debugLogging.get()) {
            vaultOptimise$LOGGER.info("VaultOptimise saved {} chunks this tick", chunksSaved);
        }
        return this.vaultOptimise$emptyMap.values();
    }

    @Unique
    private void vaultOptimise$scheduleUnsavedChunks(long currentGameTime) {
        int checked = 0;
        int scheduled = 0;
        for (ChunkHolder holder : this.visibleChunkMap.values()) {
            checked++;
            if (!holder.wasAccessibleSinceLastSave()) {
                continue;
            }
            ChunkAccess chunk = holder.getChunkToSave().getNow(null);
            if (!(chunk instanceof ImposterProtoChunk) && !(chunk instanceof LevelChunk) || !chunk.isUnsaved()) {
                continue;
            }
            ChunkSaveTimeAccess saveTime = (ChunkSaveTimeAccess) chunk;
            long saveTimePoint = saveTime.vaultOptimise$getNextSaveTime();
            if (saveTimePoint == 0L) {
                long delayTicks = CommonConfig.VALUES.chunkSaveDelaySeconds.get() * 20L
                        + vaultOptimise$RANDOM.nextInt(vaultOptimise$MAX_JITTER_SECONDS) * 20L;
                saveTime.vaultOptimise$setSaveTimePoint(currentGameTime + delayTicks);
                this.vaultOptimise$scheduledSaves.addLast(new ScheduledChunkSave(currentGameTime + delayTicks, holder.getPos()));
                scheduled++;
            } else if (currentGameTime > saveTimePoint) {
                saveTime.vaultOptimise$setSaveTimePoint(0L);
            }
        }
        if (scheduled > 0 && CommonConfig.VALUES.debugLogging.get()) {
            vaultOptimise$LOGGER.info("Amount of chunks processed: {}", scheduled);
            vaultOptimise$LOGGER.info("Amount of chunks checked: {}", checked);
        }
    }

    @Unique
    private int vaultOptimise$saveDueChunks(long currentGameTime) {
        int chunksPerTick = CommonConfig.VALUES.chunksPerTick.get();
        int chunksSaved = 0;
        for (int processed = 0; processed < chunksPerTick; processed++) {
            ScheduledChunkSave next = this.vaultOptimise$scheduledSaves.peek();
            if (next == null || currentGameTime <= next.saveGameTime()) {
                break;
            }
            ChunkHolder holder = this.visibleChunkMap.get(next.position().toLong());
            if (holder != null) {
                saveChunkIfNeeded(holder);
                chunksSaved++;
            }
            this.vaultOptimise$scheduledSaves.pop();
        }
        return chunksSaved;
    }
}
