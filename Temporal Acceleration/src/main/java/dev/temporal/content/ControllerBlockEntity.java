package dev.temporal.content;

import dev.temporal.config.ServerConfig;
import dev.temporal.engine.AccelerationEngine;
import dev.temporal.rules.ControllerRules;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** No ticker: the shared engine schedules only unlocked explicit targets, never a reach-cube scan. */
public final class ControllerBlockEntity extends BaseContainerBlockEntity {
    private static final WeakHashMap<ServerLevel, Set<BlockPos>> LOADED = new WeakHashMap<>();
    private NonNullList<ItemStack> items = NonNullList.withSize(ControllerRules.INVENTORY_SIZE, ItemStack.EMPTY);
    private final int[] speeds = new int[ControllerRules.SLOTS];
    private long liveRevision;
    public final MachineEnergy energy = new MachineEnergy(dev.temporal.rules.MachinePower.CONTROLLER_CAPACITY,
            () -> dev.temporal.rules.MachinePower.CONTROLLER_INPUT, () -> 0,
            () -> level == null ? 0 : level.getGameTime(), this::energyChanged);
    private long powerTick = Long.MIN_VALUE;
    private int paidThisTick, consumption, powerStatus;
    private void energyChanged() { super.setChanged(); }
    public int consumption() { return consumption; }
    public int powerStatus() { return powerStatus; }
    public int powerCost() {
        int cost = dev.temporal.rules.MachinePower.controllerCost(ServerConfig.CONTROLLER_RF_BASE.getAsInt(),
                upgrades(ModContent.EXPANSION_MATRIX.get()), upgrades(ModContent.RANGE_EXTENDER.get()),
                upgrades(ModContent.SPEED_BOOSTER.get()),
                upgrades(ModContent.CREATIVE_SPEED_BOOSTER.get()) > 0 && ServerConfig.CREATIVE_MODULE_ENABLED.getAsBoolean(),
                ServerConfig.CONTROLLER_RF_EXPANSION_PERCENT.getAsInt(), ServerConfig.CONTROLLER_RF_RANGE_PERCENT.getAsInt(),
                ServerConfig.CONTROLLER_RF_SPEED_MULTIPLIER.getAsInt(), ServerConfig.CONTROLLER_RF_CREATIVE_MULTIPLIER.getAsInt());
        return dev.temporal.rules.MachinePower.efficientCost(cost, upgrades(ModContent.EFFICIENCY_UPGRADE.get()));
    }
    /** One payment per simulated world tick, regardless of the number of links or extra ticks. */
    public boolean preparePower(boolean demand) {
        if (level == null || level.isClientSide()) return false;
        if (powerTick != level.getGameTime()) { powerTick = level.getGameTime(); paidThisTick = 0; }
        if (!demand) { consumption = 0; powerStatus = 0; return false; }
        int cost = powerCost();
        if (!energy.spend(Math.max(0, cost - paidThisTick))) { consumption = 0; powerStatus = 2; return false; }
        paidThisTick = Math.max(paidThisTick, cost); consumption = cost; powerStatus = 1; return true;
    }
    private int visualRadius = ControllerRules.RADIUS;
    private int sentRadius = ControllerRules.RADIUS;
    @Override public void setChanged() {
        liveRevision++;
        super.setChanged();
        if (level instanceof ServerLevel && sentRadius != radius()) {
            sentRadius = radius();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public ControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CONTROLLER_ENTITY.get(), pos, state);
        java.util.Arrays.fill(speeds, ControllerRules.INITIAL_SPEED);
    }
    @Override public int getContainerSize() { return ControllerRules.INVENTORY_SIZE; }
    @Override public int getMaxStackSize() { return 64; }
    public int upgrades(net.minecraft.world.item.Item item) {
        int count = 0;
        for (int i = ControllerRules.SLOTS; i < getContainerSize(); i++) if (getItem(i).is(item)) count += getItem(i).getCount();
        return count;
    }
    public int targetSlots() { return ControllerRules.slots(upgrades(ModContent.EXPANSION_MATRIX.get())); }
    public int radius() { return level != null && level.isClientSide() ? visualRadius : ControllerRules.radius(upgrades(ModContent.RANGE_EXTENDER.get())); }
    public static int upgradeLimit(ItemStack stack) {
        if (stack.is(ModContent.EXPANSION_MATRIX.get())) return ControllerRules.MAX_EXPANSIONS;
        if (stack.is(ModContent.RANGE_EXTENDER.get())) return ControllerRules.MAX_EXTENDERS;
        if (stack.is(ModContent.SPEED_BOOSTER.get())) return ControllerRules.MAX_SPEED_BOOSTERS;
        if (stack.is(ModContent.EFFICIENCY_UPGRADE.get())) return ControllerRules.MAX_EFFICIENCY_UPGRADES;
        if (stack.is(ModContent.CREATIVE_SPEED_BOOSTER.get())) return 1;
        return 0;
    }
    public static boolean isUpgrade(ItemStack stack) { return upgradeLimit(stack) > 0; }
    public int maxInSlot(int slot, ItemStack stack) {
        if (ControllerRules.validSlot(slot)) return slot < targetSlots() && TargetLinkItem.link(stack) != null ? 1 : 0;
        if (slot < ControllerRules.SLOTS || slot >= getContainerSize() || !isUpgrade(stack)) return 0;
        int limit = upgradeLimit(stack);
        return Math.max(0, limit - upgrades(stack.getItem()) + (getItem(slot).is(stack.getItem()) ? getItem(slot).getCount() : 0));
    }
    public int removable(int slot) {
        ItemStack stack = getItem(slot);
        if (slot < ControllerRules.SLOTS || !stack.is(ModContent.EXPANSION_MATRIX.get())) return stack.getCount();
        int needed = 0;
        for (int i = ControllerRules.BASE_SLOTS; i < ControllerRules.SLOTS; i++) if (!getItem(i).isEmpty()) needed = i / ControllerRules.BASE_SLOTS;
        return Math.min(stack.getCount(), Math.max(0, upgrades(ModContent.EXPANSION_MATRIX.get()) - needed));
    }
    @Override public boolean canTakeItem(net.minecraft.world.Container destination, int slot, ItemStack stack) { return removable(slot) > 0; }
    @Override protected Component getDefaultName() { return Component.translatable("block.temporal.temporal_controller"); }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> values) { items = values; }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) { return new ControllerMenu(id, inventory, this); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        int maximum = maxInSlot(slot, stack);
        return maximum >= stack.getCount() && maximum > (getItem(slot).is(stack.getItem()) ? getItem(slot).getCount() : 0);
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= getContainerSize()) return;
        ItemStack oldStack = getItem(slot);
        int nextCount = stack.isEmpty() ? 0 : Math.min(stack.getCount(), maxInSlot(slot, stack));
        if (!stack.isEmpty() && nextCount == 0) return;
        if (slot >= ControllerRules.SLOTS && oldStack.is(ModContent.EXPANSION_MATRIX.get())) {
            int retained = stack.is(ModContent.EXPANSION_MATRIX.get()) ? nextCount : 0;
            if (oldStack.getCount() - retained > removable(slot)) return;
        }
        if (ControllerRules.validSlot(slot) && !java.util.Objects.equals(TargetLinkItem.link(oldStack), TargetLinkItem.link(stack)))
            speeds[slot] = ControllerRules.INITIAL_SPEED;
        super.setItem(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(nextCount));
    }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= getContainerSize()) return ItemStack.EMPTY;
        ItemStack removed = super.removeItem(slot, Math.min(Math.max(0, amount), removable(slot)));
        if (!removed.isEmpty()) {
            if (ControllerRules.validSlot(slot)) speeds[slot] = ControllerRules.INITIAL_SPEED;
            setChanged();
        }
        return removed;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) { return removeItem(slot, getItem(slot).getCount()); }
    public int ceiling() {
        boolean creative = upgrades(ModContent.CREATIVE_SPEED_BOOSTER.get()) > 0 && ServerConfig.CREATIVE_MODULE_ENABLED.getAsBoolean();
        int tier = ControllerRules.speedTier(upgrades(ModContent.SPEED_BOOSTER.get()), creative);
        return ControllerRules.speed(Integer.MAX_VALUE, ServerConfig.moduleMaxSpeed(tier));
    }
    public int speed(int slot) { return ControllerRules.validSlot(slot) ? ControllerRules.speed(speeds[slot], ceiling()) : 100; }
    public void configure(int slot, int requested) {
        if (ControllerRules.validSlot(slot) && status(slot) == 1) {
            speeds[slot] = ControllerRules.speed(requested, ceiling());
            setChanged();
        }
    }
    /** 0 empty, 1 ready, 2 outside cube/dimension, 3 stale/unloaded, 4 blocked, 5 duplicate, 6 locked. */
    public int status(int slot) {
        if (!ControllerRules.validSlot(slot)) return 0;
        if (slot >= targetSlots()) return getItem(slot).isEmpty() ? 0 : 6;
        var link = TargetLinkItem.link(getItem(slot));
        if (link == null) return 0;
        if (!(level instanceof ServerLevel server)) return 3;
        if (!server.dimension().identifier().toString().equals(link.dimension())
                || !link.area().inRange(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), radius())) return 2;
        if (!TargetLinkItem.valid(server, link)) return 3;
        for (int i = 0; i < slot; i++) {
            var previous = TargetLinkItem.link(getItem(i));
            if (link.sameTarget(previous) && TargetLinkItem.valid(server, previous)) return 5;
        }
        for (BlockPos pos : link.positions()) if (AccelerationEngine.canLink(server, pos)) return 1;
        return 4;
    }
    /** Frame-local admission: expensive metadata/range/duplicate checks happen once, not per extra tick. */
    public java.util.function.BooleanSupplier activeGuard(int slot, TargetLinkItem.Link expected) {
        if (!(level instanceof ServerLevel server) || status(slot) != 1
                || !expected.equals(TargetLinkItem.link(getItem(slot)))) return () -> false;
        var item = getItem(slot).getItem();
        var data = getItem(slot).get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        long revision = liveRevision;
        return () -> {
            var chunk = LinkAnchors.loaded(server, worldPosition);
            return !isRemoved() && liveRevision == revision && chunk != null
                    && chunk.getBlockEntity(worldPosition) == this && getItem(slot).is(item)
                    && getItem(slot).get(net.minecraft.core.component.DataComponents.CUSTOM_DATA) == data
                    && TargetLinkItem.valid(server, expected);
        };
    }
    @Override protected void loadAdditional(ValueInput input) {
        if (input.getInt("view_radius").isPresent()) {
            visualRadius = Math.clamp(input.getIntOr("view_radius", ControllerRules.RADIUS), ControllerRules.RADIUS, ControllerRules.radius(4));
            return;
        }
        super.loadAdditional(input);
        items = NonNullList.withSize(ControllerRules.INVENTORY_SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        energy.load(input.getIntOr("rf", 0));
        for (int i = 0; i < ControllerRules.SLOTS; i++) {
            if (!items.get(i).isEmpty() && TargetLinkItem.link(items.get(i)) == null) items.set(i, ItemStack.EMPTY);
            else if (!items.get(i).isEmpty()) items.get(i).setCount(1);
            speeds[i] = ControllerRules.speed(input.getIntOr("speed_" + i, 100), dev.temporal.rules.AccelerationLimits.MAX_BLOCK_SPEED_PERCENT);
        }
        var accepted = new java.util.HashMap<net.minecraft.world.item.Item, Integer>();
        for (int i = ControllerRules.SLOTS; i < getContainerSize(); i++) {
            ItemStack stack = items.get(i);
            if (!isUpgrade(stack)) { items.set(i, ItemStack.EMPTY); continue; }
            var item = stack.getItem();
            int used = accepted.getOrDefault(item, 0);
            stack.setCount(Math.min(stack.getCount(), Math.max(0, upgradeLimit(stack) - used)));
            accepted.put(item, used + stack.getCount());
        }
        sentRadius = radius();
    }
    @Override public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        var tag = new net.minecraft.nbt.CompoundTag(); tag.putInt("view_radius", radius()); return tag;
    }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putInt("rf", energy.stored());
        for (int i = 0; i < ControllerRules.SLOTS; i++) output.putInt("speed_" + i, speeds[i]);
    }
    @Override public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            LOADED.computeIfAbsent(server, ignored -> new HashSet<>()).add(worldPosition.immutable());
        }
    }
    private void unregister() { if (level instanceof ServerLevel server && LOADED.containsKey(server)) LOADED.get(server).remove(worldPosition); }
    @Override public void setRemoved() { unregister(); super.setRemoved(); }
    @Override public void onChunkUnloaded() { unregister(); super.onChunkUnloaded(); }
    public static List<ControllerBlockEntity> loaded(ServerLevel level) {
        List<ControllerBlockEntity> result = new ArrayList<>();
        for (BlockPos pos : List.copyOf(LOADED.getOrDefault(level, Set.of()))) {
            var chunk = LinkAnchors.loaded(level, pos);
            if (chunk != null && chunk.getBlockEntities().get(pos) instanceof ControllerBlockEntity entity && !entity.isRemoved()) result.add(entity);
        }
        return result;
    }
}
