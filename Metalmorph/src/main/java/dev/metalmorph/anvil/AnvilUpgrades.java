package dev.metalmorph.anvil;

import dev.metalmorph.config.MetalmorphConfig;
import dev.metalmorph.tier.UpgradeMath;
import dev.metalmorph.tier.UpgradeTable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.AnvilUpdateEvent;

/** Left slot: a known tool. Right slot: a storage block of a higher tier. Result: that tier's tool. */
public final class AnvilUpgrades {
    private AnvilUpgrades() {}

    public static void onAnvilUpdate(AnvilUpdateEvent event) {
        if (!MetalmorphConfig.enabled()) return;
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        UpgradeTable.get(event.getPlayer().level().registryAccess()).find(left, right).ifPresent(upgrade -> {
            ItemStack result = upgrade.result();
            int cost = upgrade.xpCost();

            // Honour the rename box exactly like vanilla does.
            String name = event.getName();
            if (name != null && !StringUtil.isBlank(name)) {
                if (!name.equals(left.getHoverName().getString())) {
                    result.set(DataComponents.CUSTOM_NAME, Component.literal(name));
                    cost++;
                }
            } else if (left.has(DataComponents.CUSTOM_NAME)) {
                result.remove(DataComponents.CUSTOM_NAME);
                cost++;
            }

            event.setOutput(result);
            event.setXpCost(Math.min(UpgradeMath.MAX_XP_COST, cost));
            event.setMaterialCost(1); // exactly one block is consumed
        });
    }
}
