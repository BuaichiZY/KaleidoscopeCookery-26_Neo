package com.github.ysbbbbbb.kaleidoscopecookery.client.runtime.render;

import com.github.ysbbbbbb.kaleidoscopecookery.block.food.ColdCutHamSlicesBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.food.ColdCutHamSlicesBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.client.runtime.model.RuntimeColdCutHamSlicesModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RuntimeColdCutHamSlicesRenderer
   implements BlockEntityRenderer<ColdCutHamSlicesBlockEntity, RuntimeColdCutHamSlicesRenderer.State> {
   private static final Identifier TEXTURE = Identifier.parse("kaleidoscope_cookery:textures/block/cold_cut_ham_slices.png");
   private final RuntimeColdCutHamSlicesModel model;

   public RuntimeColdCutHamSlicesRenderer(BlockEntityRendererProvider.Context context) {
      this.model = new RuntimeColdCutHamSlicesModel(context.bakeLayer(RuntimeColdCutHamSlicesModel.LAYER_LOCATION));
   }

   @Override
   public State createRenderState() {
      return new State();
   }

   @Override
   public void extractRenderState(ColdCutHamSlicesBlockEntity entity, State state, float delta,
                                  Vec3 camera, ModelFeatureRenderer.CrumblingOverlay breaking) {
      BlockEntityRenderer.super.extractRenderState(entity, state, delta, camera, breaking);
      var blockState = entity.getBlockState();
      var food = (ColdCutHamSlicesBlock)blockState.getBlock();
      state.bites = blockState.getValue(food.getBites());
      state.yaw = 180 - blockState.getValue(BlockStateProperties.HORIZONTAL_FACING).get2DDataValue() * 90;
   }

   @Override
   public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
      pose.pushPose();
      pose.translate(0.5, 1.5, 0.5);
      pose.rotateDegrees(Axis.ZN, 180.0F);
      pose.rotateDegrees(Axis.YN, state.yaw);
      collector.submitModel(this.model, state.bites, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
      if (state.breakProgress != null) {
         collector.order(1).submitCrumblingOverlay(
            this.model, state.bites, pose, this.model.renderType(TEXTURE), state.lightCoords,
            OverlayTexture.NO_OVERLAY, -1, state.breakProgress
         );
      }
      pose.popPose();
   }

   @Override
   public AABB getRenderBoundingBox(ColdCutHamSlicesBlockEntity entity) {
      return new AABB(entity.getBlockPos()).inflate(1, 0, 1);
   }

   public static final class State extends BlockEntityRenderState {
      private int bites;
      private int yaw;
   }
}
