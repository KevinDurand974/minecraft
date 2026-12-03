package dev.crackstick.client;

import dev.crackstick.CrackStick;
import dev.crackstick.content.CrackStickItem;
import dev.crackstick.content.ThrownCrackStick;
import dev.crackstick.light.DynamicLightMath;
import it.unimi.dsi.fastutil.ints.Int2LongMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Client-only dynamic light: entities carrying a crack stick (held in either hand, dropped, or flying)
 * light the blocks around them. The light is added on top of the vanilla light where the game reads it
 * for rendering (see the mixins), and the chunk sections around a source are rebuilt when it moves
 * to another block.
 */
public final class DynamicLights {
    private static final long[] NONE = new long[0];

    /** Block positions of the current sources. Read from chunk-meshing threads, so swapped, never mutated. */
    private static volatile long[] sources = NONE;
    /** Entity id to the block position it lit last tick, to find what moved. */
    private static Int2LongMap lastPositions = new Int2LongOpenHashMap();
    private static ClientLevel lastLevel;

    private DynamicLights() {}

    /** Brightest dynamic light at {@code pos}, 0 when no source is near. */
    public static int lightAt(BlockPos pos) {
        long[] current = sources;
        if (current.length == 0) return 0;
        int best = 0;
        for (long source : current) {
            int level = DynamicLightMath.levelAt(BlockPos.getX(source) - pos.getX(),
                    BlockPos.getY(source) - pos.getY(), BlockPos.getZ(source) - pos.getZ());
            if (level > best) best = level;
        }
        return best;
    }

    /** Called at the end of each client tick. */
    static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level != lastLevel) {
            lastLevel = level;
            lastPositions = new Int2LongOpenHashMap();
            sources = NONE;
        }
        if (level == null) return;

        Int2LongMap now = new Int2LongOpenHashMap();
        for (Entity entity : level.entitiesForRendering()) {
            if (emitsLight(entity)) now.put(entity.getId(), lightPosition(entity).asLong());
        }
        sources = now.values().toLongArray();

        for (Int2LongMap.Entry entry : now.int2LongEntrySet()) {
            long pos = entry.getLongValue();
            boolean known = lastPositions.containsKey(entry.getIntKey());
            long old = lastPositions.get(entry.getIntKey());
            if (!known || old != pos) {
                markAround(minecraft, pos);
                if (known) markAround(minecraft, old);
            }
        }
        for (Int2LongMap.Entry entry : lastPositions.int2LongEntrySet()) {
            if (!now.containsKey(entry.getIntKey())) markAround(minecraft, entry.getLongValue());
        }
        lastPositions = now;
    }

    private static boolean emitsLight(Entity entity) {
        if (entity instanceof ThrownCrackStick) return true;
        if (entity instanceof ItemEntity item) return isCrackStick(item.getItem());
        if (entity instanceof LivingEntity living) return isCrackStick(living.getMainHandItem()) || isCrackStick(living.getOffhandItem());
        return false;
    }

    private static boolean isCrackStick(ItemStack stack) {
        return stack.getItem() instanceof CrackStickItem;
    }

    /** Living entities light from about hand height, everything else from where it is. */
    private static BlockPos lightPosition(Entity entity) {
        double y = entity instanceof LivingEntity ? entity.getY() + entity.getBbHeight() * 0.5 : entity.getY() + 0.1;
        return BlockPos.containing(entity.getX(), y, entity.getZ());
    }

    private static void markAround(Minecraft minecraft, long pos) {
        int reach = CrackStick.LIGHT_LEVEL;
        int x = BlockPos.getX(pos), y = BlockPos.getY(pos), z = BlockPos.getZ(pos);
        minecraft.levelRenderer.setSectionRangeDirty(
                SectionPos.blockToSectionCoord(x - reach), SectionPos.blockToSectionCoord(y - reach), SectionPos.blockToSectionCoord(z - reach),
                SectionPos.blockToSectionCoord(x + reach), SectionPos.blockToSectionCoord(y + reach), SectionPos.blockToSectionCoord(z + reach));
    }
}
