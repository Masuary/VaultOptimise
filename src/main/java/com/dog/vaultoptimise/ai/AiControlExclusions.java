package com.dog.vaultoptimise.ai;

import com.dog.vaultoptimise.config.ConfigEntryValidation;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Entity type ids ("taterzens:npc") and entity type tags ("#forge:bosses") that AI control never touches.
 */
public final class AiControlExclusions {

    private final Set<String> entityTypeIds;
    private final Set<String> entityTypeTags;

    private AiControlExclusions(Set<String> entityTypeIds, Set<String> entityTypeTags) {
        this.entityTypeIds = Set.copyOf(entityTypeIds);
        this.entityTypeTags = Set.copyOf(entityTypeTags);
    }

    public static AiControlExclusions parse(List<? extends String> entries) {
        Set<String> ids = new LinkedHashSet<>();
        Set<String> tags = new LinkedHashSet<>();
        for (String entry : entries) {
            if (!ConfigEntryValidation.isEntityTypeOrTag(entry)) {
                throw new IllegalArgumentException("Invalid AI control exclusion '" + entry + "': expected namespace:path or #namespace:path");
            }
            if (entry.startsWith(ConfigEntryValidation.TAG_PREFIX)) {
                tags.add(entry.substring(ConfigEntryValidation.TAG_PREFIX.length()));
            } else {
                ids.add(entry);
            }
        }
        return new AiControlExclusions(ids, tags);
    }

    public Set<String> entityTypeIds() {
        return entityTypeIds;
    }

    /**
     * Returns the configured entry that excludes an entity type, given its id and a test for tag membership.
     */
    public Optional<String> matchingEntry(String entityTypeId, Predicate<String> isInTag) {
        if (entityTypeIds.contains(entityTypeId)) {
            return Optional.of(entityTypeId);
        }
        return entityTypeTags.stream()
                .sorted()
                .filter(isInTag)
                .findFirst()
                .map(tag -> ConfigEntryValidation.TAG_PREFIX + tag);
    }
}
