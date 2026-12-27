package com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration;

import com.github.ysbbbbbb.kaleidoscopecookery.block.decoration.RedLanternStringAnchorBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.util.LanternStringCurve;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RedLanternStringAnchorBlockEntity extends BaseBlockEntity {
   private static final String OUTGOING_TAG = "Outgoing";
   private static final String INCOMING_TAG = "Incoming";

   private final List<OutgoingConnection> outgoing = Lists.newArrayList();
   private final List<BlockPos> incoming = Lists.newArrayList();

   private boolean removing = false;

   public RedLanternStringAnchorBlockEntity(BlockPos pos, BlockState state) {
      super(ModBlocks.RED_LANTERN_STRING_ANCHOR_BE.get(), pos, state);
   }

   public Direction getFacing() {
      BlockState state = this.getBlockState();
      if (state.hasProperty(RedLanternStringAnchorBlock.FACING)) {
         return state.getValue(RedLanternStringAnchorBlock.FACING);
      }
      return Direction.NORTH;
   }

   public Vec3 getAttachOffset() {
      return RedLanternStringAnchorBlock.getAttachOffset(this.getFacing());
   }

   public Vec3 getWorldAttachPoint() {
      return RedLanternStringAnchorBlock.getWorldAttachPoint(this.worldPosition, this.getFacing());
   }

   public List<OutgoingConnection> getOutgoing() {
      return this.outgoing;
   }

   public boolean hasConnectionWith(BlockPos otherPos) {
      for (OutgoingConnection conn : this.outgoing) {
         if (conn.targetPos.equals(otherPos)) {
            return true;
         }
      }
      return this.incoming.contains(otherPos);
   }

   public boolean hasNoConnections() {
      return this.outgoing.isEmpty() && this.incoming.isEmpty();
   }

   public boolean addOutgoing(BlockPos targetPos) {
      if (this.level == null || this.hasConnectionWith(targetPos)) {
         return false;
      }
      OutgoingConnection conn = new OutgoingConnection(targetPos);
      this.outgoing.add(conn);
      if (!this.level.isClientSide()) {
         this.placeLightsForConnection(conn);
      }
      this.refresh();
      return true;
   }

   public void addIncoming(BlockPos originPos) {
      if (!this.incoming.contains(originPos)) {
         this.incoming.add(originPos);
         this.refresh();
      }
   }

   public void removeOutgoing(BlockPos targetPos, boolean dropItem) {
      Iterator<OutgoingConnection> it = this.outgoing.iterator();
      boolean removed = false;
      while (it.hasNext()) {
         OutgoingConnection conn = it.next();
         if (conn.targetPos.equals(targetPos)) {
            it.remove();
            this.clearLights(conn);
            if (dropItem && this.level != null && !this.level.isClientSide()) {
               this.dropLanternString(this.level, this.worldPosition);
            }
            removed = true;
            break;
         }
      }
      if (removed) {
         if (this.level != null && !this.level.isClientSide() && !this.removing && this.hasNoConnections()) {
            this.level.removeBlock(this.worldPosition, false);
         } else {
            this.refresh();
         }
      }
   }

   public void removeIncoming(BlockPos originPos) {
      if (this.incoming.remove(originPos)) {
         if (this.level != null && !this.level.isClientSide() && !this.removing && this.hasNoConnections()) {
            this.level.removeBlock(this.worldPosition, false);
         } else {
            this.refresh();
         }
      }
   }

   @Override
   public void preRemoveSideEffects(BlockPos pos, BlockState state) {
      if (this.level != null && !this.level.isClientSide()) {
         this.onAnchorRemoved();
      }
      super.preRemoveSideEffects(pos, state);
   }

   public void onAnchorRemoved() {
      if (this.removing || this.level == null || this.level.isClientSide()) {
         return;
      }
      this.removing = true;

      List<OutgoingConnection> outgoingCopy = Lists.newArrayList(this.outgoing);
      this.outgoing.clear();
      for (OutgoingConnection conn : outgoingCopy) {
         this.clearLights(conn);
         if (this.level.isLoaded(conn.targetPos)
             && this.level.getBlockEntity(conn.targetPos) instanceof RedLanternStringAnchorBlockEntity target) {
            target.removeIncoming(this.worldPosition);
         }
         this.dropLanternString(this.level, this.worldPosition);
      }

      List<BlockPos> incomingCopy = Lists.newArrayList(this.incoming);
      this.incoming.clear();
      for (BlockPos originPos : incomingCopy) {
         if (this.level.isLoaded(originPos)
             && this.level.getBlockEntity(originPos) instanceof RedLanternStringAnchorBlockEntity origin) {
            origin.removeOutgoing(this.worldPosition, false);
            this.dropLanternString(this.level, this.worldPosition);
         }
      }
   }

   private void dropLanternString(Level level, BlockPos pos) {
      Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
         new ItemStack(ModItems.RED_LANTERN_STRING.get()));
   }

   private void placeLightsForConnection(OutgoingConnection conn) {
      if (this.level == null || this.level.isClientSide()) {
         return;
      }

      Vec3 start = this.getWorldAttachPoint();
      Vec3 end = getTargetWorldAttachPoint(this.level, conn.targetPos);
      LanternStringCurve curve = LanternStringCurve.build(end.subtract(start));

      for (Vec3 localPos : curve.getLanternPositions()) {
         BlockPos lightPos = BlockPos.containing(start.add(localPos));
         if (this.level.isLoaded(lightPos)
             && this.level.isEmptyBlock(lightPos)
             && this.level.getBrightness(LightLayer.BLOCK, lightPos) < 14) {
            this.level.setBlock(lightPos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 14), Block.UPDATE_CLIENTS);
            conn.litBlocks.add(lightPos);
         }
      }
   }

   private void clearLights(OutgoingConnection conn) {
      if (this.level == null || this.level.isClientSide()) {
         return;
      }
      for (BlockPos lightPos : conn.litBlocks) {
         if (this.level.isLoaded(lightPos) && this.level.getBlockState(lightPos).is(Blocks.LIGHT)) {
            this.level.removeBlock(lightPos, false);
         }
      }
      conn.litBlocks.clear();
   }

   public static Vec3 getTargetWorldAttachPoint(Level level, BlockPos targetPos) {
      if (level.isLoaded(targetPos)
          && level.getBlockEntity(targetPos) instanceof RedLanternStringAnchorBlockEntity targetAnchor) {
         return targetAnchor.getWorldAttachPoint();
      }
      return Vec3.atCenterOf(targetPos);
   }

   public AABB getRenderBoundingBox() {
      AABB box = new AABB(this.worldPosition);
      if (this.level == null || this.outgoing.isEmpty()) {
         return box.inflate(1.0);
      }
      Vec3 start = this.getWorldAttachPoint();
      for (OutgoingConnection conn : this.outgoing) {
         LanternStringCurve curve = conn.getOrComputeCurve(this.level, start);
         AABB curveBox = curve.getLocalBounds().move(start);
         box = box.minmax(curveBox);
      }
      return box.inflate(1.0);
   }

   @Override
   protected void saveAdditional(ValueOutput tag) {
      super.saveAdditional(tag);
      tag.store(OUTGOING_TAG, OutgoingConnection.CODEC.listOf(), this.outgoing);
      tag.store(INCOMING_TAG, BlockPos.CODEC.listOf(), this.incoming);
   }

   @Override
   protected void loadAdditional(ValueInput tag) {
      super.loadAdditional(tag);
      this.outgoing.clear();
      tag.read(OUTGOING_TAG, OutgoingConnection.CODEC.listOf()).ifPresent(list -> {
         for (OutgoingConnection conn : list) {
            this.outgoing.add(conn.copy());
         }
      });

      this.incoming.clear();
      tag.read(INCOMING_TAG, BlockPos.CODEC.listOf()).ifPresent(this.incoming::addAll);
   }

   public static final class OutgoingConnection {
      public static final Codec<OutgoingConnection> CODEC = RecordCodecBuilder.create(instance -> instance.group(
         BlockPos.CODEC.fieldOf("Target").forGetter(OutgoingConnection::getTargetPos),
         BlockPos.CODEC.listOf().optionalFieldOf("LitBlocks", List.of()).forGetter(c -> List.copyOf(c.litBlocks))
      ).apply(instance, OutgoingConnection::new));

      private final BlockPos targetPos;
      private final Set<BlockPos> litBlocks = Sets.newHashSet();

      private Vec3 cachedDelta;
      private LanternStringCurve cachedCurve;

      public OutgoingConnection(BlockPos targetPos) {
         this.targetPos = targetPos;
      }

      private OutgoingConnection(BlockPos targetPos, List<BlockPos> litBlocks) {
         this.targetPos = targetPos;
         this.litBlocks.addAll(litBlocks);
      }

      private OutgoingConnection copy() {
         return new OutgoingConnection(this.targetPos, List.copyOf(this.litBlocks));
      }

      public BlockPos getTargetPos() {
         return this.targetPos;
      }

      public LanternStringCurve getOrComputeCurve(Level level, Vec3 startWorld) {
         Vec3 endWorld = getTargetWorldAttachPoint(level, this.targetPos);
         Vec3 delta = endWorld.subtract(startWorld);
         if (this.cachedCurve == null || this.cachedDelta == null || this.cachedDelta.distanceToSqr(delta) > 1.0E-6) {
            this.cachedDelta = delta;
            this.cachedCurve = LanternStringCurve.build(delta);
         }
         return this.cachedCurve;
      }
   }
}
