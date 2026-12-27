package com.github.ysbbbbbb.kaleidoscopecookery.client.runtime;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeBinderItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = "kaleidoscope_cookery", value = Dist.CLIENT)
public final class RuntimeRecipeBinderClientEvent {
   private RuntimeRecipeBinderClientEvent() {
   }

   @SubscribeEvent
   public static void onInteractionKeyMappingTriggered(InputEvent.InteractionKeyMappingTriggered event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || mc.gui.screen() != null) {
         return;
      }

      if (event.isAttack()) {
         if (RuntimeRecipeBinderOverlay.isOpen()) {
            RuntimeRecipeBinderOverlay.confirmAndClose(player);
            event.setCanceled(true);
            event.setSwingHand(true);
            return;
         }

         if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
         }

         ItemStack mainHand = player.getMainHandItem();
         if (mainHand.is(ModItems.RECIPE_BINDER.get())
             && RecipeBinderItem.hasRecipes(mainHand)
             && (mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS)) {
            if (RuntimeRecipeBinderOverlay.open(player, mainHand)) {
               event.setCanceled(true);
               event.setSwingHand(true);
            }
         }
         return;
      }

      if (event.isUseItem() && RuntimeRecipeBinderOverlay.isOpen()) {
         RuntimeRecipeBinderOverlay.close(player, true);
         event.setCanceled(true);
         event.setSwingHand(true);
      }
   }

   @SubscribeEvent
   public static void onMouseScrolling(InputEvent.MouseScrollingEvent event) {
      if (!RuntimeRecipeBinderOverlay.isOpen()) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || mc.gui.screen() != null) {
         return;
      }
      double delta = event.getScrollDeltaY();
      if (delta > 0) {
         RuntimeRecipeBinderOverlay.scroll(player, -1);
         event.setCanceled(true);
      } else if (delta < 0) {
         RuntimeRecipeBinderOverlay.scroll(player, 1);
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent.Post event) {
      RuntimeRecipeBinderOverlay.tick();
   }

   @SubscribeEvent
   public static void onScreenOpening(ScreenEvent.Opening event) {
      if (RuntimeRecipeBinderOverlay.isOpen() && event.getNewScreen() instanceof PauseScreen) {
         RuntimeRecipeBinderOverlay.close(Minecraft.getInstance().player, true);
         event.setCanceled(true);
      }
   }
}
