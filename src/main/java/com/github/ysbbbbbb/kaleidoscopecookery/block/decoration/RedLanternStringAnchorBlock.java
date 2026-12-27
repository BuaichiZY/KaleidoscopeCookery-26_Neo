package com.github.ysbbbbbb.kaleidoscopecookery.block.decoration;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration.RedLanternStringAnchorBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRegistrationProperties;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class RedLanternStringAnchorBlock extends DirectionalBlock implements EntityBlock {
   public static final MapCodec<RedLanternStringAnchorBlock> CODEC = simpleCodec(p -> new RedLanternStringAnchorBlock());

   private static final VoxelShape NORTH_SHAPE = Block.box(6.0, 6.0, 12.0, 10.0, 10.0, 16.0);
   private static final VoxelShape SOUTH_SHAPE = Block.box(6.0, 6.0, 0.0, 10.0, 10.0, 4.0);
   private static final VoxelShape WEST_SHAPE = Block.box(12.0, 6.0, 6.0, 16.0, 10.0, 10.0);
   private static final VoxelShape EAST_SHAPE = Block.box(0.0, 6.0, 6.0, 4.0, 10.0, 10.0);
   private static final VoxelShape DOWN_SHAPE = Block.box(6.0, 12.0, 6.0, 10.0, 16.0, 10.0);
   private static final VoxelShape UP_SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 4.0, 10.0);

   public RedLanternStringAnchorBlock() {
      super(ModRegistrationProperties.blockProperties()
         .mapColor(MapColor.WOOD)
         .strength(0.2F)
         .sound(SoundType.WOOL)
         .noOcclusion()
         .noCollision());
      this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
   }

   @Override
   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
      builder.add(FACING);
   }

   @Override
   public BlockState rotate(BlockState state, Rotation rotation) {
      return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
   }

   @Override
   public BlockState mirror(BlockState state, Mirror mirror) {
      return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
   }

   @Override
   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return switch (state.getValue(FACING)) {
         case NORTH -> NORTH_SHAPE;
         case SOUTH -> SOUTH_SHAPE;
         case WEST -> WEST_SHAPE;
         case EAST -> EAST_SHAPE;
         case DOWN -> DOWN_SHAPE;
         case UP -> UP_SHAPE;
      };
   }

   @Override
   public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
      Direction facing = state.getValue(FACING);
      BlockPos attachedPos = pos.relative(facing.getOpposite());
      BlockState attachedState = level.getBlockState(attachedPos);
      return !attachedState.isAir() && !attachedState.canBeReplaced();
   }

   @Override
   protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
                                  @Nullable Orientation orientation, boolean movedByPiston) {
      if (!level.isClientSide() && !state.canSurvive(level, pos)) {
         level.removeBlock(pos, false);
      }
   }

   @Override
   public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
      return new ItemStack(ModItems.RED_LANTERN_STRING.get());
   }

   @Nullable
   @Override
   public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
      return new RedLanternStringAnchorBlockEntity(pos, state);
   }

   public static Vec3 getAttachOffset(Direction facing) {
      return switch (facing) {
         case NORTH -> new Vec3(0.5, 0.5, 0.875);
         case SOUTH -> new Vec3(0.5, 0.5, 0.125);
         case WEST -> new Vec3(0.875, 0.5, 0.5);
         case EAST -> new Vec3(0.125, 0.5, 0.5);
         case DOWN -> new Vec3(0.5, 0.875, 0.5);
         case UP -> new Vec3(0.5, 0.125, 0.5);
      };
   }

   public static Vec3 getWorldAttachPoint(BlockPos pos, Direction facing) {
      Vec3 offset = getAttachOffset(facing);
      return new Vec3(pos.getX() + offset.x, pos.getY() + offset.y, pos.getZ() + offset.z);
   }

   @Override
   protected MapCodec<? extends DirectionalBlock> codec() {
      return CODEC;
   }
}
