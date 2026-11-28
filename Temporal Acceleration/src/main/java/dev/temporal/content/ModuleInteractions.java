package dev.temporal.content;

import dev.temporal.config.ServerConfig;
import dev.temporal.network.ModulePackets;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** All inventory mutations and edits are validated on the server; the client only requests changes. */
public final class ModuleInteractions {
    private ModuleInteractions() {}

    static boolean mayUse(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return player.isAlive() && !player.isSpectator() && player.mayBuild() && level.hasChunkAt(pos)
                && level.getWorldBorder().isWithinBounds(pos) && level.mayInteract(player, pos)
                && player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos))
                        <= Math.pow(player.blockInteractionRange() + 1, 2);
    }

    private static boolean wrench(Player player) {
        return player.getMainHandItem().is(ModContent.WRENCH) || player.getOffhandItem().is(ModContent.WRENCH);
    }

    public static InteractionResult install(UseOnContext context, int tier) {
        if (context.getPlayer() == null) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos();
        if (!mayUse(player, level, pos) || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        if (!ServerConfig.moduleEnabled(tier)) {
            player.sendSystemMessage(Component.translatable("message.temporal.modules_disabled"));
            return InteractionResult.FAIL;
        }
        var state = level.getBlockState(pos);
        if (state.isAir()) return InteractionResult.FAIL;
        var module = new AcceleratorModules.Module(UUID.randomUUID(), pos, context.getClickedFace(),
                BuiltInRegistries.BLOCK.getKey(state.getBlock()), player.getUUID(), tier,
                0, 0, Math.min(100, ServerConfig.moduleMaxSpeed(tier)));
        if (!AcceleratorModules.get(level).install(module)) {
            player.sendSystemMessage(Component.translatable("message.temporal.module_full"));
            return InteractionResult.FAIL;
        }
        if (!player.hasInfiniteMaterials()) context.getItemInHand().shrink(1);
        broadcast(level);
        return InteractionResult.SUCCESS;
    }

    public static InteractionResult open(UseOnContext context) {
        if (context.getPlayer() == null) return InteractionResult.PASS;
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos();
        if (!mayUse(player, level, pos) || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        var module = AcceleratorModules.get(level).at(pos);
        if (module == null) return InteractionResult.PASS;
        if (!owns(module, player)) {
            player.sendSystemMessage(Component.translatable("message.temporal.module_owned"));
            return InteractionResult.FAIL;
        }
        if (!module.host().equals(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()))) {
            return InteractionResult.FAIL;
        }
        if (player.isShiftKeyDown()) {
            configure(player, new ModulePackets.Edit(pos, module.id(), 0, 0, 0, true));
            return InteractionResult.SUCCESS;
        }
        if (module.tier() == dev.temporal.rules.ModuleSettings.PROTECTION_TIER) {
            player.sendSystemMessage(Component.translatable("message.temporal.protection_remove"));
            return InteractionResult.SUCCESS;
        }
        if (!ServerConfig.moduleEnabled(module.tier())) {
            player.sendSystemMessage(Component.translatable("message.temporal.modules_disabled"));
            return InteractionResult.FAIL;
        }
        var settings = module.effective();
        PacketDistributor.sendToPlayer(player, new ModulePackets.Editor(level.dimension(),
                module.configured(settings.horizontalRadius(), settings.verticalRadius(), settings.speedPercent()),
                ServerConfig.moduleMaxHorizontalRadius(module.tier()), ServerConfig.moduleMaxVerticalRadius(module.tier()),
                ServerConfig.moduleMaxSpeed(module.tier())));
        return InteractionResult.SUCCESS;
    }

    public static void configure(Player sender, ModulePackets.Edit request) {
        if (!(sender instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)
                || !wrench(player) || !mayUse(player, level, request.pos())) return;
        var data = AcceleratorModules.get(level);
        var module = data.at(request.pos());
        if (module == null || !module.id().equals(request.id()) || !owns(module, player)
                || !module.host().equals(BuiltInRegistries.BLOCK.getKey(level.getBlockState(request.pos()).getBlock()))) return;
        if (request.remove()) {
            if (dev.temporal.rules.ModuleSettings.isProtector(module.tier())) {
                // Successful native block removal clears the record and emits one loot drop.
                // A canceled player break must leave ownership, protection and inventory untouched.
                WrenchInteractions.dismantle(player, level, request.pos());
                return;
            }
            data.remove(request.pos());
            give(player, module.tier());
        } else {
            if (!ServerConfig.moduleEnabled(module.tier())) return;
            int minimum = dev.temporal.rules.ModuleSettings.minimumRadius(module.tier());
            if (request.horizontalRadius() < minimum || request.horizontalRadius() > ServerConfig.moduleMaxHorizontalRadius(module.tier())
                    || request.verticalRadius() < minimum || request.verticalRadius() > ServerConfig.moduleMaxVerticalRadius(module.tier())
                    || request.speedPercent() < dev.temporal.rules.ModuleSettings.minimumSpeed(module.tier())
                    || request.speedPercent() > ServerConfig.moduleMaxSpeed(module.tier())) return;
            data.update(module.configured(request.horizontalRadius(), request.verticalRadius(), request.speedPercent()));
        }
        broadcast(level);
    }

    static boolean owns(AcceleratorModules.Module module, ServerPlayer player) {
        return module.owner().equals(player.getUUID()) || module.owner().equals(new UUID(0, 0));
    }

    private static void give(ServerPlayer player, int tier) {
        ItemStack stack = new ItemStack(ModContent.moduleItem(tier));
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    public static java.util.List<AcceleratorModules.Module> snapshot(ServerLevel level) {
        return AcceleratorModules.get(level).modules().stream().map(module -> {
            var effective = module.effective();
            return module.configured(effective.horizontalRadius(), effective.verticalRadius(),
                    ServerConfig.moduleEnabled(module.tier()) ? effective.speedPercent()
                            : dev.temporal.rules.ModuleSettings.minimumSpeed(module.tier()));
        }).toList();
    }

    public static void broadcast(ServerLevel level) {
        PacketDistributor.sendToPlayersInDimension(level,
                new ModulePackets.Snapshot(level.dimension(), snapshot(level)));
    }
}
