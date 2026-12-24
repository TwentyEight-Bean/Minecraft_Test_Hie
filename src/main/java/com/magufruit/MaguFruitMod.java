package com.magufruit;

import com.gurafruit.capability.GuraCapabilityEvents;
import com.gurafruit.command.GuraCommand;
import com.gurafruit.registry.GuraEntities;
import com.gurafruit.registry.GuraItems;
import com.gurafruit.skill.GuraCombatEvents;
import com.gurafruit.skill.GuraSkillManager;
import com.hiefruit.capability.HieCapabilityEvents;
import com.hiefruit.command.HieCommand;
import com.hiefruit.registry.HieEntities;
import com.hiefruit.registry.HieItems;
import com.hiefruit.skill.HieCombatEvents;
import com.hiefruit.skill.HieSkillManager;
import com.hiefruit.skill.TemporaryIceManager;
import com.magufruit.capability.MaguCapabilityEvents;
import com.magufruit.command.MaguCommand;
import com.magufruit.config.MaguConfig;
import com.magufruit.network.MaguNetwork;
import com.magufruit.registry.MaguEntities;
import com.magufruit.registry.MaguItems;
import com.magufruit.skill.MaguCombatEvents;
import com.magufruit.skill.MaguSkillManager;
import com.magufruit.skill.TemporaryBlockManager;
import com.pikafruit.capability.PikaCapabilityEvents;
import com.pikafruit.command.PikaCommand;
import com.pikafruit.config.PikaConfig;
import com.pikafruit.registry.PikaEntities;
import com.pikafruit.registry.PikaItems;
import com.pikafruit.skill.PikaCombatEvents;
import com.pikafruit.skill.PikaSkillManager;
import com.yonkofruits.core.YonkoCombatCore;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(MaguFruitMod.MOD_ID)
public class MaguFruitMod {
    public static final String MOD_ID = "yonkofruits";

    public MaguFruitMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, MaguConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, PikaConfig.COMMON_SPEC, "yonkofruits-pika-common.toml");

        MaguItems.ITEMS.register(modBus); MaguEntities.ENTITIES.register(modBus);
        GuraItems.ITEMS.register(modBus); GuraEntities.ENTITIES.register(modBus);
        HieItems.ITEMS.register(modBus);  HieEntities.ENTITIES.register(modBus);
        PikaItems.ITEMS.register(modBus); PikaEntities.ENTITIES.register(modBus);

        modBus.addListener(this::commonSetup);
        modBus.addListener(this::addCreative);
        modBus.addListener(YonkoCombatCore::onRegisterCapabilities);
        modBus.addListener(MaguCapabilityEvents::onRegisterCapabilities);
        modBus.addListener(GuraCapabilityEvents::onRegisterCapabilities);
        modBus.addListener(HieCapabilityEvents::onRegisterCapabilities);
        modBus.addListener(PikaCapabilityEvents::onRegisterCapabilities);

        MinecraftForge.EVENT_BUS.register(YonkoCombatCore.class);
        MinecraftForge.EVENT_BUS.register(MaguCapabilityEvents.class);
        MinecraftForge.EVENT_BUS.register(MaguSkillManager.class);
        MinecraftForge.EVENT_BUS.register(MaguCombatEvents.class);
        MinecraftForge.EVENT_BUS.register(TemporaryBlockManager.class);
        MinecraftForge.EVENT_BUS.register(MaguCommand.class);

        MinecraftForge.EVENT_BUS.register(GuraCapabilityEvents.class);
        MinecraftForge.EVENT_BUS.register(GuraSkillManager.class);
        MinecraftForge.EVENT_BUS.register(GuraCombatEvents.class);
        MinecraftForge.EVENT_BUS.register(GuraCommand.class);

        MinecraftForge.EVENT_BUS.register(HieCapabilityEvents.class);
        MinecraftForge.EVENT_BUS.register(HieSkillManager.class);
        MinecraftForge.EVENT_BUS.register(HieCombatEvents.class);
        MinecraftForge.EVENT_BUS.register(TemporaryIceManager.class);
        MinecraftForge.EVENT_BUS.register(HieCommand.class);

        MinecraftForge.EVENT_BUS.register(PikaCapabilityEvents.class);
        MinecraftForge.EVENT_BUS.register(PikaSkillManager.class);
        MinecraftForge.EVENT_BUS.register(PikaCombatEvents.class);
        MinecraftForge.EVENT_BUS.register(PikaCommand.class);
    }

    private void commonSetup(final FMLCommonSetupEvent event) { event.enqueueWork(MaguNetwork::register); }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(MaguItems.MAGU_MAGU_NO_MI);
            event.accept(GuraItems.GURA_GURA_NO_MI); event.accept(GuraItems.MURAKUMOGIRI);
            event.accept(HieItems.HIE_HIE_NO_MI);
            event.accept(PikaItems.PIKA_PIKA_NO_MI);
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(MaguItems.MAGU_MAGU_NO_MI);
            event.accept(GuraItems.GURA_GURA_NO_MI);
            event.accept(HieItems.HIE_HIE_NO_MI);
            event.accept(PikaItems.PIKA_PIKA_NO_MI);
        }
    }
}
