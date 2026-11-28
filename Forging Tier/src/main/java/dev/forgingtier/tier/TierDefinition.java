package dev.forgingtier.tier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.forgingtier.ForgingTier;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;

/**
 * One material tier, loaded from {@code data/<namespace>/forgingtier/tier/<name>.json} and synced to clients.
 *
 * <pre>{@code
 * {
 *   "rank": 300,                                  // higher = better; upgrades only go up
 *   "material": "#c:storage_blocks/iron",         // item id or #tag, or a list of them; omit = can't be upgraded into
 *   "xp_cost": 5,                                 // optional; default = config levelCost (5)
 *   "auto": ["iron"],                             // optional: also pick up any "<ns>:iron_<tool type>" item
 *   "tools": { "pickaxe": "minecraft:iron_pickaxe" }  // optional explicit tools (id or list of ids)
 * }
 * }</pre>
 *
 * Unknown item ids and empty tags are ignored rather than rejected, so one file can describe a material
 * that several (possibly absent) mods provide.
 */
public record TierDefinition(
        int rank,
        List<String> material,
        Optional<Integer> xpCost,
        List<String> auto,
        Map<String, List<Identifier>> tools) {

    public static final ResourceKey<Registry<TierDefinition>> REGISTRY_KEY =
            ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(ForgingTier.ID, "tier"));

    public static final Codec<TierDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("rank").forGetter(TierDefinition::rank),
            ExtraCodecs.compactListCodec(Codec.STRING).optionalFieldOf("material", List.of()).forGetter(TierDefinition::material),
            Codec.intRange(0, UpgradeMath.MAX_XP_COST).optionalFieldOf("xp_cost").forGetter(TierDefinition::xpCost),
            ExtraCodecs.compactListCodec(Codec.STRING).optionalFieldOf("auto", List.of()).forGetter(TierDefinition::auto),
            Codec.unboundedMap(Codec.STRING, ExtraCodecs.compactListCodec(Identifier.CODEC))
                    .optionalFieldOf("tools", Map.of()).forGetter(TierDefinition::tools)
    ).apply(instance, TierDefinition::new));
}
