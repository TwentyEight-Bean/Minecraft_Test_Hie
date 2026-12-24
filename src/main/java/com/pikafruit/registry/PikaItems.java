package com.pikafruit.registry;

import com.magufruit.MaguFruitMod;
import com.pikafruit.item.AmaNoMurakumoItem;
import com.pikafruit.item.PikaFruitItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class PikaItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MaguFruitMod.MOD_ID);

    public static final RegistryObject<Item> PIKA_PIKA_NO_MI =
            ITEMS.register("pika_pika_no_mi", PikaFruitItem::new);

    public static final RegistryObject<Item> AMA_NO_MURAKUMO =
            ITEMS.register("ama_no_murakumo", AmaNoMurakumoItem::new);

    private PikaItems() {}
}
