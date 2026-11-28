package dev.temporal.content;

import dev.temporal.rules.ControllerRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ControllerMenu extends AbstractContainerMenu {
    private static final int STATUS = ControllerRules.SLOTS * 2;
    private static final int CEILING = ControllerRules.SLOTS * 3;
    private static final int CAPACITY = CEILING + 2, RADIUS = CEILING + 3;
    private static final int ENERGY = CEILING + 4, DRAW = CEILING + 6, COST = CEILING + 8, POWER = CEILING + 10, DATA_SIZE = CEILING + 11;
    public static final int PLAYER_START = ControllerRules.INVENTORY_SIZE;
    private final Container inventory;
    private final ContainerData data;
    private boolean upgradePanelVisible = true;
    public void setUpgradePanelVisible(boolean visible) { upgradePanelVisible = visible; }
    public final BlockPos pos;
    public final ControllerBlockEntity controller;

    public ControllerMenu(int id, Inventory player, BlockPos pos) {
        this(id, player, new SimpleContainer(ControllerRules.INVENTORY_SIZE), new SimpleContainerData(DATA_SIZE), pos, null);
    }
    public ControllerMenu(int id, Inventory player, ControllerBlockEntity controller) {
        this(id, player, controller, new ContainerData() {
            @Override public int get(int index) {
                if (index < STATUS) return (controller.speed(index / 2) >>> ((index % 2) * 16)) & 65535;
                if (index < CEILING) return controller.status(index - STATUS);
                if (index < CAPACITY) return (controller.ceiling() >>> ((index - CEILING) * 16)) & 65535;
                if (index == CAPACITY) return controller.targetSlots();
                if (index == RADIUS) return controller.radius();
                if (index < DRAW) return (controller.energy.stored() >>> ((index - ENERGY) * 16)) & 65535;
                if (index < COST) return (controller.consumption() >>> ((index - DRAW) * 16)) & 65535;
                if (index < POWER) return (controller.powerCost() >>> ((index - COST) * 16)) & 65535;
                return controller.powerStatus();
            }
            @Override public void set(int index, int value) {}
            @Override public int getCount() { return DATA_SIZE; }
        }, controller.getBlockPos(), controller);
    }
    private ControllerMenu(int id, Inventory player, Container inventory, ContainerData data, BlockPos pos, ControllerBlockEntity controller) {
        super(ModContent.CONTROLLER_MENU.get(), id);
        this.inventory = inventory; this.data = data; this.pos = pos.immutable(); this.controller = controller;
        inventory.startOpen(player.player);
        for (int i = 0; i < ControllerRules.SLOTS; i++) {
            final int index = i;
            addSlot(new Slot(inventory, i, 70 + (i % 9) * 18, 111 + (i / 9) * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return index < targetSlots() && TargetLinkItem.link(stack) != null; }
                @Override public boolean isActive() { return index < targetSlots() || hasItem(); }
                @Override public int getMaxStackSize() { return 1; }
                @Override public int getMaxStackSize(ItemStack stack) { return 1; }
            });
        }
        for (int i = 0; i < ControllerRules.UPGRADE_SLOTS; i++) {
            final int index = ControllerRules.SLOTS + i;
            addSlot(new Slot(inventory, index, 312 + (i % 2) * 18, 22 + (i / 2) * 18) {
                @Override public boolean isActive() { return upgradePanelVisible; }
                @Override public boolean mayPlace(ItemStack stack) { return upgradeMax(index, stack) > 0; }
                // Keep pickup admission open for native same-stack insertion; actual removal is capped by the BE.
                @Override public int getMaxStackSize() { return ControllerRules.MAX_EFFICIENCY_UPGRADES; }
                @Override public int getMaxStackSize(ItemStack stack) { return upgradeMax(index, stack); }
            });
        }
        addStandardInventorySlots(player, 70, 201);
        addDataSlots(data);
    }
    public int targetSlots() { return Math.clamp(data.get(CAPACITY), ControllerRules.BASE_SLOTS, ControllerRules.SLOTS); }
    private int wide(int index) { return (data.get(index) & 65535) | ((data.get(index + 1) & 65535) << 16); }
    public int energy() { return wide(ENERGY); }
    public int consumption() { return wide(DRAW); }
    public int powerCost() { return wide(COST); }
    public int powerStatus() { return data.get(POWER); }
    public int radius() { return Math.clamp(data.get(RADIUS), ControllerRules.RADIUS, ControllerRules.radius(4)); }
    public int speed(int slot) { return (data.get(slot * 2) & 65535) | ((data.get(slot * 2 + 1) & 65535) << 16); }
    public int ceiling() { return (data.get(CEILING) & 65535) | ((data.get(CEILING + 1) & 65535) << 16); }
    public int status(int slot) { return ControllerRules.validSlot(slot) ? data.get(STATUS + slot) : 0; }
    private int upgradeMax(int slot, ItemStack stack) {
        if (!ControllerBlockEntity.isUpgrade(stack)) return 0;
        int limit = ControllerBlockEntity.upgradeLimit(stack);
        for (int i = ControllerRules.SLOTS; i < PLAYER_START; i++) if (i != slot && inventory.getItem(i).is(stack.getItem())) limit -= inventory.getItem(i).getCount();
        return Math.max(0, limit);
    }
    private int removable(int slot) {
        if (controller != null) return controller.removable(slot);
        var stack = inventory.getItem(slot);
        if (!stack.is(ModContent.EXPANSION_MATRIX.get())) return stack.getCount();
        int total = 0, needed = 0;
        for (int i = ControllerRules.SLOTS; i < PLAYER_START; i++) if (inventory.getItem(i).is(stack.getItem())) total += inventory.getItem(i).getCount();
        for (int i = ControllerRules.BASE_SLOTS; i < ControllerRules.SLOTS; i++) if (!inventory.getItem(i).isEmpty()) needed = i / 9;
        return Math.min(stack.getCount(), Math.max(0, total - needed));
    }
    @Override public void clicked(int index, int button, ContainerInput input, Player player) {
        // A hotbar swap removes the whole stack without going through Slot.remove().
        if (index >= ControllerRules.SLOTS && index < PLAYER_START
                && removable(index) < inventory.getItem(index).getCount()
                && (input == ContainerInput.SWAP || (input == ContainerInput.PICKUP && !getCarried().isEmpty()
                && !ItemStack.isSameItemSameComponents(getCarried(), inventory.getItem(index))))) return;
        super.clicked(index, button, input, player);
    }
    @Override public boolean stillValid(Player player) { return !player.isSpectator() && inventory.stillValid(player); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack original = slot.getItem().copy();
        int movable = index < PLAYER_START && controller != null ? controller.removable(index) : original.getCount();
        ItemStack transfer = original.copyWithCount(movable);
        int start = index < PLAYER_START ? PLAYER_START : ControllerBlockEntity.isUpgrade(transfer) ? ControllerRules.SLOTS : 0;
        int end = index < PLAYER_START ? slots.size() : ControllerBlockEntity.isUpgrade(transfer) ? PLAYER_START : ControllerRules.SLOTS;
        if (movable <= 0 || !moveItemStackTo(transfer, start, end, index < PLAYER_START)) return ItemStack.EMPTY;
        int moved = movable - transfer.getCount();
        ItemStack removed = slot.remove(moved);
        slot.setChanged(); slot.onTake(player, removed);
        return original;
    }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
