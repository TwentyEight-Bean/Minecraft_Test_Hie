package com.hiefruit.registry;

import com.magufruit.MaguFruitMod;
import com.hiefruit.entity.HieIceDebrisEntity;
import com.hiefruit.entity.HiePrisonEntity;
import com.hiefruit.entity.HieProjectileEntity;
import com.hiefruit.entity.HieSpireEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class HieEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MaguFruitMod.MOD_ID);

    public static final RegistryObject<EntityType<HieProjectileEntity>> HIE_PROJECTILE = ENTITIES.register(
            "hie_projectile",
            () -> EntityType.Builder.<HieProjectileEntity>of(HieProjectileEntity::new, MobCategory.MISC)
                    .sized(1.4F, 1.4F)
                    .clientTrackingRange(160)
                    .updateInterval(1)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "hie_projectile").toString())
    );

    public static final RegistryObject<EntityType<HiePrisonEntity>> HIE_PRISON = ENTITIES.register(
            "hie_prison",
            () -> EntityType.Builder.<HiePrisonEntity>of(HiePrisonEntity::new, MobCategory.MISC)
                    .sized(2.2F, 3.0F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "hie_prison").toString())
    );

    public static final RegistryObject<EntityType<HieSpireEntity>> HIE_SPIRE = ENTITIES.register(
            "hie_spire",
            () -> EntityType.Builder.<HieSpireEntity>of(HieSpireEntity::new, MobCategory.MISC)
                    .sized(2.2F, 6.0F)
                    .clientTrackingRange(160)
                    .updateInterval(2)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "hie_spire").toString())
    );

    public static final RegistryObject<EntityType<HieIceDebrisEntity>> HIE_DEBRIS = ENTITIES.register(
            "hie_debris",
            () -> EntityType.Builder.<HieIceDebrisEntity>of(HieIceDebrisEntity::new, MobCategory.MISC)
                    .sized(0.75F, 0.75F)
                    .clientTrackingRange(96)
                    .updateInterval(1)
                    .build(new ResourceLocation(MaguFruitMod.MOD_ID, "hie_debris").toString())
    );

    private HieEntities() {}
}
