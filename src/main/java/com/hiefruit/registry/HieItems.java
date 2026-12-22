package com.hiefruit.registry;

import com.magufruit.MaguFruitMod;
import com.hiefruit.item.HieFruitItem;
import com.hiefruit.item.IceSaberItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class HieItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MaguFruitMod.MOD_ID);

    public static final RegistryObject<Item> HIE_HIE_NO_MI = ITEMS.register("hie_hie_no_mi", HieFruitItem::new);
    public static final RegistryObject<Item> ICE_SABER = ITEMS.register("ice_saber", IceSaberItem::new);

    private HieItems() {}
}
