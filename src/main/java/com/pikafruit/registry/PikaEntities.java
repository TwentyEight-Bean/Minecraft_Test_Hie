package com.pikafruit.registry;

import com.magufruit.MaguFruitMod;
import com.pikafruit.entity.PikaProjectileEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class PikaEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MaguFruitMod.MOD_ID);

    public static final RegistryObject<EntityType<PikaProjectileEntity>> PIKA_PROJECTILE =
            ENTITIES.register("pika_projectile", () -> EntityType.Builder.<PikaProjectileEntity>of(
                            PikaProjectileEntity::new, MobCategory.MISC)
                    .sized(0.75F, 0.75F)
                    .clientTrackingRange(128)
                    .updateInterval(1)
                    .fireImmune()
                    .build("pika_projectile"));

    private PikaEntities() {}
}
