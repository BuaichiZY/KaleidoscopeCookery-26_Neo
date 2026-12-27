package com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.NormalCraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

/**
 * 合成后按指定数量返还容器物品的无序工作台配方
 */
public class ShapelessRemainderRecipe extends NormalCraftingRecipe {
   private final ShapelessRecipe delegate;
   private final ItemStackTemplate result;
   private final List<Ingredient> ingredients;
   private final ItemStackTemplate remainder;
   private final int remainderCount;

   public ShapelessRemainderRecipe(Recipe.CommonInfo commonInfo,
                                   CraftingRecipe.CraftingBookInfo bookInfo,
                                   ItemStackTemplate result,
                                   List<Ingredient> ingredients,
                                   ItemStackTemplate remainder,
                                   int remainderCount) {
      super(commonInfo, bookInfo);
      this.result = result;
      this.ingredients = List.copyOf(ingredients);
      this.remainder = remainder;
      this.remainderCount = remainderCount;
      this.delegate = new ShapelessRecipe(commonInfo, bookInfo, result, this.ingredients);
   }

   public Recipe.CommonInfo getCommonInfo() {
      return this.commonInfo;
   }

   public CraftingRecipe.CraftingBookInfo getBookInfo() {
      return this.bookInfo;
   }

   public ItemStackTemplate getResultTemplate() {
      return this.result;
   }

   public List<Ingredient> getIngredientList() {
      return this.ingredients;
   }

   public ItemStackTemplate getRemainderTemplate() {
      return this.remainder;
   }

   public int getRemainderCount() {
      return this.remainderCount;
   }

   @Override
   public boolean matches(CraftingInput input, Level level) {
      return this.delegate.matches(input, level);
   }

   @Override
   public ItemStack assemble(CraftingInput input) {
      return this.delegate.assemble(input);
   }

   @Override
   protected PlacementInfo createPlacementInfo() {
      return PlacementInfo.create(this.ingredients);
   }

   @Override
   public List<RecipeDisplay> display() {
      return this.delegate.display();
   }

   @Override
   public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
      NonNullList<ItemStack> remaining = super.getRemainingItems(input);
      if (this.remainderCount <= 0) {
         return remaining;
      }
      int left = this.remainderCount;
      for (int i = 0; i < remaining.size() && left > 0; i++) {
         if (remaining.get(i).isEmpty() && !input.getItem(i).isEmpty()) {
            remaining.set(i, this.remainder.create());
            left--;
         }
      }
      return remaining;
   }

   @Override
   @SuppressWarnings("unchecked")
   public RecipeSerializer<ShapelessRemainderRecipe> getSerializer() {
      return (RecipeSerializer<ShapelessRemainderRecipe>)(RecipeSerializer<?>)ModRecipes.SHAPELESS_REMAINDER_SERIALIZER.get();
   }
}
