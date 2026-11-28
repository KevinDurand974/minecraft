package dev.forgingtier.content;

import dev.forgingtier.ForgingTier;
import dev.forgingtier.tier.ToolTypes;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * An upgrade-material block that Forging Tier provides only when needed:
 * <ul>
 *   <li>not registered at all when {@code registerIf} is false (e.g. its mod is absent), or when another mod already
 *       registers a block with exactly the same path (any namespace) — that block is used instead;</li>
 *   <li>registered but <em>inactive</em> (hidden from the creative tab and JEI, recipes and drops disabled through
 *       the {@code forgingtier:compat_block_active} condition) while {@code activeIf} is false.</li>
 * </ul>
 */
public final class CompatBlock {
    private static final Logger LOG = LoggerFactory.getLogger(CompatBlock.class);

    private final String path;
    private final Identifier id;
    private final UnaryOperator<BlockBehaviour.Properties> properties;
    private final BooleanSupplier registerIf;
    private final BooleanSupplier activeIf;

    private Block block;
    private Item item;
    private Identifier external;
    private Boolean active;

    public CompatBlock(String path, UnaryOperator<BlockBehaviour.Properties> properties, BooleanSupplier registerIf, BooleanSupplier activeIf) {
        this.path = path;
        this.id = Identifier.fromNamespaceAndPath(ForgingTier.ID, path);
        this.properties = properties;
        this.registerIf = registerIf;
        this.activeIf = activeIf;
    }

    public String path() {
        return path;
    }

    /** Our block exists (it may still be inactive). */
    public boolean registered() {
        return block != null;
    }

    /** Our block exists and is useful in this pack: shown, craftable, droppable. */
    public boolean active() {
        if (block == null) return false;
        if (active == null) active = activeIf.getAsBoolean(); // evaluated once registries are complete
        return active;
    }

    public Optional<Item> ownItem() {
        return Optional.ofNullable(item);
    }

    /** The item in use: ours, or the other mod's. */
    public Optional<Item> item() {
        if (item != null) return Optional.of(item);
        return external == null ? Optional.empty() : BuiltInRegistries.ITEM.getOptional(external);
    }

    void onRegister(RegisterEvent event) {
        if (event.getRegistryKey() == Registries.BLOCK) {
            if (!registerIf.getAsBoolean()) return;
            Registry<Block> blocks = event.getRegistry(Registries.BLOCK);
            Optional<Identifier> other = blocks.keySet().stream()
                    .filter(key -> key.getPath().equals(path) && !key.getNamespace().equals(ForgingTier.ID))
                    .min(Comparator.comparing(Identifier::toString));
            if (other.isPresent()) {
                external = other.get();
                LOG.info("Forging Tier: using {} provided by another mod; not registering {}", external, id);
                return;
            }
            event.register(Registries.BLOCK, id, () -> block = new Block(
                    properties.apply(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id)))));
        } else if (event.getRegistryKey() == Registries.ITEM && block != null) {
            event.register(Registries.ITEM, id, () -> item = new BlockItem(block, new Item.Properties()
                    .setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix()));
        }
    }

    /**
     * True when another mod has an item named {@code <material>_<tool kind>} (e.g. {@code cyclic:sandstone_pickaxe}).
     * Name-based on purpose: this runs while datapacks load, before item components are bound, so it must not
     * create ItemStacks.
     */
    public static boolean toolsExist(String material) {
        ToolTypes kinds = ToolTypes.parse(ToolTypes.DEFAULTS);
        for (Identifier key : BuiltInRegistries.ITEM.keySet()) {
            if (key.getNamespace().equals(ForgingTier.ID) || !key.getPath().startsWith(material + "_")) continue;
            String rest = key.getPath().substring(material.length() + 1);
            for (ToolTypes.Suffix suffix : kinds.suffixes())
                if (rest.equals(suffix.suffix())) return true;
        }
        return false;
    }
}
