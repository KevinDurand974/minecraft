package dev.temporal.client;

import com.mojang.math.Axis;
import dev.temporal.TemporalMod;
import dev.temporal.config.ClientConfig;
import dev.temporal.network.TargetLabels;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/** Surface labels only. Mutable gameplay/cache state is read exclusively during extraction. */
final class TargetLabelRenderer {
    private static final ContextKey<List<Label>> LABELS = new ContextKey<>(
            Identifier.fromNamespaceAndPath(TemporalMod.ID, "target_labels"));
    private static ClientLevel cachedLevel;
    private static List<TargetLabels.Entry> targets = List.of();

    private TargetLabelRenderer() {}

    static void registerHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(TargetLabels.TYPE, (payload, context) -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level != null && level.dimension().equals(payload.dimension())) {
                cachedLevel = level;
                targets = payload.entries();
            }
        });
    }

    static void unload(LevelEvent.Unload event) {
        if (event.getLevel() == cachedLevel) {
            cachedLevel = null;
            targets = List.of();
        }
    }

    static List<TargetLabels.Entry> auraTargets(ClientLevel level) {
        return cachedLevel == level ? targets : List.of();
    }

    static void extract(ExtractLevelRenderStateEvent event) {
        List<Label> labels = new ArrayList<>();
        ClientLevel level = event.getLevel();
        if (level == cachedLevel && ClientConfig.SHOW_TARGET_SPEED.getAsBoolean()) {
            Vec3 camera = event.getRenderState().cameraRenderState.pos;
            Font font = Minecraft.getInstance().font;
            for (TargetLabels.Entry target : targets) {
                Vec3 origin = new Vec3(target.pos().getX(), target.pos().getY(), target.pos().getZ());
                if (level.getGameTime() >= target.expiresAt() || origin.add(0.5, 0.5, 0.5).distanceToSqr(camera) > 32 * 32
                        || level.getChunkSource().getChunk(target.pos().getX() >> 4, target.pos().getZ() >> 4, false) == null) {
                    continue;
                }
                var state = level.getBlockState(target.pos());
                if (state.isAir()) continue;
                var shape = state.getShape(level, target.pos());
                AABB bounds = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
                Component text = Component.literal("×" + target.multiplier());
                int width = font.width(text);
                FormattedCharSequence glyphs = text.getVisualOrderText();
                Vec3 relativeCamera = camera.subtract(origin);
                for (FaceLabelLayout.Face face : FaceLabelLayout.faces(bounds.minX, bounds.minY, bounds.minZ,
                        bounds.maxX, bounds.maxY, bounds.maxZ, width, font.lineHeight)) {
                    if (face.scale() > 0 && face.visibleFrom(relativeCamera.x, relativeCamera.y, relativeCamera.z)) {
                        labels.add(new Label(origin.add(face.x(), face.y(), face.z()).subtract(camera), face,
                                glyphs, width, font.lineHeight));
                    }
                }
            }
        }
        event.getRenderState().setRenderData(LABELS, List.copyOf(labels));
    }

    static void submit(SubmitCustomGeometryEvent event) {
        List<Label> labels = event.getLevelRenderState().getRenderData(LABELS);
        if (labels == null) return;
        var pose = event.getPoseStack();
        for (Label label : labels) {
            pose.pushPose();
            pose.translate(label.cameraRelativeAnchor().x, label.cameraRelativeAnchor().y, label.cameraRelativeAnchor().z);
            // Fixed surface orientation: camera rotation never rotates the text away from its block face.
            pose.mulPose(Axis.YP.rotationDegrees(label.face().yaw()));
            pose.mulPose(Axis.XP.rotationDegrees(label.face().pitch()));
            float scale = label.face().scale();
            pose.scale(scale, -scale, scale);
            event.getSubmitNodeCollector().submitText(pose, -label.width() / 2.0F, -label.height() / 2.0F,
                    label.text(), true, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT,
                    0xFFFFFFFF, 0x90000000, 0);
            pose.popPose();
        }
    }

    private record Label(Vec3 cameraRelativeAnchor, FaceLabelLayout.Face face, FormattedCharSequence text,
            int width, int height) {}
}
