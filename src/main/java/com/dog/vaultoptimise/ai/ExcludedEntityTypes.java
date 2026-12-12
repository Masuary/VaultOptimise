package com.dog.vaultoptimise.ai;

import com.dog.vaultoptimise.config.CommonConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;

/**
 * Resolves the configured AI control exclusions per entity type.
 *
 * <p>Thread-safe: Vault Hunters ticks concurrent vault worlds on worker threads that fire {@code EntityJoinWorldEvent}
 * and {@code LivingUpdateEvent} in parallel.
 */
public final class ExcludedEntityTypes {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final LookupCache<EntityType<?>> CACHE = new LookupCache<>();

    private ExcludedEntityTypes() {
    }

    public static Optional<String> matchingEntry(EntityType<?> type) {
        return CACHE.matchingEntry(type, CommonConfig.VALUES.aiControlExcludedEntities.get(), ExcludedEntityTypes::resolve);
    }

    public static boolean isExcluded(EntityType<?> type) {
        return matchingEntry(type).isPresent();
    }

    public static void clearTagCache() {
        CACHE.clear();
    }

    public static void warnAboutUnknownIds() {
        AiControlExclusions exclusions = CACHE.currentExclusions(CommonConfig.VALUES.aiControlExcludedEntities.get());
        for (String id : exclusions.entityTypeIds()) {
            ResourceLocation entityTypeId = new ResourceLocation(id);
            if (ForgeRegistries.ENTITIES.containsKey(entityTypeId)) {
                continue;
            }
            if (ModList.get().isLoaded(entityTypeId.getNamespace())) {
                LOGGER.warn("AI control exclusion '{}' is not a registered entity type", id);
            } else {
                LOGGER.debug("AI control exclusion '{}' skipped: mod '{}' is not installed", id, entityTypeId.getNamespace());
            }
        }
    }

    private static Optional<String> resolve(AiControlExclusions exclusions, EntityType<?> type) {
        return exclusions.matchingEntry(EntityType.getKey(type).toString(),
                tag -> type.is(TagKey.create(Registry.ENTITY_TYPE_REGISTRY, new ResourceLocation(tag))));
    }

    static final class LookupCache<K> {

        private final Object refreshLock = new Object();
        private volatile Snapshot<K> snapshot = Snapshot.empty();

        Optional<String> matchingEntry(K key, List<? extends String> configuredEntries,
                                       BiFunction<AiControlExclusions, K, Optional<String>> resolver) {
            Snapshot<K> current = snapshotFor(configuredEntries);
            return current.matchByType.computeIfAbsent(key, k -> resolver.apply(current.exclusions, k));
        }

        AiControlExclusions currentExclusions(List<? extends String> configuredEntries) {
            return snapshotFor(configuredEntries).exclusions;
        }

        void clear() {
            synchronized (refreshLock) {
                Snapshot<K> current = snapshot;
                snapshot = new Snapshot<>(current.configuredEntries, current.exclusions);
            }
        }

        private Snapshot<K> snapshotFor(List<? extends String> configuredEntries) {
            Snapshot<K> current = snapshot;
            if (current.configuredEntries == configuredEntries) {
                return current;
            }
            synchronized (refreshLock) {
                current = snapshot;
                if (current.configuredEntries != configuredEntries) {
                    current = new Snapshot<>(configuredEntries, AiControlExclusions.parse(configuredEntries));
                    snapshot = current;
                }
                return current;
            }
        }

        private static final class Snapshot<K> {
            private final List<? extends String> configuredEntries;
            private final AiControlExclusions exclusions;
            private final ConcurrentHashMap<K, Optional<String>> matchByType = new ConcurrentHashMap<>();

            private Snapshot(List<? extends String> configuredEntries, AiControlExclusions exclusions) {
                this.configuredEntries = configuredEntries;
                this.exclusions = exclusions;
            }

            private static <K> Snapshot<K> empty() {
                return new Snapshot<>(null, AiControlExclusions.parse(List.of()));
            }
        }
    }
}
