package dev.forgingtier.compat.jei;

import dev.forgingtier.ForgingTier;
import dev.forgingtier.tier.UpgradeTable;
import java.util.List;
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
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** "Forging Tier" tab: [lower-tier tools] + [material block] → [upgraded tool], with the level cost. */
public final class UpgradeCategory implements IRecipeCategory<UpgradeTable.Display> {
    public static final IRecipeType<UpgradeTable.Display> TYPE = IRecipeType.create(
            Identifier.fromNamespaceAndPath(ForgingTier.ID, "anvil_upgrade"), UpgradeTable.Display.class);

    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final int XP_GREEN = 0xFF80FF20;
    private static final int TEXT_GREY = 0xFF404040;

    private final IDrawable icon;

    public UpgradeCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(Items.ANVIL));
    }

    @Override
    public IRecipeType<UpgradeTable.Display> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.forgingtier.category");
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
        var tools = builder.addInputSlot(1, 1).setStandardSlotBackground().addItemStacks(stacks(recipe.inputs()));
        builder.addInputSlot(50, 1).setStandardSlotBackground().addItemStacks(stacks(recipe.materials()));
        var result = builder.addOutputSlot(99, 1).setOutputSlotBackground().addItemStacks(stacks(recipe.outputs()));
        // Parallel lists: the result always shows the upgrade of the tool currently displayed (and focus filters both).
        builder.createFocusLink(tools, result);
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, UpgradeTable.Display recipe, IFocusGroup focuses) {
        Component tier = Component.translatable("jei.forgingtier.target", recipe.target().displayName());
        List<FormattedText> hints = List.of(
                Component.translatable("jei.forgingtier.hint.keeps").withStyle(ChatFormatting.GRAY),
                Component.translatable("jei.forgingtier.hint.durability").withStyle(ChatFormatting.GRAY),
                Component.translatable("jei.forgingtier.hint.consumes").withStyle(ChatFormatting.GRAY));

        builder.addRecipePlusSignWidget().setPosition(26, 3);
        builder.addRecipeArrowWidget().setPosition(72, 1).setTooltip(hints);
        builder.addText(tier, WIDTH - 40, 10)
                .setPosition(0, HEIGHT - 12, WIDTH - 40, 10, HorizontalAlignment.LEFT, VerticalAlignment.CENTER)
                .setColor(TEXT_GREY)
                .setTooltip(hints);
        builder.addText(Component.translatable("jei.forgingtier.xp_cost", recipe.xpCost()), 40, 10)
                .setPosition(WIDTH - 40, HEIGHT - 12, 40, 10, HorizontalAlignment.RIGHT, VerticalAlignment.CENTER)
                .setColor(XP_GREEN)
                .setShadow(true);
    }

    private static List<ItemStack> stacks(List<Item> items) {
        return items.stream().map(ItemStack::new).toList();
    }
}
