package dev.forgingtier.compat.jei;

import dev.forgingtier.ForgingTier;
import dev.forgingtier.config.ForgingConfig;
import dev.forgingtier.tier.UpgradeTable;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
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
        registration.addRecipeCategories(new UpgradeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(UpgradeCategory.TYPE, currentDisplays());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(UpgradeCategory.TYPE, Items.ANVIL, Items.CHIPPED_ANVIL, Items.DAMAGED_ANVIL);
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
