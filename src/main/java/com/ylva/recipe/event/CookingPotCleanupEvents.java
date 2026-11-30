package com.ylva.recipe.event;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.compat.CookingPotTracker;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 破坏厨锅时清理食材记录。
 *
 * <p>原先用 mixin 注入农夫乐事 {@code CookingPotBlockEntity#setRemoved}，
 * 但该方法只在较新版本里存在（1.20.1-1.3.4 没有），{@code require = 1} 会让整个模组加载失败。
 * 换成 Forge 事件后与农夫乐事版本无关，也不会在区块卸载时误清记录。</p>
 *
 * <p>只处理玩家破坏；爆炸、活塞等其它移除方式由 {@link CookingPotTracker} 的容量上限兜底。</p>
 *
 * <p><b>不要再改回注入 {@code setRemoved} 的方案：</b>该方法在区块卸载时也会被调用，
 * 而保存世界正是批量卸载区块。若在其中查询 {@code level.getBlockState(pos)}，
 * 可能触发区块加载，而保存线程正持有锁，加载请求等锁即造成退出时卡死。
 * 事件方案不做任何世界查询，天然规避该问题。</p>
 */
@Mod.EventBusSubscriber(modid = YlvaRecipe.MODID)
public final class CookingPotCleanupEvents {
    private static final ResourceLocation COOKING_POT =
            new ResourceLocation("farmersdelight", "cooking_pot");

    private CookingPotCleanupEvents() {
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!COOKING_POT.equals(BuiltInRegistries.BLOCK.getKey(event.getState().getBlock()))) {
            return;
        }
        CookingPotTracker.forget(GlobalPos.of(level.dimension(), event.getPos()));
    }
}
