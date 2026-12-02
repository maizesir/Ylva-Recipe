package com.ylva.recipe.client;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.nutrition.NutritionCalculator;
import com.ylva.recipe.trait.DishTrait;
import com.ylva.recipe.trait.TraitConfig;
import com.ylva.recipe.trait.TraitFlavor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 食物 tooltip。
 *
 * <p>默认只显示一行斜体提示；按住 Shift 展开营养值与词条。
 * 词条行只有【形态描述】使用正负对应的颜色，等级绝对值超过 5 时整行改用该颜色。</p>
 */
@EventBusSubscriber(modid = YlvaRecipe.MODID, value = Dist.CLIENT)
public final class TraitTooltipEvents {
    /** 等级绝对值超过该值时，整行使用形态颜色。 */
    private static final int FULL_COLOR_THRESHOLD = 5;

    private TraitTooltipEvents() {
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.has(DataComponents.FOOD)) {
            return;
        }

        List<Component> tooltip = event.getToolTip();
        if (!Screen.hasShiftDown()) {
            tooltip.add(holdShiftLine());
            return;
        }

        List<DishTrait> traits = TraitConfig.traitsFor(stack);
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food == null) {
            return;
        }
        double nutrition = NutritionCalculator.calculate(food, traits);
        tooltip.add(Component.translatable("ylva_recipe.tooltip.nutrition", formatNumber(nutrition))
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));

        if (traits.isEmpty()) {
            return;
        }

        // 正数词条在前，负数词条在后；同组内按等级绝对值升序。
        List<DishTrait> sorted = new ArrayList<>(traits);
        sorted.sort(Comparator
                .comparingInt((DishTrait trait) -> trait.level() >= 0 ? 0 : 1)
                .thenComparingInt(trait -> Math.abs(trait.level())));

        for (DishTrait trait : sorted) {
            tooltip.add(formatTrait(trait));
        }
    }

    /** 斜体浅灰提示，只有 shift 为黄色。 */
    private static Component holdShiftLine() {
        return Component.translatable("ylva_recipe.tooltip.hold_shift",
                        Component.literal("shift").withStyle(ChatFormatting.YELLOW))
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
    }

    private static Component formatTrait(DishTrait trait) {
        ChatFormatting color = traitColor(trait);
        boolean fullColor = Math.abs(trait.level()) > FULL_COLOR_THRESHOLD;

        MutableComponent line = Component.literal("");
        // 关键词词条的 label 本身就是语言键；普通词条按属性与档位拼键
        String flavorKey = trait.label().isEmpty()
                ? TraitFlavor.keyFor(trait.attribute(), trait.level())
                : trait.label();
        if (flavorKey != null) {
            line.append(Component.literal("【").withStyle(color))
                    .append(Component.translatable(flavorKey).withStyle(color))
                    .append(Component.literal("】").withStyle(color));
        }

        MutableComponent description = Component.literal("")
                .append(Component.translatable(trait.attribute().value().getDescriptionId()))
                .append(Component.literal(" Lv." + trait.level()));
        description.withStyle(fullColor ? color : ChatFormatting.GRAY);

        line.append(description);
        return line;
    }

    private static ChatFormatting traitColor(DishTrait trait) {
        if (trait.special()) {
            return ChatFormatting.BLUE;
        }
        return trait.level() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED;
    }

    private static String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 1.0E-6D) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format("%.1f", value);
    }
}
