package dev.friendlylibrary.content;

import com.mojang.serialization.Codec;
import dev.friendlylibrary.rules.EnchantPoints;
import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Immutable per-enchantment point stock. Unknown (unregistered) ids are kept untouched. */
public final class LibraryStock {
    public static final LibraryStock EMPTY = new LibraryStock(Map.of());
    public static final Codec<LibraryStock> CODEC =
            Codec.unboundedMap(Identifier.CODEC, Codec.LONG).xmap(LibraryStock::of, LibraryStock::entries);
    public static final StreamCodec<ByteBuf, LibraryStock> STREAM_CODEC =
            ByteBufCodecs.<ByteBuf, Identifier, Long, Map<Identifier, Long>>map(n -> new TreeMap<>(), Identifier.STREAM_CODEC, ByteBufCodecs.VAR_LONG, 4096)
                    .map(LibraryStock::of, LibraryStock::entries);

    private final Map<Identifier, Long> entries;

    private LibraryStock(Map<Identifier, Long> sorted) {
        this.entries = Collections.unmodifiableMap(sorted);
    }

    private static LibraryStock of(Map<Identifier, Long> raw) {
        TreeMap<Identifier, Long> sorted = new TreeMap<>();
        raw.forEach((k, v) -> { if (v != null && v > 0) sorted.put(k, v); });
        return sorted.isEmpty() ? EMPTY : new LibraryStock(sorted);
    }

    public static Identifier id(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().orElseThrow(() -> new IllegalArgumentException("Unregistered enchantment")).identifier();
    }

    public long points(Identifier id) { return entries.getOrDefault(id, 0L); }
    public Map<Identifier, Long> entries() { return entries; }
    public boolean isEmpty() { return entries.isEmpty(); }

    public LibraryStock deposit(ItemEnchantments enchants) {
        TreeMap<Identifier, Long> next = new TreeMap<>(entries);
        for (var e : enchants.entrySet()) {
            int level = e.getIntValue();
            if (level < 1) continue;
            long gain = EnchantPoints.points(Math.min(level, EnchantPoints.MAX_LEVEL_CAP));
            next.merge(id(e.getKey()), gain, EnchantPoints::addSaturating);
        }
        return of(next);
    }

    public boolean canAfford(Selection selection) {
        for (var e : selection.levels().entrySet()) {
            if (points(id(e.getKey())) < EnchantPoints.points(e.getValue())) return false;
        }
        return true;
    }

    public LibraryStock debit(Selection selection) {
        if (!canAfford(selection)) throw new IllegalStateException("Selection exceeds stock");
        TreeMap<Identifier, Long> next = new TreeMap<>(entries);
        for (var e : selection.levels().entrySet()) {
            next.merge(id(e.getKey()), -EnchantPoints.points(e.getValue()), Long::sum);
        }
        return of(next);
    }

    @Override public boolean equals(Object o) { return o instanceof LibraryStock s && entries.equals(s.entries); }
    @Override public int hashCode() { return entries.hashCode(); }
    @Override public String toString() { return "LibraryStock" + entries; }
}
