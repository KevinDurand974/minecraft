package dev.temporal.content;

import dev.temporal.engine.AccelerationEngine;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** One physical, non-stackable link. Coordinates alone are never authoritative. */
public class TargetLinkItem extends Item {
    public record Link(String dimension, BlockPos pos, UUID incarnation, BlockPos end) {
        public Link(String dimension, BlockPos pos, UUID incarnation) { this(dimension, pos, incarnation, null); }
        public dev.temporal.rules.LinkArea area() {
            BlockPos b = end == null ? pos : end;
            return new dev.temporal.rules.LinkArea(pos.getX(), pos.getY(), pos.getZ(), b.getX(), b.getY(), b.getZ());
        }
        public Iterable<BlockPos> positions() {
            var a = area();
            if (!a.valid()) return java.util.List.of();
            return BlockPos.betweenClosed(a.minX(), a.minY(), a.minZ(), a.maxX(), a.maxY(), a.maxZ());
        }
        public boolean sameTarget(Link other) {
            if (other == null || !dimension.equals(other.dimension)) return false;
            var a = area(); var b = other.area();
            return a.minX() == b.minX() && a.minY() == b.minY() && a.minZ() == b.minZ()
                    && a.maxX() == b.maxX() && a.maxY() == b.maxY() && a.maxZ() == b.maxZ();
        }
    }
    public TargetLinkItem(Properties properties) { super(properties.stacksTo(1)); }

    public static Link link(ItemStack stack) {
        if (!(stack.getItem() instanceof TargetLinkItem)) return null;
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        try {
            String dimension = tag.getStringOr("temporal_dimension", "");
            if (dimension.isEmpty() || !tag.contains("temporal_position")) return null;
            boolean advanced = stack.getItem() instanceof AdvancedTargetLinkItem;
            if (advanced && (!tag.contains("temporal_area_end") || tag.getBooleanOr("temporal_selecting", false))) return null;
            var result = new Link(dimension, BlockPos.of(tag.getLongOr("temporal_position", 0)),
                    UUID.fromString(tag.getStringOr("temporal_incarnation", "")),
                    advanced ? BlockPos.of(tag.getLongOr("temporal_area_end", 0)) : null);
            return result.area().valid() ? result : null;
        } catch (IllegalArgumentException exception) { return null; }
    }

    public static boolean valid(ServerLevel level, Link link) {
        if (link == null || !link.area().valid() || !level.dimension().identifier().toString().equals(link.dimension())) return false;
        if (link.end() == null) return LinkAnchors.get(level).valid(level, link.pos(), link.incarnation());
        for (BlockPos pos : link.positions()) if (LinkAnchors.loaded(level, pos) == null) return false;
        return true;
    }

    @Override public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) { return useOn(context); }
    @Override public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)
                || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        if (player.isSpectator() || !player.mayUseItemAt(context.getClickedPos(), context.getClickedFace(), context.getItemInHand()))
            return InteractionResult.FAIL;
        if (!AccelerationEngine.canLink(level, context.getClickedPos())) {
            player.sendSystemMessage(Component.translatable("message.temporal.invalid_target"));
            return InteractionResult.FAIL;
        }
        var anchor = LinkAnchors.get(level).bind(level, context.getClickedPos());
        if (anchor == null) return InteractionResult.FAIL;
        CustomData.update(DataComponents.CUSTOM_DATA, context.getItemInHand(), tag -> {
            tag.putString("temporal_dimension", level.dimension().identifier().toString());
            tag.putLong("temporal_position", anchor.pos().asLong());
            tag.putString("temporal_incarnation", anchor.id().toString());
        });
        player.sendSystemMessage(Component.translatable("message.temporal.target_bound",
                anchor.pos().getX(), anchor.pos().getY(), anchor.pos().getZ()));
        return InteractionResult.SUCCESS;
    }

    public static void tooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof TargetLinkItem)) return;
        Link link = link(event.getItemStack());
        boolean advanced = event.getItemStack().getItem() instanceof AdvancedTargetLinkItem;
        event.getToolTip().add(Component.translatable(advanced
                ? link == null ? "tooltip.temporal.area_unbound" : "tooltip.temporal.area_linked"
                : link == null ? "tooltip.temporal.unbound" : "tooltip.temporal.linked"));
        if (link != null) event.getToolTip().add(Component.literal(link.dimension() + " · "
                + link.pos().getX() + ", " + link.pos().getY() + ", " + link.pos().getZ()));
        if (link != null && link.end() != null) event.getToolTip().add(Component.literal("→ "
                + link.end().getX() + ", " + link.end().getY() + ", " + link.end().getZ() + " · " + link.area().volume()));
    }
}
