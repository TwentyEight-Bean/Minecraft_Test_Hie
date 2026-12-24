package com.pikafruit.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class PikaDataProvider implements ICapabilitySerializable<CompoundTag> {
    public static final Capability<IPikaData> PIKA_DATA =
            CapabilityManager.get(new CapabilityToken<>() {});

    private final PikaData backend = new PikaData();
    private final LazyOptional<IPikaData> optional = LazyOptional.of(() -> backend);

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == PIKA_DATA ? optional.cast() : LazyOptional.empty();
    }

    public void invalidate() { optional.invalidate(); }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        backend.saveNBT(tag);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) { backend.loadNBT(nbt); }
}
