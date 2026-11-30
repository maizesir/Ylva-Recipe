package com.ylva.recipe.event;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.capability.ModCapabilities;
import com.ylva.recipe.config.YlvaConfig;
import com.ylva.recipe.nutrition.NutritionCalculator;
import com.ylva.recipe.nutrition.NutritionManager;
import com.ylva.recipe.trait.TraitAttributeHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = YlvaRecipe.MODID)
public final class NutritionEvents {
    private static final double HIGH_TIER_THRESHOLD = 100.0D;
    private static final double MID_TIER_THRESHOLD = 50.0D;
    /** 营养值 > 100 时：1 点 / 3 秒。 */
    private static final int HIGH_TIER_INTERVAL_TICKS = 60;
    /** 营养值 > 50 时：1 点 / 6 秒。 */
    private static final int MID_TIER_INTERVAL_TICKS = 120;
    private static final float HEAL_AMOUNT = 1.0F;

    /** 每 6 秒自然流失 1 点营养值。 */
    private static final int DECAY_INTERVAL_TICKS = 120;
    private static final double DECAY_AMOUNT = 1.0D;

    private NutritionEvents() {
    }

    @SubscribeEvent
    public static void onUseItemFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        ItemStack stack = event.getItem();
        double nutrition = NutritionCalculator.calculate(stack);
        if (nutrition <= 0.0D) {
            return;
        }

        NutritionManager.add(player, stack, nutrition);
        TraitAttributeHandler.recalculate(player);
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            NutritionManager.applyConfigMaxModifier(player, YlvaConfig.maxNutrition());
            TraitAttributeHandler.recalculate(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            NutritionManager.applyConfigMaxModifier(player, YlvaConfig.maxNutrition());
            TraitAttributeHandler.recalculate(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        // 1.20.1 的 Capability 不会随实体重生自动复制，需要手动搬运一次
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(ModCapabilities.NUTRITION).ifPresent(original ->
                event.getEntity().getCapability(ModCapabilities.NUTRITION).ifPresent(copied ->
                        copied.copyFrom(original)));
        event.getOriginal().invalidateCaps();

        if (event.getEntity() instanceof ServerPlayer player) {
            NutritionManager.applyConfigMaxModifier(player, YlvaConfig.maxNutrition());
            TraitAttributeHandler.recalculate(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }

        // 先结算自然流失，再按流失后的数值判断回血档位。
        if (player.tickCount % DECAY_INTERVAL_TICKS == 0) {
            double removed = NutritionManager.decay(player, DECAY_AMOUNT);
            if (removed > 0.0D) {
                TraitAttributeHandler.recalculate(player);
            }
        }

        double nutrition = NutritionManager.get(player);
        int interval;
        if (nutrition > HIGH_TIER_THRESHOLD) {
            interval = HIGH_TIER_INTERVAL_TICKS;
        } else if (nutrition > MID_TIER_THRESHOLD) {
            interval = MID_TIER_INTERVAL_TICKS;
        } else {
            return;
        }

        if (player.tickCount % interval == 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(HEAL_AMOUNT);
        }
    }
}
