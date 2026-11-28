package dev.temporal.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class BlockExclusionsTest {
    @Test void supportsExactIdsTagsAndWholeMods() {
        for (String value : List.of("minecraft:dirt", "#minecraft:logs", "#c:ores/iron", "example_mod:*"))
            assertTrue(BlockExclusions.valid(value), value);
    }

    @Test void rejectsMalformedOrAmbiguousRules() {
        assertFalse(BlockExclusions.valid(null));
        for (String value : List.of("", "dirt", "mod:This", "#logs", "#mod:*", "*:*", "mod:ore*",
                "mod:", ":dirt", " mod:dirt", "mod:dirt ", "##c:logs", "mod:a:b"))
            assertFalse(BlockExclusions.valid(value), value);
        assertThrows(IllegalArgumentException.class, () -> new BlockExclusions(List.of("mod:ore*")));
    }

    @Test void exactBlocksDoNotExcludeOtherIds() {
        var rules = new BlockExclusions(List.of("minecraft:dirt", "minecraft:grass_block"));
        assertTrue(rules.matches("minecraft:dirt", tag -> false));
        assertTrue(rules.matches("minecraft:grass_block", tag -> false));
        assertFalse(rules.matches("minecraft:coarse_dirt", tag -> false));
        assertFalse(rules.matches("other:dirt", tag -> false));
    }

    @Test void modWildcardMatchesOnlyItsFullNamespace() {
        var rules = new BlockExclusions(List.of("example:*"));
        assertTrue(rules.matches("example:machine", tag -> false));
        assertTrue(rules.matches("example:machines/one", tag -> false));
        assertFalse(rules.matches("example_extra:machine", tag -> false));
        assertFalse(rules.matches("minecraft:example", tag -> false));
    }

    @Test void mixedRulesUseOrAndUnknownTagsMatchNothing() {
        var rules = new BlockExclusions(List.of("minecraft:dirt", "example:*", "#c:logs", "#missing:tag"));
        assertTrue(rules.matches("minecraft:dirt", tag -> false));
        assertTrue(rules.matches("example:machine", tag -> false));
        assertTrue(rules.matches("other:wood", tag -> tag.equals("c:logs")));
        assertFalse(rules.matches("other:stone", tag -> false));
        assertEquals(Set.of("c:logs", "missing:tag"), rules.tags());
        assertThrows(UnsupportedOperationException.class, () -> rules.tags().add("c:other"));
    }

    @Test void tagMembershipIsReadLiveRatherThanCached() {
        var rules = new BlockExclusions(List.of("#c:logs"));
        var memberships = new AtomicReference<>(Set.<String>of());
        assertFalse(rules.matches("minecraft:oak_log", tag -> memberships.get().contains(tag)));
        memberships.set(Set.of("c:logs"));
        assertTrue(rules.matches("minecraft:oak_log", tag -> memberships.get().contains(tag)));
        memberships.set(Set.of());
        assertFalse(rules.matches("minecraft:oak_log", tag -> memberships.get().contains(tag)));
    }

    @Test void emptyAndDuplicateListsAreSafe() {
        assertFalse(new BlockExclusions(List.of()).matches("minecraft:dirt", tag -> false));
        var rules = new BlockExclusions(List.of("#c:logs", "#c:logs", "example:*", "example:*"));
        assertEquals(Set.of("c:logs"), rules.tags());
        assertTrue(rules.matches("example:block", tag -> false));
    }
}
