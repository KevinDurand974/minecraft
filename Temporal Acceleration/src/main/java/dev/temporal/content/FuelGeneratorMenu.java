package dev.temporal.content;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class FuelGeneratorMenu extends AbstractContainerMenu {
    private final Container inventory;
    private final ContainerData data;
    public FuelGeneratorMenu(int id, Inventory player, BlockPos pos) {
        this(id, player, new SimpleContainer(1), new SimpleContainerData(8));
    }
    public FuelGeneratorMenu(int id, Inventory player, FuelGeneratorBlockEntity generator) {
        this(id, player, generator, new ContainerData() {
            @Override public int get(int index) {
                int value = switch (index / 2) {
                    case 0 -> generator.energy.stored(); case 1 -> generator.remaining(); case 2 -> generator.duration();
                    default -> dev.temporal.config.ServerConfig.GENERATOR_RF_PER_TICK.getAsInt();
                };
                return (value >>> ((index % 2) * 16)) & 65535;
            }
            @Override public void set(int index, int value) {}
            @Override public int getCount() { return 8; }
        });
    }
    private FuelGeneratorMenu(int id, Inventory player, Container inventory, ContainerData data) {
        super(ModContent.GENERATOR_MENU.get(), id); this.inventory = inventory; this.data = data;
        inventory.startOpen(player.player);
        addSlot(new Slot(inventory, 0, 40, 58) {
            @Override public boolean mayPlace(ItemStack stack) { return FuelGeneratorBlockEntity.fuel(player.player.level(), stack); }
        });
        // Exact approved layout; keep native fuel/main/hotbar ordering for shift-click.
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 9; column++)
                addSlot(new Slot(player, column + row*9 + 9, 44 + column*18, 132 + row*18));
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(player, column, 44 + column*18, 191));
        addDataSlots(data);
    }
    private int value(int index) { return (data.get(index * 2) & 65535) | ((data.get(index * 2 + 1) & 65535) << 16); }
    public int energy() { return value(0); }
    public int remaining() { return value(1); }
    public int duration() { return value(2); }
    public int rate() { return value(3); }
    @Override public boolean stillValid(Player player) { return !player.isSpectator() && inventory.stillValid(player); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index); if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack original = slot.getItem().copy(), stack = slot.getItem();
        if (!moveItemStackTo(stack, index == 0 ? 1 : 0, index == 0 ? slots.size() : 1, index == 0)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack); return original;
    }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
