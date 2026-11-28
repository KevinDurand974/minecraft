package dev.forgingtier.tier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The per-tier / per-item settings of {@code config/forgingtier-tiers.toml}, applied on top of the tiers resolved
 * from tier files and auto-detection. Read by the server and sent to clients, so JEI and the anvil preview match.
 *
 * <p>Every field is optional: a missing one keeps the resolved value. Item values are a tool kind
 * ({@code "pickaxe"}), {@link #AUTO_KIND} (kind guessed from the item name) or {@link #DISABLED}.
 */
public record TierConfig(Map<String, Section> tiers) {
    public static final String DISABLED = "";
    public static final String AUTO_KIND = "*";
    public static final TierConfig EMPTY = new TierConfig(Map.of());

    /** Settings of one tier; {@code items} keeps the file order. A negative {@code xpCost} means the global cost. */
    public record Section(Optional<Boolean> enabled, Optional<Integer> rank, Optional<List<String>> material,
                          Optional<Integer> xpCost, Map<String, String> items) {
        public static final Codec<Section> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.BOOL.optionalFieldOf("enabled").forGetter(Section::enabled),
                Codec.INT.optionalFieldOf("rank").forGetter(Section::rank),
                Codec.STRING.listOf().optionalFieldOf("material").forGetter(Section::material),
                Codec.INT.optionalFieldOf("xp_cost").forGetter(Section::xpCost),
                Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("items", Map.of()).forGetter(Section::items)
        ).apply(i, (enabled, rank, material, xp, items) -> new Section(enabled, rank, material, xp, new LinkedHashMap<>(items))));

        public boolean isEnabled() {
            return enabled.orElse(true);
        }
    }

    public static final Codec<TierConfig> CODEC = Codec.unboundedMap(Codec.STRING, Section.CODEC)
            .xmap(map -> new TierConfig(new LinkedHashMap<>(map)), TierConfig::tiers);

    private static volatile TierConfig current = EMPTY;

    /** Settings in effect: read from the file on the server, received from the server on clients. */
    public static TierConfig current() {
        return current;
    }

    public static void setCurrent(TierConfig config) {
        current = config;
        UpgradeTable.invalidate();
    }
}
