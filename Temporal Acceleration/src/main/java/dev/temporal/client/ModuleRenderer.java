package dev.temporal.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.temporal.TemporalMod;
import dev.temporal.config.ClientConfig;
import dev.temporal.content.AcceleratorModules.Module;
import dev.temporal.content.ModContent;
import dev.temporal.network.ModulePackets;
import dev.temporal.rules.ModuleSettings;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Vector3f;

/** Real item-model devices and private zones. Resolved models are never mutated after extraction. */
final class ModuleRenderer {
    private static final ContextKey<View> VIEW = new ContextKey<>(Identifier.fromNamespaceAndPath(TemporalMod.ID, "modules"));
    private static ClientLevel cachedLevel;
    private static List<Module> modules = List.of();
    private static final Set<UUID> zones = new HashSet<>();
    private static ClientLevel controllerLevel;
    private static final Set<net.minecraft.core.BlockPos> controllerZones = new HashSet<>();
    private record TargetKey(net.minecraft.core.BlockPos controller, int slot) {}
    private static ClientLevel targetLevel;
    private static final java.util.LinkedHashMap<TargetKey, dev.temporal.content.TargetLinkItem.Link> targetZones = new java.util.LinkedHashMap<>();
    static void toggleTarget(net.minecraft.core.BlockPos controller, int slot, dev.temporal.content.TargetLinkItem.Link link) {
        var level = Minecraft.getInstance().level;
        if (targetLevel != level) { targetLevel = level; targetZones.clear(); }
        var key = new TargetKey(controller.immutable(), slot);
        if (java.util.Objects.equals(targetZones.get(key), link)) targetZones.remove(key);
        else if (link != null) {
            targetZones.put(key, link);
            if (targetZones.size() > 256) targetZones.remove(targetZones.keySet().iterator().next());
        }
    }
    static void updateTarget(net.minecraft.core.BlockPos controller, int slot, dev.temporal.content.TargetLinkItem.Link link) {
        var key = new TargetKey(controller, slot);
        if (targetZones.containsKey(key) && !java.util.Objects.equals(targetZones.get(key), link)) targetZones.remove(key);
    }
    static boolean controllerZoneVisible(net.minecraft.core.BlockPos pos) {
        return controllerLevel == Minecraft.getInstance().level && controllerZones.contains(pos);
    }
    static void toggleControllerZone(net.minecraft.core.BlockPos pos) {
        var level = Minecraft.getInstance().level;
        if (controllerLevel != level) { controllerLevel = level; controllerZones.clear(); }
        if (!controllerZones.remove(pos)) controllerZones.add(pos.immutable());
    }

