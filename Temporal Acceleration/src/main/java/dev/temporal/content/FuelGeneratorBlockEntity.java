package dev.temporal.content;

import dev.temporal.config.ServerConfig;
import dev.temporal.rules.MachinePower;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Starter generator: one burn/production step per simulated world tick, never per accelerated ticker call. */
public final class FuelGeneratorBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    private NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    public final MachineEnergy energy = new MachineEnergy(MachinePower.GENERATOR_CAPACITY, () -> 0,
            () -> ServerConfig.GENERATOR_RF_PER_TICK.getAsInt(), () -> level == null ? 0 : level.getGameTime(), this::setChanged);
    private int remaining, duration;
    private long lastTick = Long.MIN_VALUE;
    private int outputFace;
    public FuelGeneratorBlockEntity(BlockPos pos, BlockState state) { super(ModContent.GENERATOR_ENTITY.get(), pos, state); }
    public int remaining() { return remaining; }
    public int duration() { return duration; }
    public static boolean fuel(Level level, ItemStack stack) {
        return level != null && stack.getBurnTime(RecipeType.SMELTING, level.fuelValues()) > 0;
    }
    public static void tick(Level level, BlockPos pos, BlockState state, FuelGeneratorBlockEntity generator) {
        if (!(level instanceof ServerLevel server) || !server.tickRateManager().runsNormally() || generator.lastTick == level.getGameTime()) return;
        generator.lastTick = level.getGameTime();
        generator.push(server);
        int rate = ServerConfig.GENERATOR_RF_PER_TICK.getAsInt();
        if (MachinePower.GENERATOR_CAPACITY - generator.energy.stored() < rate) return;
        if (generator.remaining == 0) {
            ItemStack fuel = generator.getItem(0);
            int burn = fuel.getBurnTime(RecipeType.SMELTING, level.fuelValues());
            if (burn <= 0) return;
            var remainder = fuel.getCraftingRemainder();
            generator.duration = generator.remaining = burn;
            fuel.shrink(1);
            if (fuel.isEmpty()) generator.items.set(0, remainder == null ? ItemStack.EMPTY : remainder.create());
        }
        if (generator.energy.generate(rate)) { generator.remaining--; generator.setChanged(); }
    }
    private void push(ServerLevel level) {
        // Rotate priority; all six faces share the same transactional per-tick output allowance.
        for (int i = 0; i < 6 && energy.stored() > 0; i++) {
            Direction direction = Direction.values()[(outputFace + i) % 6];
            BlockPos adjacent = worldPosition.relative(direction);
            if (LinkAnchors.loaded(level, adjacent) == null) continue;
            var target = level.getCapability(Capabilities.Energy.BLOCK, adjacent, direction.getOpposite());
            if (target == null) continue;
            int accepted;
            try (var probe = Transaction.openRoot()) {
                int available = energy.extract(ServerConfig.GENERATOR_RF_PER_TICK.getAsInt(), probe);
                if (available == 0) break;
                accepted = target.insert(available, probe);
                // Closing without commit rolls both storage and per-tick allowances back.
            }
            if (accepted > 0) try (var transfer = Transaction.openRoot()) {
                if (energy.extract(accepted, transfer) == accepted && target.insert(accepted, transfer) == accepted) transfer.commit();
            }
        }
        outputFace = (outputFace + 1) % 6;
    }
    @Override public int getContainerSize() { return 1; }
    @Override protected NonNullList<ItemStack> getItems() { return items; }
    @Override protected void setItems(NonNullList<ItemStack> values) { items = values; }
    @Override protected Component getDefaultName() { return Component.translatable("block.temporal.fuel_generator"); }
    @Override protected AbstractContainerMenu createMenu(int id, Inventory inventory) { return new FuelGeneratorMenu(id, inventory, this); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 && fuel(level, stack); }
    @Override public int[] getSlotsForFace(Direction direction) { return new int[]{0}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction direction) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) { return !fuel(level, stack); }
    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input); items = NonNullList.withSize(1, ItemStack.EMPTY); ContainerHelper.loadAllItems(input, items);
        energy.load(input.getIntOr("rf", 0)); duration = Math.max(0, input.getIntOr("burn_duration", 0));
        remaining = Math.clamp(input.getIntOr("burn_remaining", 0), 0, duration);
    }
    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output); ContainerHelper.saveAllItems(output, items);
        output.putInt("rf", energy.stored()); output.putInt("burn_duration", duration); output.putInt("burn_remaining", remaining);
    }
}
