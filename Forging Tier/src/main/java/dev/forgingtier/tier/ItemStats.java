package dev.forgingtier.tier;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;

/**
 * Reads the stats used to rank an auto-discovered material. Every category starts with "uses energy": an item
 * powered by energy always outranks one that wears out. Energy items use their capacity in place of durability.
 * <ul>
 *   <li>tools: mining level, attack, mining speed, durability</li>
 *   <li>weapons: attack, attack speed, mining level, mining speed, durability</li>
 *   <li>armor: armor, armor toughness, durability</li>
 * </ul>
 */
final class ItemStats {
    private ItemStats() {}

    static UpgradeMath.StatKey of(Item item, ToolTypes.Category category) {
        ItemStack stack = new ItemStack(item);
        long capacity = energyCapacity(stack);
        double energy = capacity >= 0 ? 1 : 0;
        double durability = capacity >= 0 ? capacity : stack.getMaxDamage();
        ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        return switch (category) {
            case TOOLS -> UpgradeMath.StatKey.of(energy, miningLevel(stack), sum(modifiers, Attributes.ATTACK_DAMAGE),
                    miningSpeed(stack), durability);
            case WEAPONS -> UpgradeMath.StatKey.of(energy, sum(modifiers, Attributes.ATTACK_DAMAGE),
                    sum(modifiers, Attributes.ATTACK_SPEED), miningLevel(stack), miningSpeed(stack), durability);
            case ARMOR -> UpgradeMath.StatKey.of(energy, sum(modifiers, Attributes.ARMOR),
                    sum(modifiers, Attributes.ARMOR_TOUGHNESS), durability);
        };
    }

    /** Wears out, or runs on energy (tools that replace durability with energy past some tier). */
    static boolean upgradeable(Item item) {
        ItemStack stack = new ItemStack(item);
        return stack.isDamageableItem() || energyCapacity(stack) >= 0;
    }

    /** Energy capacity, or -1 when the item has no energy storage. */
    static long energyCapacity(ItemStack stack) {
        try {
            EnergyHandler handler = stack.getCapability(Capabilities.Energy.ITEM, ItemAccess.forStack(stack));
            return handler == null ? -1 : Math.max(0, handler.getCapacityAsLong());
        } catch (RuntimeException e) { // a mod's provider choking on a bare stack must not break the table
            return -1;
        }
    }

    /**
     * Higher = mines more. Tools refuse drops from an "incorrect for this tier" block set that shrinks as the tier
     * goes up, so the score is minus its size; works for modded tiers without knowing their tags.
     */
    private static double miningLevel(ItemStack stack) {
        Tool tool = stack.get(DataComponents.TOOL);
        if (tool == null) return -1_000_000;
        double level = 0;
        for (Tool.Rule rule : tool.rules()) {
            if (rule.correctForDrops().isPresent() && !rule.correctForDrops().get()) {
                try {
                    level -= rule.blocks().size();
                } catch (RuntimeException e) { // tag not bound yet
                    return 0;
                }
            }
        }
        return level;
    }

    private static double miningSpeed(ItemStack stack) {
        Tool tool = stack.get(DataComponents.TOOL);
        if (tool == null) return 0;
        double speed = tool.defaultMiningSpeed();
        for (Tool.Rule rule : tool.rules())
            if (rule.speed().isPresent()) speed = Math.max(speed, rule.speed().get());
        return speed;
    }

    private static double sum(ItemAttributeModifiers modifiers, Holder<Attribute> attribute) {
        double total = 0;
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers())
            if (entry.attribute().value() == attribute.value()
                    && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE)
                total += entry.modifier().amount();
        return total;
    }
}
