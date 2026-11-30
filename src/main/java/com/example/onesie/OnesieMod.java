package com.example.onesie;

import com.example.onesie.entity.CrystalEntity;
import com.example.onesie.entity.LilyEntity;
import com.example.onesie.entity.OmzEntity;
import com.example.onesie.entity.RoxyEntity;
import com.example.onesie.network.ModNetwork;
import com.example.onesie.registry.ModEntities;
import com.example.onesie.registry.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(OnesieMod.MODID)
public class OnesieMod {
    public static final String MODID = "onesie";

    public OnesieMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModNetwork.register();
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        bus.addListener(this::onAttributes);
        bus.addListener(this::onCreativeTab);
    }

    private void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.OMZ.get(), OmzEntity.createAttributes().build());
        event.put(ModEntities.CRYSTAL.get(), CrystalEntity.createAttributes().build());
        event.put(ModEntities.LILY.get(), LilyEntity.createAttributes().build());
        event.put(ModEntities.ROXY.get(), RoxyEntity.createAttributes().build());
    }

    private void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.OMZ_SPAWN_EGG.get());
            event.accept(ModItems.CRYSTAL_SPAWN_EGG.get());
            event.accept(ModItems.LILY_SPAWN_EGG.get());
            event.accept(ModItems.ROXY_SPAWN_EGG.get());
        }
    }
}
