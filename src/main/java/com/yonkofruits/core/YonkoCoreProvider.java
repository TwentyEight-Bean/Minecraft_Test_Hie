package com.yonkofruits.core;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class YonkoCoreProvider implements ICapabilitySerializable<CompoundTag> {
    public static final Capability<IYonkoCoreData> CORE_DATA = CapabilityManager.get(new CapabilityToken<>() {});
    private final YonkoCoreData backend = new YonkoCoreData();
    private final LazyOptional<IYonkoCoreData> optional = LazyOptional.of(() -> backend);

    @Override public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == CORE_DATA ? optional.cast() : LazyOptional.empty();
    }
    public void invalidate() { optional.invalidate(); }
    @Override public CompoundTag serializeNBT() { CompoundTag t = new CompoundTag(); backend.saveNBT(t); return t; }
    @Override public void deserializeNBT(CompoundTag nbt) { backend.loadNBT(nbt); }
}
