package dev.temporal.content;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.temporal.TemporalMod;
import dev.temporal.config.ServerConfig;
import dev.temporal.rules.ModuleSettings;
import dev.temporal.rules.AccelerationLimits;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Dimension-owned face attachments. Never replaces a host block or its BlockEntity, never loads chunks. */
public final class AcceleratorModules extends SavedData {
    public static final int MAX_MODULES = 256;
    public record Module(UUID id, BlockPos pos, Direction face, Identifier host, UUID owner,
                         int tier, int horizontalRadius, int verticalRadius, int speedPercent) {
        public static final Codec<Module> CODEC = RecordCodecBuilder.<Module>create(i -> i.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Module::id),
                BlockPos.CODEC.fieldOf("pos").forGetter(Module::pos),
                Direction.CODEC.fieldOf("face").forGetter(Module::face),
                Identifier.CODEC.fieldOf("host").forGetter(Module::host),
                UUIDUtil.CODEC.fieldOf("owner").forGetter(Module::owner),
                Codec.intRange(0, ModuleSettings.VARIANT_COUNT - 1).fieldOf("tier").forGetter(Module::tier),
                Codec.intRange(0, 16).optionalFieldOf("horizontalRadius").forGetter(m -> java.util.Optional.of(m.horizontalRadius())),
                Codec.intRange(0, 16).optionalFieldOf("verticalRadius").forGetter(m -> java.util.Optional.of(m.verticalRadius())),
                Codec.intRange(0, 16).optionalFieldOf("radius", 0).forGetter(m -> 0),
                Codec.intRange(0, AccelerationLimits.MAX_BLOCK_SPEED_PERCENT).fieldOf("speed").forGetter(Module::speedPercent)
        ).apply(i, (id, pos, face, host, owner, tier, horizontal, vertical, legacy, speed) ->
                new Module(id, pos, face, host, owner, tier, horizontal.orElse(legacy), vertical.orElse(legacy), speed)));

        public Module {
            pos = pos.immutable();
            speedPercent = new ModuleSettings(tier, horizontalRadius, verticalRadius, speedPercent).speedPercent();
        }

        public ModuleSettings effective() {
            if (ModuleSettings.blocksAcceleration(tier)) {
                int min = ModuleSettings.minimumRadius(tier);
                int max = ServerConfig.moduleMaxHorizontalRadius(tier);
                return new ModuleSettings(tier, Math.clamp(horizontalRadius, min, max),
                        Math.clamp(verticalRadius, min, max), 0);
            }
            return new ModuleSettings(tier, horizontalRadius, verticalRadius, speedPercent)
                    .limitedTo(ServerConfig.moduleMaxHorizontalRadius(tier), ServerConfig.moduleMaxVerticalRadius(tier),
                            ServerConfig.moduleMaxSpeed(tier));
        }

        public Module configured(int horizontalRadius, int verticalRadius, int speedPercent) {
            return new Module(id, pos, face, host, owner, tier, horizontalRadius, verticalRadius, speedPercent);
        }
    }

    public static final Codec<AcceleratorModules> CODEC = Module.CODEC.listOf(0, MAX_MODULES)
            .fieldOf("modules").xmap(AcceleratorModules::new, AcceleratorModules::modules).codec();
    private static final SavedDataType<AcceleratorModules> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(TemporalMod.ID, "accelerator_modules"), AcceleratorModules::new, CODEC);
    private final Map<BlockPos, Module> modules = new LinkedHashMap<>();

    public AcceleratorModules() {}
    private AcceleratorModules(List<Module> values) { values.forEach(m -> modules.put(m.pos(), m)); }
    public static AcceleratorModules get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }
    public List<Module> modules() { return List.copyOf(modules.values()); }
    public Module at(BlockPos pos) { return modules.get(pos); }

    public boolean install(Module module) {
        if (modules.size() >= MAX_MODULES || modules.containsKey(module.pos())) return false;
        modules.put(module.pos(), module);
        setDirty();
        return true;
    }

    private long revision;
    public long revision() { return revision; }

    @Override public void setDirty() {
        revision++;
        super.setDirty();
    }

    public void update(Module module) {
        Module old = modules.get(module.pos());
        if (old != null && old.id().equals(module.id()) && !old.equals(module)) {
            modules.put(module.pos(), module);
            setDirty();
        }
    }

    public Module remove(BlockPos pos) {
        Module old = modules.remove(pos);
        if (old != null) setDirty();
        return old;
    }
}
