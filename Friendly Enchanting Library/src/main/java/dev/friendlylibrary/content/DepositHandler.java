package dev.friendlylibrary.content;

import net.minecraft.core.component.DataComponents;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Insert-only item view of the library: enchanted books are consumed and credited to the stock. */
final class DepositHandler extends SnapshotJournal<LibraryStock> implements ResourceHandler<ItemResource> {
    private final LibraryBlockEntity library;

    DepositHandler(LibraryBlockEntity library) { this.library = library; }

    @Override public int size() { return 1; }
    @Override public ItemResource getResource(int index) { return ItemResource.EMPTY; }
    @Override public long getAmountAsLong(int index) { return 0; }
    @Override public long getCapacityAsLong(int index, ItemResource resource) { return 1; }

    @Override
    public boolean isValid(int index, ItemResource resource) {
        return LibraryBlockEntity.isDepositable(resource.toStack());
    }

    @Override
    public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
        if (index != 0 || amount < 1 || library.isRemoved()) return 0;
        var book = resource.toStack();
        if (!LibraryBlockEntity.isDepositable(book)) return 0;
        updateSnapshots(transaction);
        library.setStockQuietly(library.stock().deposit(book.get(DataComponents.STORED_ENCHANTMENTS)));
        return 1;
    }

    @Override public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) { return 0; }

    @Override protected LibraryStock createSnapshot() { return library.stock(); }
    @Override protected void revertToSnapshot(LibraryStock snapshot) { library.setStockQuietly(snapshot); }
    @Override protected void onRootCommit(LibraryStock originalState) { library.stockCommitted(); }
}
