package dev.friendlylibrary.content;

import dev.friendlylibrary.network.LibraryPackets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Library menu. Slot 0 deposits enchanted books into the stock, slot 1 shows the composed book, 2..37 are the player
 * inventory. The output book is virtual: points are debited only when it actually leaves slot 1 ({@link OutputSlot#onTake}).
 */
public final class LibraryMenu extends AbstractContainerMenu {
    public static final int DEPOSIT_SLOT = 0, OUTPUT_SLOT = 1, INV_START = 2, INV_END = 38, HOTBAR_START = 29;
    /** Slot positions, shared with the client screen layout. */
    public static final int DEPOSIT_X = 208, DEPOSIT_Y = 26, OUTPUT_X = 208, OUTPUT_Y = 84, INV_X = 35, INV_Y = 126, HOTBAR_Y = 184;

    private final Player owner;
    /** Server only (null on the client). */
    private final LibraryBlockEntity library;
    private final ContainerLevelAccess access;
    private final SimpleContainer depositContainer = new SimpleContainer(1);
    private final SimpleContainer outputContainer = new SimpleContainer(1);
    private final Selection selection = new Selection();
    private int lastSentVersion;
    private boolean synced;

    // Client mirror, filled by applySync.
    private LibraryStock clientStock = LibraryStock.EMPTY;
    private Map<Identifier, Integer> clientSelection = Map.of();

    /** Client constructor (buffer carries the block position). */
    public LibraryMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, null, ContainerLevelAccess.NULL);
    }

    /** Server constructor. */
    public LibraryMenu(int id, Inventory inventory, LibraryBlockEntity library) {
        this(id, inventory, library, ContainerLevelAccess.create(library.getLevel(), library.getBlockPos()));
    }

    private LibraryMenu(int id, Inventory inventory, LibraryBlockEntity library, ContainerLevelAccess access) {
        super(ModContent.LIBRARY_MENU.get(), id);
        this.owner = inventory.player;
        this.library = library;
        this.access = access;
        addSlot(new DepositSlot(DEPOSIT_X, DEPOSIT_Y));
        addSlot(new OutputSlot(OUTPUT_X, OUTPUT_Y));
        // Same layout as the Temporal fuel generator: main inventory then hotbar (native shift-click order).
        for (int row = 0; row < 3; row++)
            for (int column = 0; column < 9; column++)
                addSlot(new Slot(inventory, column + row * 9 + 9, INV_X + column * 18, INV_Y + row * 18));
        for (int column = 0; column < 9; column++)
            addSlot(new Slot(inventory, column, INV_X + column * 18, HOTBAR_Y));
    }

    private boolean server() { return library != null; }

    // ---- selection (server) ----

    /** Raises or lowers one enchantment. The id is re-resolved in the server registry; unknown ids are ignored. */
    public boolean adjust(Identifier enchantment, boolean up) {
        if (!server() || enchantment == null) return false;
        var registry = owner.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var holder = registry.get(ResourceKey.create(Registries.ENCHANTMENT, enchantment));
        if (holder.isEmpty()) return false;
        Holder<Enchantment> e = holder.get();
        boolean changed = up ? selection.increment(e, library.stock()) : selection.decrement(e);
        refreshOutput();
        sendSync();
        return changed;
    }

    private void refreshOutput() {
        outputContainer.setItem(0, selection.toBook());
    }

    private boolean canTake() {
        return server() && !selection.isEmpty() && library.stock().canAfford(selection);
    }

    @Override
    public void broadcastChanges() {
        if (server() && (!synced || library.version() != lastSentVersion)) sendSync();
        super.broadcastChanges();
    }

    /**
     * Sends the state and marks the current version as seen. Any version change is clamped here first, so no caller
     * (adjust included) can mark a stock change as "sent" without having clamped the selection to it.
     */
    private void sendSync() {
        if (!server()) return;
        if (!synced || library.version() != lastSentVersion) {
            if (selection.clampTo(library.stock())) refreshOutput();
        }
        lastSentVersion = library.version();
        synced = true;
        // Fake players (gametests, automation) have no real client to talk to.
        if (owner instanceof ServerPlayer player && !(player instanceof FakePlayer) && player.connection != null)
            PacketDistributor.sendToPlayer(player, syncPacket());
    }

    private LibraryPackets.Sync syncPacket() {
        Map<Identifier, Integer> ids = new LinkedHashMap<>();
        selection.levels().forEach((e, level) -> ids.put(LibraryStock.id(e), level));
        return new LibraryPackets.Sync(containerId, library.stock(), ids);
    }

    // ---- client mirror ----

    public LibraryStock clientStock() { return clientStock; }
    public Map<Identifier, Integer> clientSelection() { return clientSelection; }

    public void applySync(LibraryPackets.Sync sync) {
        if (sync.menuId() != containerId) return;
        clientStock = sync.stock();
        clientSelection = Collections.unmodifiableMap(new LinkedHashMap<>(sync.selection()));
    }

    // ---- menu plumbing ----

    @Override
    public boolean stillValid(Player player) {
        if (player.isSpectator()) return false;
        if (!server()) return true;
        return !library.isRemoved() && stillValid(access, player, ModContent.LIBRARY_BLOCK.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        if (index == OUTPUT_SLOT) {
            // Gate before moving anything: an unaffordable book never reaches the inventory.
            if (!slot.mayPickup(player)) return ItemStack.EMPTY;
            ItemStack book = slot.getItem().copy();
            ItemStack moving = book.copy();
            if (!moveItemStackTo(moving, INV_START, INV_END, true) || !moving.isEmpty()) return ItemStack.EMPTY;
            slot.onTake(player, book);
            return book;
        }
        ItemStack original = slot.getItem().copy(), stack = slot.getItem();
        boolean moved;
        if (index == DEPOSIT_SLOT) moved = moveItemStackTo(stack, INV_START, INV_END, true);
        else if (LibraryBlockEntity.isDepositable(stack)) moved = moveItemStackTo(stack, DEPOSIT_SLOT, DEPOSIT_SLOT + 1, false);
        else if (index < HOTBAR_START) moved = moveItemStackTo(stack, HOTBAR_START, INV_END, false);
        else moved = moveItemStackTo(stack, INV_START, HOTBAR_START, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        // The output is virtual and never returned; a deposit leftover (should not happen) goes back to the player.
        if (server()) clearContainer(player, depositContainer);
    }

    /** Accepts depositable books only; on the server the book is credited and consumed as soon as it lands. */
    private final class DepositSlot extends Slot {
        DepositSlot(int x, int y) { super(depositContainer, 0, x, y); }

        @Override public boolean mayPlace(ItemStack stack) { return LibraryBlockEntity.isDepositable(stack); }
        @Override public int getMaxStackSize() { return 1; }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!server()) return;
            ItemStack book = depositContainer.getItem(0);
            if (!book.isEmpty() && library.deposit(book)) depositContainer.setItem(0, ItemStack.EMPTY);
        }
    }

    /** Shows the composed book; taking it debits the live stock exactly once. */
    private final class OutputSlot extends Slot {
        OutputSlot(int x, int y) { super(outputContainer, 0, x, y); }

        @Override public boolean mayPlace(ItemStack stack) { return false; }
        @Override public boolean mayPickup(Player player) { return server() ? canTake() : hasItem(); }

        @Override
        public void onTake(Player player, ItemStack taken) {
            if (!server()) { outputContainer.setItem(0, ItemStack.EMPTY); super.onTake(player, taken); return; }
            if (canTake()) {
                library.setStock(library.stock().debit(selection));
                selection.clear();
            } else {
                // Safeguard: the stock moved under us. Void the handed-out stack instead of giving a free book.
                taken.setCount(0);
                selection.clampTo(library.stock());
            }
            refreshOutput();
            super.onTake(player, taken);
        }
    }
}
