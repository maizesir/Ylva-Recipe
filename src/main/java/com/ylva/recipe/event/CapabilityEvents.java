package com.ylva.recipe.event;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.capability.NutritionProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 给玩家挂上营养值 Capability。
 *
 * <p>1.20.1 的能力挂在实体上，所有玩家实体（客户端与服务端）都会走到这里，
 * 序列化与同步由 Forge 负责。</p>
 *
 * <p>必须同时注册失效回调：Forge 的约定是「实体被移除时，所有 provider 都要让
 * 自己的 {@code LazyOptional} 失效」。漏掉这一步时，其它模组缓存的
 * {@code LazyOptional} 会一直解析成功，它们按失效回调清理的缓存就永远清不掉。</p>
 */
@Mod.EventBusSubscriber(modid = YlvaRecipe.MODID)
public final class CapabilityEvents {
    private static final ResourceLocation NUTRITION_KEY =
            new ResourceLocation(YlvaRecipe.MODID, "nutrition");

    private CapabilityEvents() {
    }

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (!(event.getObject() instanceof Player)) {
            return;
        }
        NutritionProvider provider = new NutritionProvider();
        event.addCapability(NUTRITION_KEY, provider);
        // 玩家被移除 / 死亡时失效，避免外部持有的 LazyOptional 变成永久有效
        event.addListener(provider::invalidate);
    }
}
