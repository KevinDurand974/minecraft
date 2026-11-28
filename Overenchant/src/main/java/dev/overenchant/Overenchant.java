package dev.overenchant;

import net.neoforged.fml.common.Mod;

/**
 * Overenchant: stronger variations of vanilla enchantments, each with a drawback.
 *
 * <p>The enchantments themselves are data-driven ({@code data/overenchant/enchantment/}); the
 * behaviour vanilla enchantment effects can't express lives in the mixins.
 */
@Mod(Overenchant.ID)
public final class Overenchant {
    public static final String ID = "overenchant";

    public Overenchant() {
    }
}
