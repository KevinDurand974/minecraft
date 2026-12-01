package dev.friendlylibrary.content;

import dev.friendlylibrary.FriendlyLibrary;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModContent {
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, FriendlyLibrary.ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LibraryStock>> STOCK =
            COMPONENTS.register("stock", () -> DataComponentType.<LibraryStock>builder()
                    .persistent(LibraryStock.CODEC)
                    .networkSynchronized(LibraryStock.STREAM_CODEC)
                    .build());

    private ModContent() {}

    public static void register(IEventBus modBus) { COMPONENTS.register(modBus); }
}
