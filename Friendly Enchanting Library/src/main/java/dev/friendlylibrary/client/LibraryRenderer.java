package dev.friendlylibrary.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.friendlylibrary.FriendlyLibrary;
import dev.friendlylibrary.content.LibraryBlockEntity;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;
import org.jspecify.annotations.Nullable;

/** Draws the mini bookshelf floating above the base: it bobs and turns towards the nearest player like the enchanting table book. */
public final class LibraryRenderer implements BlockEntityRenderer<LibraryBlockEntity, LibraryRenderer.State> {
    public static final Identifier SHELF_MODEL = Identifier.fromNamespaceAndPath(FriendlyLibrary.ID, "block/library_shelf");
    public static final StandaloneModelKey<BlockStateModelPart> SHELF_KEY = new StandaloneModelKey<>(SHELF_MODEL::toString);
    public static final UnbakedStandaloneModel<BlockStateModelPart> SHELF_UNBAKED = SimpleUnbakedStandaloneModel.simpleModelWrapper(SHELF_MODEL);

    public static final class State extends BlockEntityRenderState {
        float time;
        float yRot;
    }

    public LibraryRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(LibraryBlockEntity entity, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTicks, camera, breakProgress);
        state.time = entity.time + partialTicks;
        state.yRot = entity.oRot + LibraryBlockEntity.wrapRadians(entity.rot - entity.oRot) * partialTicks;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        BlockStateModelPart shelf = Minecraft.getInstance().getModelManager().getStandaloneModel(SHELF_KEY);
        if (shelf == null) return;
        pose.pushPose();
        // Centre of the 6px cube: base top (12px) + a 2px gap + half the cube (3px), plus a gentle bob.
        pose.translate(0.5F, 17F / 16F + Mth.sin(state.time * 0.1F) * 0.02F, 0.5F);
        pose.mulPose(Axis.YP.rotation(-state.yRot));
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitBlockModel(pose, Sheets.cutoutBlockSheet(), List.of(shelf), BlockModelRenderState.EMPTY_TINTS,
                state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    /** The shelf rises above the block, so widen the culling box like the vanilla enchanting table does. */
    @Override
    public AABB getRenderBoundingBox(LibraryBlockEntity entity) {
        var pos = entity.getBlockPos();
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1.5, pos.getZ() + 1);
    }
}
