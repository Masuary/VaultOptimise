package com.dog.vaultoptimise.ai;

import com.dog.vaultoptimise.config.CommonConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Resolves the configured AI control exclusions per entity type. Server thread only; the cache is rebuilt when the
 * config list is reloaded or tags change.
 */
public final class ExcludedEntityTypes {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<EntityType<?>, Optional<String>> MATCH_BY_TYPE = new HashMap<>();
    private static List<? extends String> parsedEntries = null;
    private static AiControlExclusions exclusions = AiControlExclusions.parse(List.of());

    private ExcludedEntityTypes() {
    }

    public static Optional<String> matchingEntry(EntityType<?> type) {
        refreshIfConfigChanged();
        return MATCH_BY_TYPE.computeIfAbsent(type, ExcludedEntityTypes::resolve);
    }

    public static boolean isExcluded(EntityType<?> type) {
        return matchingEntry(type).isPresent();
    }

    public static void clearTagCache() {
        MATCH_BY_TYPE.clear();
    }

    public static void warnAboutUnknownIds() {
        refreshIfConfigChanged();
        for (String id : exclusions.entityTypeIds()) {
            if (!ForgeRegistries.ENTITIES.containsKey(new ResourceLocation(id))) {
                LOGGER.warn("AI control exclusion '{}' is not a registered entity type (mod not installed?)", id);
            }
        }
    }

    private static void refreshIfConfigChanged() {
        List<? extends String> configured = CommonConfig.VALUES.aiControlExcludedEntities.get();
        if (configured != parsedEntries) {
            exclusions = AiControlExclusions.parse(configured);
            parsedEntries = configured;
            MATCH_BY_TYPE.clear();
        }
    }

    private static Optional<String> resolve(EntityType<?> type) {
        return exclusions.matchingEntry(EntityType.getKey(type).toString(),
                tag -> type.is(TagKey.create(Registry.ENTITY_TYPE_REGISTRY, new ResourceLocation(tag))));
    }
}
