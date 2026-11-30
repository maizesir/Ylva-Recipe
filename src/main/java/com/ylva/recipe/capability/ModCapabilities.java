package com.ylva.recipe.capability;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

/**
 * 模组对外暴露的能力。
 *
 * <p>1.20.1 没有 NeoForge 的 Attachment API，玩家营养值改用 Forge Capability 承载，
 * 这样其它模组也能通过 {@link #NUTRITION} 读取而无需反射。</p>
 */
public final class ModCapabilities {
    public static final Capability<NutritionProvider> NUTRITION = CapabilityManager.get(new CapabilityToken<>() {
    });

    private ModCapabilities() {
    }
}
