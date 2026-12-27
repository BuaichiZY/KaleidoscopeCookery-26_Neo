package com.github.ysbbbbbb.kaleidoscopecookery.client.runtime.render;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration.RedLanternStringAnchorBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.client.runtime.model.RuntimeRedLanternModel;
import com.github.ysbbbbbb.kaleidoscopecookery.util.LanternStringCurve;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class RuntimeRedLanternStringAnchorRenderer
   implements BlockEntityRenderer<RedLanternStringAnchorBlockEntity, RuntimeRedLanternStringAnchorRenderer.State> {
   private static final Identifier LANTERN_TEXTURE = Identifier.fromNamespaceAndPath(
      "kaleidoscope_cookery", "textures/entity/red_lantern.png"
   );
   private static final float ROPE_HALF_WIDTH = 0.05F;
   private static final float LANTERN_SCALE = 1.0F;

   private final RuntimeRedLanternModel lanternModel;

   public RuntimeRedLanternStringAnchorRenderer(BlockEntityRendererProvider.Context context) {
      this.lanternModel = new RuntimeRedLanternModel(context.bakeLayer(RuntimeRedLanternModel.LAYER_LOCATION));
   }

   @Override
   public State createRenderState() {
      return new State();
   }

   @Override
   public boolean shouldRenderOffScreen() {
      return true;
   }

   @Override
   public int getViewDistance() {
      return 128;
   }

   @Override
   public AABB getRenderBoundingBox(RedLanternStringAnchorBlockEntity blockEntity) {
      return blockEntity.getRenderBoundingBox();
   }

   @Override
   public void extractRenderState(
      RedLanternStringAnchorBlockEntity anchor,
      State state,
      float partialTick,
      Vec3 cameraPosition,
      ModelFeatureRenderer.CrumblingOverlay breakProgress
   ) {
      BlockEntityRenderer.super.extractRenderState(anchor, state, partialTick, cameraPosition, breakProgress);
      Level level = anchor.getLevel();
      if (level == null || anchor.getOutgoing().isEmpty()) {
         state.connections = List.of();
         return;
      }

      state.attachOffset = anchor.getAttachOffset();
      state.time = level.getGameTime() + partialTick;
      state.rainLevel = level.getRainLevel(partialTick);
      state.thunderLevel = level.getThunderLevel(partialTick);

      Vec3 startWorld = anchor.getWorldAttachPoint();
      List<ConnectionData> list = new ArrayList<>(anchor.getOutgoing().size());
      for (RedLanternStringAnchorBlockEntity.OutgoingConnection conn : anchor.getOutgoing()) {
         LanternStringCurve curve = conn.getOrComputeCurve(level, startWorld);
         Vec3[] points = curve.getPoints();
         int[] lights = new int[points.length];
         for (int i = 0; i < points.length; i++) {
            lights[i] = LightCoordsUtil.getLightCoords(level, BlockPos.containing(startWorld.add(points[i])));
         }
         list.add(new ConnectionData(points, lights, List.copyOf(curve.getLanternPositions())));
      }
      state.connections = list;
   }

   @Override
   public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
      if (state.connections.isEmpty()) {
         return;
      }

      poseStack.pushPose();
      poseStack.translate(state.attachOffset.x, state.attachOffset.y, state.attachOffset.z);

      for (ConnectionData conn : state.connections) {
         this.submitLeashRope(conn.points(), conn.lights(), poseStack, collector);
         this.submitLanterns(conn.lanternPositions(), state.time, state.rainLevel, state.thunderLevel,
            poseStack, collector, state.breakProgress);
      }

      poseStack.popPose();
   }

   private void submitLeashRope(Vec3[] points, int[] lights, PoseStack poseStack, SubmitNodeCollector collector) {
      if (points.length < 2) {
         return;
      }
      float[] sideXs = new float[points.length];
      float[] sideZs = new float[points.length];

      for (int i = 0; i < points.length; i++) {
         Vec3 pPrev = points[Math.max(0, i - 1)];
         Vec3 pNext = points[Math.min(points.length - 1, i + 1)];
         float dx = (float)(pNext.x - pPrev.x);
         float dz = (float)(pNext.z - pPrev.z);
         float sq = dx * dx + dz * dz;
         if (sq > 1.0E-6F) {
            float invHoriz = Mth.invSqrt(sq);
            sideXs[i] = dz * invHoriz * ROPE_HALF_WIDTH;
            sideZs[i] = -dx * invHoriz * ROPE_HALF_WIDTH;
         } else {
            sideXs[i] = ROPE_HALF_WIDTH;
            sideZs[i] = 0.0F;
         }
      }

      collector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, consumer) -> {
         Matrix4f matrix = pose.pose();
         emitLeashStrip(consumer, matrix, points, lights, sideXs, null, sideZs);
         emitLeashStrip(consumer, matrix, points, lights, null, ROPE_HALF_WIDTH, null);
      });
   }

   private static void emitLeashStrip(
      VertexConsumer consumer, Matrix4f matrix,
      Vec3[] points, int[] lights,
      @Nullable float[] oxArr,
      @Nullable Float fixedOy,
      @Nullable float[] ozArr
   ) {
      for (int i = 0; i < points.length; i++) {
         float px = (float)points[i].x;
         float py = (float)points[i].y;
         float pz = (float)points[i].z;
         float ox = oxArr != null ? oxArr[i] : 0.0F;
         float oy = fixedOy != null ? fixedOy : 0.0F;
         float oz = ozArr != null ? ozArr[i] : 0.0F;

         float shade = (i & 1) == 0 ? 1.0F : 0.72F;
         float r = 0.62F * shade;
         float g = 0.48F * shade;
         float b = 0.28F * shade;
         int light = lights[i];

         if (i == 0) {
            consumer.addVertex(matrix, px - ox, py - oy, pz - oz).setColor(r, g, b, 1.0F).setLight(light);
         }
         consumer.addVertex(matrix, px - ox, py - oy, pz - oz).setColor(r, g, b, 1.0F).setLight(light);
         consumer.addVertex(matrix, px + ox, py + oy, pz + oz).setColor(r, g, b, 1.0F).setLight(light);
         if (i == points.length - 1) {
            consumer.addVertex(matrix, px + ox, py + oy, pz + oz).setColor(r, g, b, 1.0F).setLight(light);
         }
      }
   }

   private void submitLanterns(
      List<Vec3> positions, float time, float rainLevel, float thunderLevel,
      PoseStack poseStack, SubmitNodeCollector collector,
      @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress
   ) {
      if (positions.isEmpty()) {
         return;
      }

      float swayZAmplitude = 2.5F + rainLevel * 5.0F + thunderLevel * 7.5F;
      float gustAmplitude = rainLevel * 1.5F + thunderLevel * 3.0F;
      float swayXAmplitude = 0.8F + rainLevel * 2.2F + thunderLevel * 3.5F;

      for (int i = 0; i < positions.size(); i++) {
         Vec3 pos = positions.get(i);
         float swayZ = Mth.sin(time * 0.06F + i * 1.3F) * swayZAmplitude
                       + Mth.sin(time * 0.13F + i * 2.1F) * gustAmplitude;
         float swayX = Mth.cos(time * 0.05F + i * 1.7F) * swayXAmplitude;

         poseStack.pushPose();
         poseStack.translate(pos.x, pos.y, pos.z);
         poseStack.rotateDegrees(Axis.ZP, swayZ);
         poseStack.rotateDegrees(Axis.XP, swayX);
         poseStack.scale(LANTERN_SCALE, LANTERN_SCALE, LANTERN_SCALE);
         poseStack.rotateDegrees(Axis.ZP, 180.0F);
         poseStack.translate(0.0, -8.5 / 16.0, 0.0);

         collector.submitModel(
            this.lanternModel, Unit.INSTANCE, poseStack, LANTERN_TEXTURE,
            LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0
         );
         if (breakProgress != null) {
            collector.order(1).submitCrumblingOverlay(
               this.lanternModel, Unit.INSTANCE, poseStack, this.lanternModel.renderType(LANTERN_TEXTURE),
               LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1, breakProgress
            );
         }
         poseStack.popPose();
      }
   }

   private record ConnectionData(Vec3[] points, int[] lights, List<Vec3> lanternPositions) {
   }

   public static final class State extends BlockEntityRenderState {
      private Vec3 attachOffset = Vec3.ZERO;
      private float time;
      private float rainLevel;
      private float thunderLevel;
      private List<ConnectionData> connections = List.of();
   }
}
