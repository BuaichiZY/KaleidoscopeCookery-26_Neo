package com.github.ysbbbbbb.kaleidoscopecookery.crafting.serializer;

import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.ShapelessRemainderRecipe;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

public final class ShapelessRemainderRecipeSerializer {
   public static final MapCodec<ShapelessRemainderRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
      instance.group(
         Recipe.CommonInfo.MAP_CODEC.forGetter(ShapelessRemainderRecipe::getCommonInfo),
         CraftingRecipe.CraftingBookInfo.MAP_CODEC.forGetter(ShapelessRemainderRecipe::getBookInfo),
         ItemStackTemplate.CODEC.fieldOf("result").forGetter(ShapelessRemainderRecipe::getResultTemplate),
         Ingredient.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(ShapelessRemainderRecipe::getIngredientList),
         ItemStackTemplate.CODEC.fieldOf("remainder").forGetter(ShapelessRemainderRecipe::getRemainderTemplate),
         Codec.INT.optionalFieldOf("remainder_count", 1).forGetter(ShapelessRemainderRecipe::getRemainderCount)
      ).apply(instance, ShapelessRemainderRecipe::new)
   );

   public static final StreamCodec<RegistryFriendlyByteBuf, ShapelessRemainderRecipe> STREAM_CODEC = StreamCodec.composite(
      Recipe.CommonInfo.STREAM_CODEC, ShapelessRemainderRecipe::getCommonInfo,
      CraftingRecipe.CraftingBookInfo.STREAM_CODEC, ShapelessRemainderRecipe::getBookInfo,
      ItemStackTemplate.STREAM_CODEC, ShapelessRemainderRecipe::getResultTemplate,
      Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), ShapelessRemainderRecipe::getIngredientList,
      ItemStackTemplate.STREAM_CODEC, ShapelessRemainderRecipe::getRemainderTemplate,
      ByteBufCodecs.VAR_INT, ShapelessRemainderRecipe::getRemainderCount,
      ShapelessRemainderRecipe::new
   );
}
