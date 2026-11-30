package com.ylva.recipe.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 抑制「最大生命值降低」引起的伪受伤反馈。
 *
 * <p>{@code ClientPacketListener#handleSetHealth} 调用的是 {@code LocalPlayer#hurtTo}，
 * 而 {@code hurtTo} 只要发现血量下降就设置 {@code hurtTime = 10}，
 * 于是上限降低带来的同步掉血也会被当成受击，触发 {@code bobHurt} 屏幕抖动与角色红闪。</p>
 *
 * <p>判定依据有两条，命中任意一条即视为「上限变化导致的掉血」：</p>
 * <ol>
 *   <li>掉血后恰好处于满血状态——上限降低时当前值被 clamp 到新上限，比例仍是 100%</li>
 *   <li>调用前后最大生命值确实下降，且掉血幅度不超过上限降幅</li>
 * </ol>
 *
 * <p>真实受伤后血量通常低于上限，两条都不满足，受击反馈保持原样。</p>
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerHurtToMixin {
    @Unique
    private float ylva$maxHealthBefore = -1.0F;

    @Inject(method = "hurtTo", at = @At("HEAD"))
    private void ylva$captureMaxHealth(float health, CallbackInfo ci) {
        ylva$maxHealthBefore = ((LocalPlayer) (Object) this).getMaxHealth();
    }

    @Inject(method = "hurtTo", at = @At("TAIL"))
    private void ylva$clearFakeHurt(float health, CallbackInfo ci) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        float before = ylva$maxHealthBefore;
        ylva$maxHealthBefore = -1.0F;

        float max = self.getMaxHealth();
        boolean atFullHealth = Math.abs(self.getHealth() - max) < 0.01F;
        boolean maxDropped = before > 0.0F && max < before - 0.01F
                && (before - health) <= (before - max) + 0.01F;

        if (atFullHealth || maxDropped) {
            self.hurtTime = 0;
            self.invulnerableTime = 0;
        }
    }
}
