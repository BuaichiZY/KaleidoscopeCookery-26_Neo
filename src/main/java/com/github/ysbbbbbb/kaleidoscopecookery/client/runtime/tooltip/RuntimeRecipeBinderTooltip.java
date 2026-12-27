package com.github.ysbbbbbb.kaleidoscopecookery.client.runtime.tooltip;

import com.github.ysbbbbbb.kaleidoscopecookery.inventory.tooltip.RecipeBinderTooltip;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeItem;
import com.google.common.collect.Lists;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.IItemHandler;

public final class RuntimeRecipeBinderTooltip implements ClientTooltipComponent {
   private static final int COLUMNS = 8;
   private static final int CELL_SIZE = 20;
   private static final int SELECTED_BORDER_COLOR = 0xFFC0392B;
   private static final int SELECTED_BG_COLOR = 0x33C0392B;
   private static final int EMPTY_TIP_COLOR = 0xFFAAAAAA;

   private final List<Entry> entries = Lists.newArrayList();
   private final @Nullable Component emptyTip;

   public RuntimeRecipeBinderTooltip(RecipeBinderTooltip tooltip) {
      IItemHandler handler = tooltip.handler();
      int selectedSlot = tooltip.selectedSlot();
      for (int i = 0; i < handler.getSlots(); i++) {
         ItemStack stack = handler.getStackInSlot(i);
         if (stack.isEmpty()) {
            continue;
         }
         RecipeItem.RecipeRecord record = RecipeItem.getRecipe(stack);
         if (record != null && !record.output().isEmpty()) {
            this.entries.add(new Entry(record.output(), i == selectedSlot));
         }
      }
      this.emptyTip = this.entries.isEmpty()
         ? Component.translatable("tooltip.kaleidoscope_cookery.item_container.empty")
         : null;
   }

   @Override
   public int getHeight(Font font) {
      if (this.emptyTip != null) {
         return 10;
      }
      int rows = (this.entries.size() - 1) / COLUMNS + 1;
      return CELL_SIZE * rows;
   }

   @Override
   public int getWidth(Font font) {
      if (this.emptyTip != null) {
         return font.width(this.emptyTip);
      }
      int maxInRow = Math.min(this.entries.size(), COLUMNS);
      return maxInRow * CELL_SIZE;
   }

   @Override
   public void extractImage(Font font, int x, int y, int tooltipWidth, int tooltipHeight, GuiGraphicsExtractor graphics) {
      if (this.emptyTip != null) {
         graphics.text(font, this.emptyTip, x, y, EMPTY_TIP_COLOR, false);
         return;
      }
      for (int i = 0; i < this.entries.size(); i++) {
         Entry entry = this.entries.get(i);
         int xOffset = x + (i % COLUMNS) * CELL_SIZE;
         int yOffset = y + (i / COLUMNS) * CELL_SIZE;
         if (entry.selected()) {
            graphics.fill(xOffset - 1, yOffset - 1, xOffset + 17, yOffset + 17, SELECTED_BG_COLOR);
            graphics.outline(xOffset - 1, yOffset - 1, 18, 18, SELECTED_BORDER_COLOR);
         }
         graphics.fakeItem(entry.output(), xOffset, yOffset);
      }
   }

   private record Entry(ItemStack output, boolean selected) {
   }
}
