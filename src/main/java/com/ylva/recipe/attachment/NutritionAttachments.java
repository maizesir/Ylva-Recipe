package com.ylva.recipe.attachment;

import com.ylva.recipe.YlvaRecipe;
import com.ylva.recipe.nutrition.NutritionData;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class NutritionAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, YlvaRecipe.MODID);

    public static final Supplier<AttachmentType<NutritionData>> NUTRITION = ATTACHMENT_TYPES.register(
            "nutrition",
            () -> AttachmentType.builder(() -> new NutritionData())
                    .serialize(NutritionData.CODEC)
                    .copyOnDeath()
                    .build()
    );

    private NutritionAttachments() {
    }
}