    static void registerHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(ModulePackets.Snapshot.TYPE, (payload, context) -> {
            var level = Minecraft.getInstance().level;
            if (level != null && level.dimension().equals(payload.dimension())) {
                if (cachedLevel != level) zones.clear();
                cachedLevel = level;
                modules = payload.modules();
                zones.retainAll(modules.stream().map(Module::id).toList());
            }
        });
        event.register(ModulePackets.Editor.TYPE, (payload, context) -> {
            var minecraft = Minecraft.getInstance();
            if (minecraft.level != null && minecraft.player != null && minecraft.level.dimension().equals(payload.dimension())) {
                minecraft.setScreen(new ModuleScreen(payload));
            }
        });
    }

    static List<Module> auraModules(ClientLevel level) {
        return cachedLevel == level ? modules : List.of();
    }

    static boolean zoneVisible(UUID id) { return zones.contains(id); }
    static void toggleZone(UUID id) { if (!zones.remove(id)) zones.add(id); }
    static void unload(LevelEvent.Unload event) {
        if (event.getLevel() == targetLevel) { targetLevel = null; targetZones.clear(); }
        if (event.getLevel() == controllerLevel) { controllerLevel = null; controllerZones.clear(); }
        if (event.getLevel() == cachedLevel) { cachedLevel = null; modules = List.of(); zones.clear(); }
    }

    static void extract(ExtractLevelRenderStateEvent event) {
        List<Plate> plates = new ArrayList<>();
        List<Zone> outlines = new ArrayList<>();
        var level = event.getLevel();
        Vec3 camera = event.getRenderState().cameraRenderState.pos;
        if (level == cachedLevel) {
            Map<Integer, ItemStackRenderState> models = new HashMap<>();
            for (Module module : modules) {
                Vec3 origin = Vec3.atLowerCornerOf(module.pos());
                if (origin.distanceToSqr(camera) > 128 * 128
                        || level.getChunkSource().getChunk(module.pos().getX() >> 4, module.pos().getZ() >> 4, false) == null) continue;
                var state = level.getBlockState(module.pos());
                if (state.isAir()) continue;
                int color = ModuleSettings.color(module.tier());
                if (zones.contains(module.id()) && ClientConfig.SHOW_ZONES.getAsBoolean()) {
                    int h = module.horizontalRadius();
                    int v = module.verticalRadius();
                    outlines.add(new Zone(new AABB(module.pos().getX() - h, module.pos().getY() - v, module.pos().getZ() - h,
                            module.pos().getX() + h + 1, module.pos().getY() + v + 1, module.pos().getZ() + h + 1)
                            .inflate(0.006).move(-camera.x, -camera.y, -camera.z), color));
                }
                // The protector now renders its complete, static shield through its block model.
                if (ModuleSettings.isProtector(module.tier())) continue;
                var shape = state.getShape(level, module.pos());
                AABB bounds = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
                var model = models.computeIfAbsent(module.tier(), tier -> resolveModel(level, tier));
                if (model.isEmpty()) continue;
                var modelBounds = model.getModelBoundingBox();
                for (var face : FaceLabelLayout.faces(bounds.minX, bounds.minY, bounds.minZ,
                        bounds.maxX, bounds.maxY, bounds.maxZ, 1, 1)) {
                    if (face.normalX() != module.face().getStepX() || face.normalY() != module.face().getStepY()
                            || face.normalZ() != module.face().getStepZ()) continue;
                    double horizontal = face.normalX() != 0 ? bounds.getZsize() : bounds.getXsize();
                    double vertical = face.normalY() != 0 ? bounds.getZsize() : bounds.getYsize();
                    var placement = ModuleModelLayout.fit(horizontal, vertical,
                            modelBounds.minX, modelBounds.minY, modelBounds.minZ,
                            modelBounds.maxX, modelBounds.maxY, modelBounds.maxZ);
                    if (placement.scale() <= 0) continue;
                    plates.add(new Plate(origin.add(face.x(), face.y(), face.z()).subtract(camera), face,
                            placement, model, LevelRenderer.getLightCoords(level, module.pos().relative(module.face()))));
                }
            }
        }
        if (level == controllerLevel && ClientConfig.SHOW_ZONES.getAsBoolean()) {
            var iterator = controllerZones.iterator();
            while (iterator.hasNext()) {
                var pos = iterator.next();
                if (level.getChunkSource().getChunk(pos.getX() >> 4, pos.getZ() >> 4, false) == null) continue;
                if (!level.getBlockState(pos).is(ModContent.CONTROLLER_BLOCK.get())) { iterator.remove(); continue; }
                if (Vec3.atCenterOf(pos).distanceToSqr(camera) > 128 * 128) continue;
                int radius = level.getBlockEntity(pos) instanceof dev.temporal.content.ControllerBlockEntity controller
                        ? controller.radius() : dev.temporal.rules.ControllerRules.RADIUS;
                outlines.add(new Zone(new AABB(pos.getX() - radius, pos.getY() - radius, pos.getZ() - radius,
                        pos.getX() + radius + 1, pos.getY() + radius + 1, pos.getZ() + radius + 1)
                        .inflate(0.006).move(-camera.x, -camera.y, -camera.z), 0x55DDE0));
            }
        }
        if (ClientConfig.SHOW_ZONES.getAsBoolean()) {
            if (level == targetLevel) {
                var iterator = targetZones.entrySet().iterator();
                while (iterator.hasNext()) {
                    var entry = iterator.next();
                    var host = entry.getKey().controller();
                    if (level.getChunkSource().getChunk(host.getX() >> 4, host.getZ() >> 4, false) != null
                            && !level.getBlockState(host).is(ModContent.CONTROLLER_BLOCK.get())) { iterator.remove(); continue; }
                    var link = entry.getValue();
                    if (level.dimension().identifier().toString().equals(link.dimension()))
                        addTargetZone(outlines, link.area(), camera);
                }
            }
            var minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                net.minecraft.core.BlockPos cursor = minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                        && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK ? hit.getBlockPos() : null;
                for (var hand : net.minecraft.world.InteractionHand.values()) {
                    var area = dev.temporal.content.AdvancedTargetLinkItem.preview(minecraft.player.getItemInHand(hand),
                            level.dimension().identifier().toString(), cursor);
                    if (area != null) addTargetZone(outlines, area, camera);
                }
            }
        }
        event.getRenderState().setRenderData(VIEW, new View(List.copyOf(plates), List.copyOf(outlines)));
    }

    private static void addTargetZone(List<Zone> zones, dev.temporal.rules.LinkArea area, Vec3 camera) {
        var box = new AABB(area.minX(), area.minY(), area.minZ(), (double) area.maxX() + 1,
                (double) area.maxY() + 1, (double) area.maxZ() + 1);
        if (box.getCenter().distanceToSqr(camera) > 128 * 128) return;
        zones.add(new Zone(box.inflate(.008).move(-camera.x, -camera.y, -camera.z),
                area.valid() ? 0xFFFFFF : 0xFF4444, 3, true));
    }

    private static ItemStackRenderState resolveModel(ClientLevel level, int tier) {
        var resolved = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(resolved,
                new ItemStack(ModContent.moduleItem(tier)), ItemDisplayContext.NONE, level, null, 0);
        return resolved;
    }

    static void submit(SubmitCustomGeometryEvent event) {
        View view = event.getLevelRenderState().getRenderData(VIEW);
        if (view == null) return;
        var pose = event.getPoseStack();
        for (Plate plate : view.plates()) {
            pose.pushPose();
            pose.translate(plate.anchor().x, plate.anchor().y, plate.anchor().z);
            pose.mulPose(Axis.YP.rotationDegrees(plate.face().yaw()));
            pose.mulPose(Axis.XP.rotationDegrees(plate.face().pitch()));
            var placement = plate.placement();
            pose.scale(placement.scale(), placement.scale(), placement.scale());
            pose.translate(placement.x(), placement.y(), placement.z());
            plate.model().submit(pose, event.getSubmitNodeCollector(), plate.light(), OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        for (Zone zone : view.zones()) {
            // Vanilla's translucent, depth-tested, double-sided quads do not write depth.
            event.getSubmitNodeCollector().submitCustomGeometry(pose, RenderTypes.debugQuads(),
                    (matrix, buffer) -> {
                        walls(matrix, buffer, zone);
                        if (zone.frame()) frame(matrix, buffer, zone);
                    });
            event.getSubmitNodeCollector().submitCustomGeometry(pose, RenderTypes.lines(),
                    (matrix, buffer) -> outline(matrix, buffer, zone));
        }
    }

    private static void walls(PoseStack.Pose pose, VertexConsumer buffer, Zone zone) {
        quads(pose, buffer, zone.box(), (zone.color() & 0x00FFFFFF) | 0x18000000);
    }

    private static void frame(PoseStack.Pose pose, VertexConsumer buffer, Zone zone) {
        AABB box = zone.box();
        for (var beam : dev.temporal.rules.ZoneFrame.corners(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ))
            quads(pose, buffer, new AABB(beam.minX(), beam.minY(), beam.minZ(), beam.maxX(), beam.maxY(), beam.maxZ()), zone.color());
    }

    private static void quads(PoseStack.Pose pose, VertexConsumer buffer, AABB box, int color) {
        double[][] coordinates = {{box.minX, box.maxX}, {box.minY, box.maxY}, {box.minZ, box.maxZ}};
        for (int axis = 0; axis < 3; axis++) {
            for (int side = 0; side < 2; side++) {
                for (int corner = 0; corner < 4; corner++) {
                    double[] vertex = new double[3];
                    vertex[axis] = coordinates[axis][side];
                    vertex[(axis + 1) % 3] = coordinates[(axis + 1) % 3][corner == 1 || corner == 2 ? 1 : 0];
                    vertex[(axis + 2) % 3] = coordinates[(axis + 2) % 3][corner >= 2 ? 1 : 0];
                    buffer.addVertex(pose, (float) vertex[0], (float) vertex[1], (float) vertex[2]).setColor(color);
                }
            }
        }
    }

    private static void outline(PoseStack.Pose pose, VertexConsumer buffer, Zone zone) {
        AABB box = zone.box();
        double[][] coordinates = {{box.minX, box.maxX}, {box.minY, box.maxY}, {box.minZ, box.maxZ}};
        for (int axis = 0; axis < 3; axis++) {
            Vector3f normal = new Vector3f(axis == 0 ? 1 : 0, axis == 1 ? 1 : 0, axis == 2 ? 1 : 0);
            for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) {
                double[] start = new double[3];
                start[axis] = coordinates[axis][0];
                start[(axis + 1) % 3] = coordinates[(axis + 1) % 3][a];
                start[(axis + 2) % 3] = coordinates[(axis + 2) % 3][b];
                buffer.addVertex(pose, (float) start[0], (float) start[1], (float) start[2])
                        .setColor(zone.color()).setNormal(pose, normal).setLineWidth(zone.width());
                start[axis] = coordinates[axis][1];
                buffer.addVertex(pose, (float) start[0], (float) start[1], (float) start[2])
                        .setColor(zone.color()).setNormal(pose, normal).setLineWidth(zone.width());
            }
        }
    }

    private record Plate(Vec3 anchor, FaceLabelLayout.Face face, ModuleModelLayout.Placement placement,
                         ItemStackRenderState model, int light) {}
    private record Zone(AABB box, int color, float width, boolean frame) {
        Zone(AABB box, int color) { this(box, color, 2, false); }
        Zone { color |= 0xFF000000; }
    }
    private record View(List<Plate> plates, List<Zone> zones) {}
    private ModuleRenderer() {}
}
