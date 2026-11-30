package com.ylva.recipe.event;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.attribute.NutritionAttributes;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 1.20.1 缺失属性的效果还原。
 *
 * <p>1.20.5 起原版把挖掘速度、水下挖掘速度、安全下落距离拆成了属性，
 * 1.20.1 没有对应的属性，这里用原版同款判定条件补上：
 * 挖掘速度在 {@code BreakSpeed} 里乘算，下落距离在 {@code LivingFallEvent} 里扣除。</p>
 */
@Mod.EventBusSubscriber(modid = YlvaRecipe.MODID)
public final class TraitEffectsEvents {
    private static final double EPSILON = 1.0E-6D;

    private TraitEffectsEvents() {
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();

        double multiplier = 1.0D;
        multiplier *= attributeValue(player, NutritionAttributes.BLOCK_BREAK_SPEED.get());

        // 与原版一致：眼睛浸水且没有水下速掘时，才吃水下挖掘速度
        if (player.isEyeInFluid(FluidTags.WATER) && !EnchantmentHelper.hasAquaAffinity(player)) {
            multiplier *= attributeValue(player, NutritionAttributes.SUBMERGED_MINING_SPEED.get());
        }

        if (Math.abs(multiplier - 1.0D) > EPSILON) {
            event.setNewSpeed((float) (event.getNewSpeed() * multiplier));
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Attribute attribute = NutritionAttributes.SAFE_FALL_DISTANCE.get();
        if (attribute == null || !player.getAttributes().hasAttribute(attribute)) {
            return;
        }
        double extra = player.getAttributeValue(attribute) - NutritionAttributes.DEFAULT_SAFE_FALL_DISTANCE;
        if (Math.abs(extra) > EPSILON) {
            event.setDistance((float) Math.max(0.0D, event.getDistance() - extra));
        }
    }

    /** 取属性值；玩家没有该属性时按 1.0（中性倍率）处理。 */
    private static double attributeValue(Player player, Attribute attribute) {
        if (attribute == null || !player.getAttributes().hasAttribute(attribute)) {
            return 1.0D;
        }
        return player.getAttributeValue(attribute);
    }
}
