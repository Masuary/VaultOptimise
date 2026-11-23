package com.dog.vaultoptimise.ai;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiControlExclusionsTest {

    private final AiControlExclusions exclusions = AiControlExclusions.parse(List.of("taterzens:npc", "#forge:bosses"));

    @Test
    void matchesAnExcludedEntityTypeId() {
        assertEquals(Optional.of("taterzens:npc"), exclusions.matchingEntry("taterzens:npc", tag -> false));
    }

    @Test
    void matchesThroughAnExcludedTag() {
        Set<String> tagsOfWither = Set.of("forge:bosses");
        assertEquals(Optional.of("#forge:bosses"), exclusions.matchingEntry("minecraft:wither", tagsOfWither::contains));
    }

    @Test
    void doesNotMatchOtherEntities() {
        assertEquals(Optional.empty(), exclusions.matchingEntry("minecraft:zombie", tag -> tag.equals("minecraft:raiders")));
    }

    @Test
    void tagEntryIsNotTreatedAsAnId() {
        assertEquals(Optional.empty(), exclusions.matchingEntry("forge:bosses", tag -> false));
    }

    @Test
    void rejectsMalformedEntries() {
        assertThrows(IllegalArgumentException.class, () -> AiControlExclusions.parse(List.of("Taterzens NPC")));
        assertThrows(IllegalArgumentException.class, () -> AiControlExclusions.parse(List.of("#")));
        assertThrows(IllegalArgumentException.class, () -> AiControlExclusions.parse(List.of("npc")));
    }
}
