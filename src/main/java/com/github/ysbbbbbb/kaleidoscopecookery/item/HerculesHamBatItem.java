package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRegistrationProperties;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * 大力神火腿棒：手持减速、攻击附带击退+8与重锤音效（8s 冷却），放置后可右键进食
 */
public class HerculesHamBatItem extends WithTooltipsBlockItem {
   private static final Identifier MAINHAND_SPEED_MODIFIER_ID = Identifier.fromNamespaceAndPath("kaleidoscope_cookery", "hercules_ham_bat_mainhand_speed");
   private static final Identifier OFFHAND_SPEED_MODIFIER_ID = Identifier.fromNamespaceAndPath("kaleidoscope_cookery", "hercules_ham_bat_offhand_speed");

   private static final int COOLDOWN_TICKS = 8 * 20;
   private static final float SATURATION_COST = 5.0F;
   private static final int FOOD_COST = 5;
   private static final double KNOCKBACK_STRENGTH = 8 * 0.5;
   private static final double MOVEMENT_SPEED_PENALTY = -0.3;

   public HerculesHamBatItem(Block block, String name) {
      super(block, ModRegistrationProperties.blockItemProperties().stacksTo(1).attributes(
         ItemAttributeModifiers.builder()
            .add(
               Attributes.MOVEMENT_SPEED,
               new AttributeModifier(MAINHAND_SPEED_MODIFIER_ID, MOVEMENT_SPEED_PENALTY, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
               EquipmentSlotGroup.MAINHAND
            )
            .add(
               Attributes.MOVEMENT_SPEED,
               new AttributeModifier(OFFHAND_SPEED_MODIFIER_ID, MOVEMENT_SPEED_PENALTY, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
               EquipmentSlotGroup.OFFHAND
            )
            .build()
      ), name);
   }

   @Override
   public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
      if (attacker instanceof Player player && !player.getCooldowns().isOnCooldown(stack)) {
         Level level = player.level();
         double ratioX = Mth.sin(attacker.getYRot() * Mth.DEG_TO_RAD);
         double ratioZ = -Mth.cos(attacker.getYRot() * Mth.DEG_TO_RAD);
         target.knockback(KNOCKBACK_STRENGTH, ratioX, ratioZ, level.damageSources().playerAttack(player), 0.0F);
         target.hurtMarked = true;

         level.playSound(null, target.getX(), target.getY(), target.getZ(),
            SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.8F, 0.85F);
         level.playSound(null, target.getX(), target.getY(), target.getZ(),
            SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 0.7F);

         FoodData foodData = player.getFoodData();
         foodData.setSaturation(Math.max(0.0F, foodData.getSaturationLevel() - SATURATION_COST));
         foodData.setFoodLevel(Math.max(0, foodData.getFoodLevel() - FOOD_COST));

         player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
      }
      super.hurtEnemy(stack, target, attacker);
   }
}
