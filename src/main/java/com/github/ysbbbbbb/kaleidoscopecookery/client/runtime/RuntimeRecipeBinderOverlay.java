package com.github.ysbbbbbb.kaleidoscopecookery.client.runtime;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModSounds;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeBinderItem;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeItem;
import com.github.ysbbbbbb.kaleidoscopecookery.network.message.RecipeBinderSelectMessage;
import com.google.common.collect.Lists;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.GuiLayer;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.ItemStackHandler;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.apache.commons.lang3.StringUtils;
import org.joml.Matrix3x2fStack;

@EventBusSubscriber(modid = "kaleidoscope_cookery", value = Dist.CLIENT)
public final class RuntimeRecipeBinderOverlay implements GuiLayer {
   private static final Identifier CARD_TEXTURE = Identifier.fromNamespaceAndPath("kaleidoscope_cookery", "textures/gui/recipe_binder_card.png");
   private static final Identifier TEXT_BG_TEXTURE = Identifier.fromNamespaceAndPath("kaleidoscope_cookery", "textures/gui/recipe_binder_text_bg.png");
   private static final Identifier LAYER_ID = Identifier.fromNamespaceAndPath("kaleidoscope_cookery", "recipe_binder_overlay");

   private static final int MAX_VISIBLE = 7;
   private static final int TEXTURE_SIZE = 32;
   private static final float CARD_SCALE = 1.5F;
   private static final float CARD_STEP = 34.0F;
   private static final float SELECTED_LIFT = 12.0F;
   private static final int TEXT_COLOR = 0xFF4A3728;
   private static final int DIM_TINT = 0xFFE0DBD1;

   private static boolean OPEN = false;
   private static int TRACKED_HOTBAR_SLOT = -1;
   private static List<RecipeEntry> ENTRIES = Lists.newArrayList();
   private static int CURSOR = 0;
   private static int WINDOW_START = 0;

   private static float OPEN_PROGRESS = 0.0F;
   private static float PREV_OPEN_PROGRESS = 0.0F;
   private static float[] CARD_LIFT = new float[0];
   private static float[] PREV_CARD_LIFT = new float[0];

   @SubscribeEvent
   public static void register(RegisterGuiLayersEvent event) {
      event.registerAbove(VanillaGuiLayers.CROSSHAIR, LAYER_ID, new RuntimeRecipeBinderOverlay());
   }

   public static boolean isOpen() {
      return OPEN;
   }

   public static boolean isOpenFor(ItemStack stack, @Nullable LivingEntity entity) {
      if (!OPEN) {
         return false;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || entity != mc.player) {
         return false;
      }
      return stack == mc.player.getMainHandItem();
   }

   public static boolean open(LocalPlayer player, ItemStack binder) {
      List<RecipeEntry> list = collectEntries(binder);
      if (list.isEmpty()) {
         return false;
      }
      ENTRIES = list;
      TRACKED_HOTBAR_SLOT = player.getInventory().getSelectedSlot();

      int selectedSlot = RecipeBinderItem.getSelectedIndex(binder);
      CURSOR = 0;
      for (int i = 0; i < ENTRIES.size(); i++) {
         if (ENTRIES.get(i).slotIndex() == selectedSlot) {
            CURSOR = i;
            break;
         }
      }

      if (ENTRIES.size() <= MAX_VISIBLE) {
         WINDOW_START = 0;
      } else {
         WINDOW_START = Mth.clamp(CURSOR - MAX_VISIBLE / 2, 0, ENTRIES.size() - MAX_VISIBLE);
      }

      OPEN_PROGRESS = 0.0F;
      PREV_OPEN_PROGRESS = 0.0F;
      CARD_LIFT = new float[ENTRIES.size()];
      PREV_CARD_LIFT = new float[ENTRIES.size()];
      CARD_LIFT[CURSOR] = 1.0F;
      PREV_CARD_LIFT[CURSOR] = 1.0F;
      OPEN = true;

      player.playSound(ModSounds.ITEM_RECIPE_BINDER_OPEN.get(), 1.0F, 1.0F);
      return true;
   }

   public static void scroll(LocalPlayer player, int direction) {
      if (!OPEN || ENTRIES.size() <= 1) {
         return;
      }
      int next = Mth.clamp(CURSOR + direction, 0, ENTRIES.size() - 1);
      if (next != CURSOR) {
         CURSOR = next;
         if (ENTRIES.size() > MAX_VISIBLE) {
            if (CURSOR < WINDOW_START) {
               WINDOW_START = CURSOR;
            } else if (CURSOR >= WINDOW_START + MAX_VISIBLE) {
               WINDOW_START = CURSOR - MAX_VISIBLE + 1;
            }
         }
         player.playSound(ModSounds.ITEM_RECIPE_BINDER_FLIP.get(), 1.0F,
            0.95F + player.level().getRandom().nextFloat() * 0.1F);
      }
   }

