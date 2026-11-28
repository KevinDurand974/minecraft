package dev.metalmorph.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * {@code {"type": "metalmorph:compat_block_active", "block": "compressed_sandstone"}}: true when Metalmorph
 * registered that block itself and it is useful in this pack. Guards the block's recipes and loot table.
 */
public record CompatBlockActiveCondition(String block) implements ICondition {
    public static final MapCodec<CompatBlockActiveCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(Codec.STRING.fieldOf("block").forGetter(CompatBlockActiveCondition::block))
            .apply(instance, CompatBlockActiveCondition::new));

    @Override
    public boolean test(IContext context) {
        return ModContent.byPath(block).map(CompatBlock::active).orElse(false);
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
