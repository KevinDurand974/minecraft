package dev.temporal.engine;

import dev.temporal.config.ServerConfig;
import dev.temporal.rules.BlockExclusions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Main-server-thread cache: compile config once per change; tags remain live across datapack reloads. */
final class BlockBlacklist {
    private static List<? extends String> previous;
    private static BlockBlacklist cached;
    private final BlockExclusions rules;
    private final Map<String, TagKey<Block>> tags = new HashMap<>();

    private BlockBlacklist(List<? extends String> entries) {
        rules = new BlockExclusions(entries);
        for (String tag : rules.tags()) tags.put(tag, TagKey.create(Registries.BLOCK, Identifier.parse(tag)));
    }

    static BlockBlacklist current() {
        var entries = ServerConfig.BLACKLIST.get();
        if (!entries.equals(previous)) {
            cached = new BlockBlacklist(entries);
            previous = List.copyOf(entries);
        }
        return cached;
    }

    boolean contains(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        return rules.matches(id, tag -> state.is(tags.get(tag)));
    }
}
