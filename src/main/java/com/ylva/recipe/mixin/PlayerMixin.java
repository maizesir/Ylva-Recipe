package com.ylva.recipe.mixin;

import com.ylva.recipe.attribute.NutritionAttributes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 潜行速度词条的实现。
 *
 * <p>1.20.1 没有 sneaking_speed 属性，这里在 {@link Player#getSpeed()} 返回处按属性值缩放，
 * 对应 1.20.5+ 原版「潜行时移动速度 × 属性值」的行为。</p>
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "getSpeed", at = @At("RETURN"), cancellable = true)
    private void ylva$applySneakingSpeed(CallbackInfoReturnable<Float> cir) {
        Player self = (Player) (Object) this;
        if (!self.isCrouching()) {
            return;
        }
        Attribute attribute = NutritionAttributes.SNEAKING_SPEED.get();
        if (attribute == null || !self.getAttributes().hasAttribute(attribute)) {
            return;
        }
        double multiplier = self.getAttributeValue(attribute);
        if (Math.abs(multiplier - 1.0D) < 1.0E-6D) {
            return;
        }
        cir.setReturnValue((float) (cir.getReturnValue() * multiplier));
    }
}
