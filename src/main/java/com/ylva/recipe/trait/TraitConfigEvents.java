package com.ylva.recipe.trait;

import com.ylva.recipe.config.YlvaConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * 配置加载/重载时刷新词条缓存；重载后立刻对在线玩家重算属性奖励。
 */
public final class TraitConfigEvents {
    private TraitConfigEvents() {
    }

    public static void onLoading(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == YlvaConfig.SPEC) {
            TraitConfig.reload();
        }
    }

    public static void onReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() != YlvaConfig.SPEC) {
            return;
        }

        TraitConfig.reload();

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            TraitAttributeHandler.recalculate(player);
        }
    }
}
