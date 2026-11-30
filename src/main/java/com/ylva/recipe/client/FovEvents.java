package com.ylva.recipe.client;

import com.ylva.recipe.YlvaRecipe;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 让本模组提供的移动速度加成不影响视场角。
 *
 * <p>原版 FOV 倍率里包含 {@code movement_speed / walking_speed} 这一项，
 * 这里把本模组的修饰符从速度中扣除后重新计算该因子，再按比例修正最终倍率。</p>
 */
@Mod.EventBusSubscriber(modid = YlvaRecipe.MODID, value = Dist.CLIENT)
public final class FovEvents {
    private static final double EPSILON = 1.0E-9D;
    private static final String MODIFIER_PREFIX = YlvaRecipe.MODID + ":trait_";

    private FovEvents() {
    }

    @SubscribeEvent
    public static void onComputeFovModifier(ComputeFovModifierEvent event) {
        Player player = event.getPlayer();
        AttributeInstance instance = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (instance == null) {
            return;
        }

        double ourBonus = 0.0D;
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (modifier.getName().startsWith(MODIFIER_PREFIX)) {
                ourBonus += modifier.getAmount();
            }
        }
        if (Math.abs(ourBonus) < EPSILON) {
            return;
        }

        double walkSpeed = player.getAbilities().getWalkingSpeed();
        if (walkSpeed <= 0.0D) {
            return;
        }

        double currentSpeed = instance.getValue();
        double speedWithoutBonus = currentSpeed - ourBonus;
        if (speedWithoutBonus <= 0.0D) {
            return;
        }

        double currentFactor = (currentSpeed / walkSpeed + 1.0D) / 2.0D;
        double vanillaFactor = (speedWithoutBonus / walkSpeed + 1.0D) / 2.0D;
        if (currentFactor <= EPSILON) {
            return;
        }

        event.setNewFovModifier((float) (event.getFovModifier() * (vanillaFactor / currentFactor)));
    }
}
