package dev.forgingtier.compat.jei;

import dev.forgingtier.ForgingTier;
import dev.forgingtier.config.ForgingConfig;
import dev.forgingtier.content.CompatBlock;
import dev.forgingtier.content.ModContent;
import dev.forgingtier.tier.ToolTypes;
import dev.forgingtier.tier.UpgradeTable;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Loaded by JEI only when JEI is installed; nothing else in the mod references this package. */
@JeiPlugin
public final class ForgingTierJeiPlugin implements IModPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath(ForgingTier.ID, "jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        for (ToolTypes.Category category : ToolTypes.Category.values())
            registration.addRecipeCategories(new UpgradeCategory(registration.getJeiHelpers().getGuiHelper(), category));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<UpgradeTable.Display> displays = currentDisplays();
        for (ToolTypes.Category category : ToolTypes.Category.values())
            registration.addRecipes(UpgradeCategory.type(category),
                    displays.stream().filter(d -> d.category() == category).toList());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (ToolTypes.Category category : ToolTypes.Category.values())
            registration.addCraftingStation(UpgradeCategory.type(category), Items.ANVIL, Items.CHIPPED_ANVIL, Items.DAMAGED_ANVIL);
    }

    /** Hides our optional blocks that are registered but useless in this pack (e.g. no sandstone tools). */
    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        List<ItemStack> hidden = new ArrayList<>();
        for (CompatBlock block : ModContent.ALL)
            if (block.registered() && !block.active()) block.ownItem().map(ItemStack::new).ifPresent(hidden::add);
        if (!hidden.isEmpty()) runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
    }

    /** Computed fresh each JEI reload from the synced tiers, items and tags of the current world. */
    private static List<UpgradeTable.Display> currentDisplays() {
        if (!ForgingConfig.enabled()) return List.of();
        Minecraft minecraft = Minecraft.getInstance();
        RegistryAccess access = null;
        if (minecraft.level != null) access = minecraft.level.registryAccess();
        else {
            ClientPacketListener connection = minecraft.getConnection();
            if (connection != null) access = connection.registryAccess();
        }
        if (access == null) return List.of();
        UpgradeTable.invalidate(); // JEI may reload before our TagsUpdatedEvent listener runs
        return UpgradeTable.get(access).displays();
    }
}
