package com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.FruitBasketHandler;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.LegacyItemResourceHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.ItemHandlerHelper;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.ItemStackHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

public class FruitBasketBlockEntity extends BaseBlockEntity {
   public static final String ITEMS = "BasketItems";
   private final ItemStackHandler items = new FruitBasketHandler(this);
   private final ResourceHandler<ItemResource> resourceHandler = new LegacyItemResourceHandler(this.items, this.items::setStackInSlot);

   public FruitBasketBlockEntity(BlockPos pPos, BlockState pBlockState) {
      super(ModBlocks.FRUIT_BASKET_BE.get(), pPos, pBlockState);
   }

   public boolean putOn(ItemStack stack) {
      if (stack.isEmpty() || !stack.getItem().canFitInsideContainerItems() || stack.is(ModItems.TRANSMUTATION_LUNCH_BAG.get())) {
         return false;
      }
      ItemStack reminder = ItemHandlerHelper.insertItemStacked(this.items, stack.copy(), false);
      if (stack.getCount() != reminder.getCount()) {
         stack.shrink(stack.getCount() - reminder.getCount());
         if (this.level != null) {
            this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS);
         }
         return true;
      }
      return false;
   }

   public boolean takeOut(Player player) {
      for (int i = 0; i < this.items.getSlots(); i++) {
         ItemStack stack = this.items.getStackInSlot(i);
         if (!stack.isEmpty()) {
            ItemStack extractItem = this.items.extractItem(i, this.items.getSlotLimit(i), false);
            ItemHandlerHelper.giveItemToPlayer(player, extractItem);
            if (this.level != null) {
               this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS);
            }
            return true;
         }
      }
      return false;
   }

   @Override
   protected void saveAdditional(ValueOutput tag) {
      super.saveAdditional(tag);
      tag.putChild("BasketItems", this.items);
   }

   @Override
   protected void loadAdditional(ValueInput tag) {
      super.loadAdditional(tag);
      tag.readChild("BasketItems", this.items);
   }

   public ItemStackHandler getItems() {
      return this.items;
   }

   public ResourceHandler<ItemResource> getResourceHandler() {
      return this.resourceHandler;
   }

   public void setItems(ItemStackHandler items, RegistryAccess access) {
      for (int slot = 0; slot < this.items.getSlots(); slot++) {
         ItemStack stack = slot < items.getSlots() ? items.getStackInSlot(slot).copy() : ItemStack.EMPTY;
         this.items.setStackInSlot(slot, stack);
      }
      this.refresh();
   }
}
