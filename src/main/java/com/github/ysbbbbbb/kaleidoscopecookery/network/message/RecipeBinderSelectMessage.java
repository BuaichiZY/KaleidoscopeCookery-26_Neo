package com.github.ysbbbbbb.kaleidoscopecookery.network.message;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeBinderItem;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record RecipeBinderSelectMessage(int selectedSlot) implements CustomPacketPayload {
   public static final Identifier ID = Identifier.fromNamespaceAndPath("kaleidoscope_cookery", "recipe_binder_select");
   public static final Type<RecipeBinderSelectMessage> TYPE = new Type<>(ID);
   public static final StreamCodec<ByteBuf, RecipeBinderSelectMessage> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, RecipeBinderSelectMessage::selectedSlot,
      RecipeBinderSelectMessage::new
   );

   public static void handle(RecipeBinderSelectMessage message, IPayloadContext context) {
      if (context.flow().isServerbound()) {
         context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
               return;
            }
            ItemStack mainHandItem = player.getMainHandItem();
            if (!mainHandItem.is(ModItems.RECIPE_BINDER.get())) {
               return;
            }
            RecipeBinderItem.setSelectedIndex(mainHandItem, message.selectedSlot);
         });
      }
   }

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
