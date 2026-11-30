package com.example.onesie.registry;

import com.example.onesie.OnesieMod;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, OnesieMod.MODID);

    public static final RegistryObject<Item> OMZ_SPAWN_EGG = ITEMS.register("omz_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.OMZ, 0x3B8FD6, 0xE8B48A, new Item.Properties()));

    public static final RegistryObject<Item> CRYSTAL_SPAWN_EGG = ITEMS.register("crystal_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.CRYSTAL, 0x6FA8DC, 0x8B5A3C, new Item.Properties()));

    public static final RegistryObject<Item> LILY_SPAWN_EGG = ITEMS.register("lily_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.LILY, 0xF29AC0, 0x5A3B2E, new Item.Properties()));

    public static final RegistryObject<Item> ROXY_SPAWN_EGG = ITEMS.register("roxy_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.ROXY, 0xD93A1E, 0x2B2B2B, new Item.Properties()));
}
