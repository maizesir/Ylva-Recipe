package com.ylva.recipe.capability;

import com.ylva.recipe.nutrition.NutritionData;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 玩家营养值的 Capability 实现。
 *
 * <p>序列化沿用 {@link NutritionData#CODEC}，与 1.21 版本的存档结构一致：
 * {@code {entries: [{source, amount, traits}]}}。</p>
 */
public class NutritionProvider implements ICapabilityProvider, INBTSerializable<CompoundTag> {
    private final LazyOptional<NutritionProvider> holder = LazyOptional.of(() -> this);
    private NutritionData data = new NutritionData();

    public NutritionData data() {
        return data;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> capability, @Nullable Direction side) {
        return ModCapabilities.NUTRITION.orEmpty(capability, holder);
    }

    @Override
    public CompoundTag serializeNBT() {
        Tag encoded = NutritionData.CODEC.encodeStart(NbtOps.INSTANCE, data).result().orElseGet(CompoundTag::new);
        return encoded instanceof CompoundTag compound ? compound : new CompoundTag();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        NutritionData.CODEC.parse(NbtOps.INSTANCE, nbt).result().ifPresent(parsed -> this.data = parsed);
    }

    /**
     * 玩家重生时把旧实体的数据搬过来。
     *
     * <p>复制内容而不是共享引用：旧实体在 {@code PlayerEvent.Clone} 之后仍可能被
     * 其它模组短暂持有，共享同一个可变对象会让两边的写入互相影响。</p>
     */
    public void copyFrom(NutritionProvider other) {
        this.data = new NutritionData(other.data.entries());
    }

    /** 能力被移除时释放 LazyOptional，避免残留引用。 */
    public void invalidate() {
        holder.invalidate();
    }
}
