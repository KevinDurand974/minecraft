package dev.forgingtier.compat.jei;

import dev.forgingtier.ForgingTier;
import dev.forgingtier.tier.ToolTypes;
import dev.forgingtier.tier.UpgradeTable;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * One tab per {@link ToolTypes.Category} (Tools, Weapons...), one row per exact result: [any lower-tier tool that becomes it] + [tier block] → [result].
 * The result is fixed and only the input/material slots cycle, so there is nothing to keep in sync; lookups
 * (R on the result, U on a tool or a block) land on exactly the relevant rows.
 */
public final class UpgradeCategory implements IRecipeCategory<UpgradeTable.Display> {
    private static final Map<ToolTypes.Category, IRecipeType<UpgradeTable.Display>> TYPES = new EnumMap<>(ToolTypes.Category.class);

    static {
        for (ToolTypes.Category category : ToolTypes.Category.values())
            TYPES.put(category, IRecipeType.create(
                    Identifier.fromNamespaceAndPath(ForgingTier.ID, "anvil_upgrade_" + category.id()), UpgradeTable.Display.class));
    }

    public static IRecipeType<UpgradeTable.Display> type(ToolTypes.Category category) {
        return TYPES.get(category);
    }

    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final int XP_GREEN = 0xFF80FF20;
    private static final int TEXT_GREY = 0xFF404040;

    private final ToolTypes.Category category;
    private final IDrawable icon;

    public UpgradeCategory(IGuiHelper guiHelper, ToolTypes.Category category) {
        this.category = category;
        ItemStack iconStack = new ItemStack(switch (category) {
            case TOOLS -> Items.DIAMOND_PICKAXE;
            case WEAPONS -> Items.DIAMOND_SWORD;
            case ARMOR -> Items.DIAMOND_CHESTPLATE;
        });
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack);
    }

    @Override
    public IRecipeType<UpgradeTable.Display> getRecipeType() {
        return type(category);
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.forgingtier.category." + category.id());
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, UpgradeTable.Display recipe, IFocusGroup focuses) {
        builder.addInputSlot(1, 1).setStandardSlotBackground().addItemStacks(stacks(recipe.inputs()));
        builder.addInputSlot(50, 1).setStandardSlotBackground().addItemStacks(stacks(recipe.materials()));
        builder.addOutputSlot(99, 1).setOutputSlotBackground().add(new ItemStack(recipe.output()));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, UpgradeTable.Display recipe, IFocusGroup focuses) {
        builder.addRecipePlusSignWidget().setPosition(26, 3);
        builder.addRecipeArrowWidget().setPosition(72, 1);
        builder.addText(Component.translatable("jei.forgingtier.target", recipe.target().displayName()), WIDTH - 40, 10)
                .setPosition(0, HEIGHT - 12, WIDTH - 40, 10, HorizontalAlignment.LEFT, VerticalAlignment.CENTER)
                .setColor(TEXT_GREY); // JEI shows the full text as a tooltip only when it is truncated
        builder.addText(Component.translatable("jei.forgingtier.xp_cost", recipe.xpCost()), 40, 10)
                .setPosition(WIDTH - 40, HEIGHT - 12, 40, 10, HorizontalAlignment.RIGHT, VerticalAlignment.CENTER)
                .setColor(XP_GREEN)
                .setShadow(true);
    }

    private static List<ItemStack> stacks(List<Item> items) {
        return items.stream().map(ItemStack::new).toList();
    }
}
