package com.ylva.recipe.compat;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.trait.TraitConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 服务端侧的厨锅配方兼容。
 *
 * <p>不直接引用农夫乐事的类，而是按配方类型 ID 匹配，未安装该模组时自动跳过。</p>
 *
 * <p>这里的任何异常都不能抛出去：监听器位于数据包重载流程中，
 * 一旦异常逃逸会导致 tags 与 recipes 全部停留在未加载状态。</p>
 */
@Mod.EventBusSubscriber(modid = YlvaRecipe.MODID)
public final class CookingPotCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("ylva_recipe");

    private CookingPotCompat() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        rebuild(event.getServer().getRecipeManager());
    }

    @SubscribeEvent
    public static void onAddReloadListener(AddReloadListenerEvent event) {
        event.addListener(new SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
                return null;
            }

            @Override
            protected void apply(Void value, ResourceManager resourceManager, ProfilerFiller profiler) {
                MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
                if (server == null) {
                    return;
                }
                // 延后一 tick：监听器的执行顺序不保证在 recipes 之后，
                // 立即读取可能拿到空配方表并把动态词条清空。
                server.execute(() -> rebuild(server.getRecipeManager()));
            }
        });
    }

    private static void rebuild(RecipeManager recipeManager) {
        try {
            TraitConfig.rebuildDynamicTraits(recipeManager);
        } catch (Throwable throwable) {
            LOGGER.error("Failed to rebuild food trait data", throwable);
        }
    }
}
