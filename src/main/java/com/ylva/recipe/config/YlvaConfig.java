package com.ylva.recipe.config;

import com.ylva.recipe.trait.DefaultFoodTraits;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public final class YlvaConfig {
    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.DoubleValue MAX_NUTRITION;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> FOOD_TRAITS;

    private static final ForgeConfigSpec.DoubleValue MULTI_COMPONENT_BETA;
    private static final ForgeConfigSpec.IntValue MOD_SMOOTH_CENTER;
    private static final ForgeConfigSpec.DoubleValue MOD_SMOOTH_WIDTH;

    private static final ForgeConfigSpec.DoubleValue LOW_RMAX;
    private static final ForgeConfigSpec.DoubleValue LOW_PHALF;
    private static final ForgeConfigSpec.DoubleValue LOW_RNEG;
    private static final ForgeConfigSpec.DoubleValue LOW_PHALF_NEG;
    private static final ForgeConfigSpec.DoubleValue LOW_RCAP;

    private static final ForgeConfigSpec.DoubleValue HIGH_RMAX;
    private static final ForgeConfigSpec.DoubleValue HIGH_PHALF;
    private static final ForgeConfigSpec.DoubleValue HIGH_RNEG;
    private static final ForgeConfigSpec.DoubleValue HIGH_PHALF_NEG;
    private static final ForgeConfigSpec.DoubleValue HIGH_RCAP;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.comment("Nutrition system settings.").push("nutrition");
        MAX_NUTRITION = builder
                .comment("Base maximum nutrition value for players (M in the trait formula).",
                        "Attribute modifiers (datapacks, commands, other mods) stack on top of this base value.")
                .defineInRange("maxNutrition", 200.0D, 1.0D, 1_000_000.0D);
        builder.pop();

        builder.comment("Dish trait settings.").push("trait");
        FOOD_TRAITS = builder
                .comment("Traits attached to foods.",
                        "Format: itemId|attributeId|level[|special]",
                        "Example: minecraft:rabbit|minecraft:generic.max_health|1",
                        "Special traits render in blue and do not count towards K.")
                .defineListAllowEmpty("foodTraits", DefaultFoodTraits.ALL, o -> o instanceof String);

        MULTI_COMPONENT_BETA = builder
                .comment("Multi-trait penalty: N_eff = N / (1 + beta * (K - 1)).")
                .defineInRange("multiComponentBeta", 0.2D, 0.0D, 100.0D);
        MOD_SMOOTH_CENTER = builder
                .comment("Loaded mod count at which the low-mod and high-mod formulas weigh equally.")
                .defineInRange("modSmoothCenter", 50, 0, 100_000);
        MOD_SMOOTH_WIDTH = builder
                .comment("Smoothness of the low-mod to high-mod transition.")
                .defineInRange("modSmoothWidth", 10.0D, 0.1D, 100_000.0D);

        builder.comment("Curve used when the loaded mod count is low.").push("lowMod");
        LOW_RMAX = builder.comment("Maximum positive rate.").defineInRange("Rmax", 2.5D, 0.0D, 100.0D);
        LOW_PHALF = builder.comment("Half-saturation point for positive P.").defineInRange("Phalf", 8.0D, 0.001D, 100_000.0D);
        LOW_RNEG = builder.comment("Maximum negative rate.").defineInRange("Rneg", 0.8D, 0.0D, 100.0D);
        LOW_PHALF_NEG = builder.comment("Half-saturation point for negative P.").defineInRange("PhalfNeg", 8.0D, 0.001D, 100_000.0D);
        LOW_RCAP = builder.comment("Lower bound applied to the negative rate.").defineInRange("Rcap", 0.5D, 0.0D, 100.0D);
        builder.pop();

        builder.comment("Curve used when the loaded mod count is high.").push("highMod");
        HIGH_RMAX = builder.comment("Maximum positive rate.").defineInRange("Rmax", 0.5D, 0.0D, 100.0D);
        HIGH_PHALF = builder.comment("Half-saturation point for positive P.").defineInRange("Phalf", 12.0D, 0.001D, 100_000.0D);
        HIGH_RNEG = builder.comment("Maximum negative rate.").defineInRange("Rneg", 0.3D, 0.0D, 100.0D);
        HIGH_PHALF_NEG = builder.comment("Half-saturation point for negative P.").defineInRange("PhalfNeg", 15.0D, 0.001D, 100_000.0D);
        HIGH_RCAP = builder.comment("Lower bound applied to the negative rate.").defineInRange("Rcap", 0.4D, 0.0D, 100.0D);
        builder.pop();

        builder.pop();

        SPEC = builder.build();
    }

    private YlvaConfig() {
    }

    public static double maxNutrition() {
        return MAX_NUTRITION.get();
    }

    public static List<? extends String> foodTraits() {
        return FOOD_TRAITS.get();
    }

    public static double multiComponentBeta() {
        return MULTI_COMPONENT_BETA.get();
    }

    public static int modSmoothCenter() {
        return MOD_SMOOTH_CENTER.get();
    }

    public static double modSmoothWidth() {
        return MOD_SMOOTH_WIDTH.get();
    }

    public static double lowRmax() {
        return LOW_RMAX.get();
    }

    public static double lowPhalf() {
        return LOW_PHALF.get();
    }

    public static double lowRneg() {
        return LOW_RNEG.get();
    }

    public static double lowPhalfNeg() {
        return LOW_PHALF_NEG.get();
    }

    public static double lowRcap() {
        return LOW_RCAP.get();
    }

    public static double highRmax() {
        return HIGH_RMAX.get();
    }

    public static double highPhalf() {
        return HIGH_PHALF.get();
    }

    public static double highRneg() {
        return HIGH_RNEG.get();
    }

    public static double highPhalfNeg() {
        return HIGH_PHALF_NEG.get();
    }

    public static double highRcap() {
        return HIGH_RCAP.get();
    }
}
