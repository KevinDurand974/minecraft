package dev.temporal.content;

import dev.temporal.config.ServerConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Server-synchronized feature switches, shared by tooltips and use checks. */
public final class ItemAvailability {
    private ItemAvailability() {}

    public static boolean enabled(Item item) {
        if (item instanceof TimeReservoirItem clock) {
            return ServerConfig.CLOCK_TICKER_ENABLED.getAsBoolean()
                    && (!clock.creative() || ServerConfig.CREATIVE_CLOCK_ENABLED.getAsBoolean());
        }
        if (item instanceof AcceleratorModuleItem) {
            return ServerConfig.MODULES_ENABLED.getAsBoolean()
                    && (item != ModContent.CREATIVE_MODULE.get() || ServerConfig.CREATIVE_MODULE_ENABLED.getAsBoolean());
        }
        return true;
    }

    public static void tooltip(ItemTooltipEvent event) {
        if (event.getItemStack().is(ModContent.WRENCH.get())) {
            for (String hint : new String[]{"rotate", "dismantle", "modules", "energy"})
                event.getToolTip().add(Component.translatable("tooltip.temporal.wrench_" + hint)
                        .withStyle(style -> style.withColor(0x93B4CC)));
        }
        if (event.getItemStack().is(ModContent.EFFICIENCY_UPGRADE.get())) {
            event.getToolTip().add(Component.translatable("tooltip.temporal.efficiency")
                    .withStyle(style -> style.withColor(0x93B4CC)));
        }
        // Tooltips can also be requested in menus before a server configuration is loaded.
        if (ServerConfig.SPEC.isLoaded() && !enabled(event.getItemStack().getItem())) {
            event.getToolTip().add(Component.translatable("tooltip.temporal.disabled")
                    .withStyle(style -> style.withColor(0xBD7777)));
        }
    }
}
