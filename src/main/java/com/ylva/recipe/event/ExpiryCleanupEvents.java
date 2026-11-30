package com.ylva.recipe.event;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.trait.CraftedTraits;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 定期清理成品上已经过期的词条。
 *
 * <p>过期词条只从显示与计算中忽略是不够的：NBT 里仍留着过期时间，
 * 会让它与同食材制作的普通菜品无法堆叠。这里每秒清理一次，
 * 清理后 NBT 与普通菜品一致，堆叠自然恢复。</p>
 */
@Mod.EventBusSubscriber(modid = YlvaRecipe.MODID)
public final class ExpiryCleanupEvents {
    private static final int INTERVAL_TICKS = 20;

    private ExpiryCleanupEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Player player = event.player;
        if (player.level().isClientSide || player.tickCount % INTERVAL_TICKS != 0) {
            return;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty()) {
                CraftedTraits.purgeExpired(stack);
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (!stack.isEmpty()) {
                CraftedTraits.purgeExpired(stack);
            }
        }
    }
}
