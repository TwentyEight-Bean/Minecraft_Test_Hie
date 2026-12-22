package com.hiefruit;

import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.command.HieCommand;
import com.hiefruit.config.HieConfig;
import com.hiefruit.network.HieNetwork;
import com.hiefruit.registry.HieEntities;
import com.hiefruit.registry.HieItems;
import com.hiefruit.skill.HieCombatEvents;
import com.hiefruit.skill.HieSkillManager;
import com.hiefruit.skill.TemporaryIceManager;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(HieFruitMod.MOD_ID)
public class HieFruitMod {
    public static final String MOD_ID = "hiefruit";

    public HieFruitMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, HieConfig.COMMON_SPEC, "hiefruit-common.toml");

        HieItems.ITEMS.register(modBus);
        HieEntities.ENTITIES.register(modBus);

        modBus.addListener(this::onCommonSetup);
        modBus.addListener(HieCapabilityEvents::onRegisterCapabilities);
        modBus.addListener(this::onAddCreative);

        MinecraftForge.EVENT_BUS.register(HieCapabilityEvents.class);
        MinecraftForge.EVENT_BUS.register(HieSkillManager.class);
        MinecraftForge.EVENT_BUS.register(HieCombatEvents.class);
        MinecraftForge.EVENT_BUS.register(TemporaryIceManager.class);
        MinecraftForge.EVENT_BUS.register(HieCommand.class);
    }

    private void onCommonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(HieNetwork::register);
    }

    private void onAddCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(HieItems.HIE_HIE_NO_MI);
            event.accept(HieItems.ICE_SABER);
        }
    }
}
