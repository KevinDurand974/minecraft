package dev.friendlylibrary.content;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Holds the enchantment point stock; the stock travels with the item as the {@code stock} component. */
public final class LibraryBlockEntity extends BlockEntity {
    private LibraryStock stock = LibraryStock.EMPTY;
    private int version;

    public LibraryBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.LIBRARY_ENTITY.get(), pos, state);
    }

    private DepositHandler depositHandler;

    /** One hopper-facing handler per block entity, created on first capability query. */
    DepositHandler depositHandler() {
        if (depositHandler == null) depositHandler = new DepositHandler(this);
        return depositHandler;
    }

    public LibraryStock stock() { return stock; }
    public int version() { return version; }

    public void setStock(LibraryStock stock) {
        this.stock = stock;
        version++;
        setChanged();
    }

    /** Replaces the stock inside a transaction: no dirty flag, no version bump (see {@link DepositHandler}). */
    void setStockQuietly(LibraryStock stock) { this.stock = stock; }

    /** Marks a committed transaction: persists and re-syncs open menus exactly once. */
    void stockCommitted() {
        version++;
        setChanged();
    }

    public static boolean isDepositable(ItemStack stack) {
        ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        return stored != null && !stored.isEmpty();
    }

    /** Credits the stored enchantments of the book; the caller consumes the stack. */
    public boolean deposit(ItemStack book) {
        if (!isDepositable(book)) return false;
        setStock(stock.deposit(book.get(DataComponents.STORED_ENCHANTMENTS)));
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!stock.isEmpty()) output.store("stock", LibraryStock.CODEC, stock);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        stock = input.read("stock", LibraryStock.CODEC).orElse(LibraryStock.EMPTY);
        version++;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (!stock.isEmpty()) builder.set(ModContent.STOCK.get(), stock);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        stock = components.getOrDefault(ModContent.STOCK.get(), LibraryStock.EMPTY);
        version++;
    }
}