   public static void confirmAndClose(LocalPlayer player) {
      if (!OPEN) {
         return;
      }
      if (CURSOR >= 0 && CURSOR < ENTRIES.size()) {
         int slotIndex = ENTRIES.get(CURSOR).slotIndex();
         ItemStack mainHand = player.getMainHandItem();
         if (mainHand.is(ModItems.RECIPE_BINDER.get())) {
            RecipeBinderItem.setSelectedIndex(mainHand, slotIndex);
            ClientPacketDistributor.sendToServer(new RecipeBinderSelectMessage(slotIndex));
         }
      }
      close(player, true);
   }

   public static void close(@Nullable LocalPlayer player, boolean playSound) {
      if (!OPEN) {
         return;
      }
      OPEN = false;
      TRACKED_HOTBAR_SLOT = -1;
      ENTRIES.clear();
      CURSOR = 0;
      WINDOW_START = 0;
      OPEN_PROGRESS = 0.0F;
      PREV_OPEN_PROGRESS = 0.0F;
      CARD_LIFT = new float[0];
      PREV_CARD_LIFT = new float[0];
      if (playSound && player != null) {
         player.playSound(ModSounds.ITEM_RECIPE_BINDER_CLOSE.get(), 1.0F, 1.0F);
      }
   }

   public static void tick() {
      if (!OPEN) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      if (player == null || mc.gui.screen() != null) {
         close(player, false);
         return;
      }
      if (player.getInventory().getSelectedSlot() != TRACKED_HOTBAR_SLOT) {
         close(player, false);
         return;
      }
      ItemStack mainHand = player.getMainHandItem();
      if (!mainHand.is(ModItems.RECIPE_BINDER.get()) || !RecipeBinderItem.hasRecipes(mainHand)) {
         close(player, false);
         return;
      }

      PREV_OPEN_PROGRESS = OPEN_PROGRESS;
      OPEN_PROGRESS = Math.min(1.0F, OPEN_PROGRESS + 0.25F);

      for (int i = 0; i < CARD_LIFT.length; i++) {
         PREV_CARD_LIFT[i] = CARD_LIFT[i];
         float target = (i == CURSOR) ? 1.0F : 0.0F;
         CARD_LIFT[i] += (target - CARD_LIFT[i]) * 0.45F;
         if (Math.abs(target - CARD_LIFT[i]) < 0.01F) {
            CARD_LIFT[i] = target;
         }
      }
   }

   private static List<RecipeEntry> collectEntries(ItemStack binder) {
      List<RecipeEntry> list = Lists.newArrayList();
      ItemStackHandler handler = RecipeBinderItem.getRecipes(binder);
      for (int i = 0; i < handler.getSlots(); i++) {
         ItemStack stack = handler.getStackInSlot(i);
         if (stack.isEmpty()) {
            continue;
         }
         RecipeItem.RecipeRecord record = RecipeItem.getRecipe(stack);
         if (record != null && !record.output().isEmpty()) {
            list.add(new RecipeEntry(i, stack, record));
         }
      }
      return list;
   }

   @Override
   public void render(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
      if (!OPEN || ENTRIES.isEmpty()) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.gui.screen() != null) {
         return;
      }

      int screenWidth = guiGraphics.guiWidth();
      int screenHeight = guiGraphics.guiHeight();
      float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
      float anim = Mth.lerp(partialTick, PREV_OPEN_PROGRESS, OPEN_PROGRESS);
      float ease = 1.0F - (1.0F - anim) * (1.0F - anim) * (1.0F - anim);
      float slideOffsetY = (1.0F - ease) * 36.0F;
      float spreadFactor = 0.35F + 0.65F * ease;

      int total = ENTRIES.size();
      int visibleCount = Math.min(total, MAX_VISIBLE);
      int maxStart = Math.max(0, total - visibleCount);
      WINDOW_START = Mth.clamp(WINDOW_START, 0, maxStart);

      int[] visibleIndices = new int[visibleCount];
      for (int i = 0; i < visibleCount; i++) {
         visibleIndices[i] = WINDOW_START + i;
      }

      float centerX = screenWidth / 2.0F;
      float cardRenderSize = TEXTURE_SIZE * CARD_SCALE;
      float baseY = screenHeight - 56.0F - cardRenderSize + slideOffsetY;

      int selectedVisualSlot = -1;
      for (int v = 0; v < visibleCount; v++) {
         int entryIdx = visibleIndices[v];
         if (entryIdx == CURSOR) {
            selectedVisualSlot = v;
            continue;
         }
         float rel = v - (visibleCount - 1) / 2.0F;
         float cardCenterX = centerX + rel * CARD_STEP * spreadFactor;
         float lift = getSmoothLift(entryIdx, partialTick);
         renderCard(guiGraphics, ENTRIES.get(entryIdx), cardCenterX, baseY - lift * SELECTED_LIFT, false);
      }

