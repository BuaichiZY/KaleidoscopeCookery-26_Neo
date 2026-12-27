package com.github.ysbbbbbb.kaleidoscopecookery.client.runtime;

import com.github.ysbbbbbb.kaleidoscopecookery.block.decoration.RedLanternStringAnchorBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RedLanternStringItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = "kaleidoscope_cookery", value = Dist.CLIENT)
public final class RuntimeRedLanternClientEvent {
   private static final DustParticleOptions RED_MARKER_DUST = new DustParticleOptions(0xFF4026, 1.1F);
   private static final DustParticleOptions GOLD_MARKER_DUST = new DustParticleOptions(0xFFD140, 0.9F);

   private RuntimeRedLanternClientEvent() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent.Post event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      ClientLevel level = mc.level;
      if (player == null || level == null) {
         return;
      }
      spawnMarkerParticles(level, player.getMainHandItem());
      spawnMarkerParticles(level, player.getOffhandItem());
   }

   private static void spawnMarkerParticles(ClientLevel level, ItemStack stack) {
      if (!stack.is(ModItems.RED_LANTERN_STRING.get())) {
         return;
      }
      RedLanternStringItem.LanternMarker marker = RedLanternStringItem.getMarker(stack);
      if (marker == null) {
         return;
      }
      String currentDim = level.dimension().identifier().toString();
      if (!currentDim.equals(marker.dimension())) {
         return;
      }
      Vec3 center = RedLanternStringAnchorBlock.getWorldAttachPoint(marker.anchorPos(), marker.facing());
      RandomSource random = level.getRandom();
      double ox = (random.nextDouble() - 0.5) * 1.5;
      double oy = (random.nextDouble() - 0.5) * 1.5;
      double oz = (random.nextDouble() - 0.5) * 1.5;
      DustParticleOptions dust = random.nextBoolean() ? RED_MARKER_DUST : GOLD_MARKER_DUST;
      level.addParticle(dust, center.x + ox, center.y + oy, center.z + oz, 0.0, 0.01, 0.0);
   }
}