      if (selectedVisualSlot >= 0) {
         guiGraphics.nextStratum();
         float rel = selectedVisualSlot - (visibleCount - 1) / 2.0F;
         float cardCenterX = centerX + rel * CARD_STEP * spreadFactor;
         float lift = getSmoothLift(CURSOR, partialTick);
         float selectedCardY = baseY - lift * SELECTED_LIFT;
         RecipeEntry selectedEntry = ENTRIES.get(CURSOR);
         renderCard(guiGraphics, selectedEntry, cardCenterX, selectedCardY, true);

         guiGraphics.nextStratum();
         renderSelectedLabel(guiGraphics, mc.font, selectedEntry, cardCenterX, selectedCardY - 4.0F, total);
      }
   }

   private float getSmoothLift(int entryIdx, float partialTick) {
      if (entryIdx < 0 || entryIdx >= CARD_LIFT.length) {
         return 0.0F;
      }
      return Mth.lerp(partialTick, PREV_CARD_LIFT[entryIdx], CARD_LIFT[entryIdx]);
   }

   private void renderCard(GuiGraphicsExtractor guiGraphics, RecipeEntry entry, float cardCenterX, float cardTopY, boolean selected) {
      float cardSize = TEXTURE_SIZE * CARD_SCALE;
      float leftX = cardCenterX - cardSize / 2.0F;

      Matrix3x2fStack poseStack = guiGraphics.pose();
      poseStack.pushMatrix();
      poseStack.translate(leftX, cardTopY);
      poseStack.scale(CARD_SCALE, CARD_SCALE);

      int tint = selected ? -1 : DIM_TINT;
      guiGraphics.blit(RenderPipelines.GUI_TEXTURED, CARD_TEXTURE, 0, 0, 0.0F, 0.0F,
         TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, tint);

      guiGraphics.fakeItem(entry.record().output(), 8, 6);

      poseStack.popMatrix();
   }

   private void renderSelectedLabel(GuiGraphicsExtractor guiGraphics, Font font, RecipeEntry entry,
                                    float anchorCenterX, float bottomY, int total) {
      Component name = entry.recipeStack().getHoverName();

      Component text;
      if (total > 1) {
         MutableComponent index = Component.literal("(%d/%d)".formatted(CURSOR + 1, total));
         text = Component.literal("")
            .append(name)
            .append(StringUtils.SPACE)
            .append(index);
      } else {
         text = name;
      }

      int textWidth = font.width(text);
      int padX = 6;
      int padY = 4;
      int boxWidth = Math.max(24, textWidth + padX * 2);
      int boxHeight = font.lineHeight + padY * 2;
      int boxX = Math.round(anchorCenterX - boxWidth / 2.0F);
      int boxY = Math.round(bottomY - boxHeight);

      drawNineSlice(guiGraphics, TEXT_BG_TEXTURE, boxX, boxY, boxWidth, boxHeight, 4, TEXTURE_SIZE, TEXTURE_SIZE);
      guiGraphics.text(font, text, boxX + padX, boxY + padY + 1, TEXT_COLOR, false);
   }

   private static void drawNineSlice(
      GuiGraphicsExtractor guiGraphics, Identifier texture,
      int x, int y, int width, int height,
      int border, int texW, int texH
   ) {
      int innerW = Math.max(0, width - border * 2);
      int innerH = Math.max(0, height - border * 2);
      int srcInnerW = texW - border * 2;
      int srcInnerH = texH - border * 2;

      guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0.0F, 0.0F, border, border, border, border, texW, texH);
      guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x + width - border, y, texW - border, 0.0F, border, border, border, border, texW, texH);
      guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y + height - border, 0.0F, texH - border, border, border, border, border, texW, texH);
      guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x + width - border, y + height - border, texW - border, texH - border, border, border, border, border, texW, texH);

      if (innerW > 0) {
         guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x + border, y, border, 0.0F, innerW, border, srcInnerW, border, texW, texH);
         guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x + border, y + height - border, border, texH - border, innerW, border, srcInnerW, border, texW, texH);
      }
      if (innerH > 0) {
         guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y + border, 0.0F, border, border, innerH, border, srcInnerH, texW, texH);
         guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x + width - border, y + border, texW - border, border, border, innerH, border, srcInnerH, texW, texH);
      }
      if (innerW > 0 && innerH > 0) {
         guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, x + border, y + border, border, border, innerW, innerH, srcInnerW, srcInnerH, texW, texH);
      }
   }

   private record RecipeEntry(int slotIndex, ItemStack recipeStack, RecipeItem.RecipeRecord record) {
   }
}
