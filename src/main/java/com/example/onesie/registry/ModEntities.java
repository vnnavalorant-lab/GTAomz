package com.example.onesie.registry;

import com.example.onesie.OnesieMod;
import com.example.onesie.entity.BrawlerEntity;
import com.example.onesie.entity.CrystalEntity;
import com.example.onesie.entity.LilyEntity;
import com.example.onesie.entity.OmzEntity;
import com.example.onesie.entity.RoxyEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, OnesieMod.MODID);

    public static final RegistryObject<EntityType<OmzEntity>> OMZ = ENTITIES.register("omz",
            () -> EntityType.Builder.<OmzEntity>of(OmzEntity::new, MobCategory.MONSTER)
                    .sized(0.6F * BrawlerEntity.SCALE, 1.8F * BrawlerEntity.SCALE)
                    .clientTrackingRange(10)
                    .build("omz"));

    public static final RegistryObject<EntityType<CrystalEntity>> CRYSTAL = ENTITIES.register("crystal",
            () -> EntityType.Builder.<CrystalEntity>of(CrystalEntity::new, MobCategory.MONSTER)
                    .sized(0.6F * BrawlerEntity.SCALE, 1.8F * BrawlerEntity.SCALE)
                    .clientTrackingRange(10)
                    .build("crystal"));

    public static final RegistryObject<EntityType<LilyEntity>> LILY = ENTITIES.register("lily",
            () -> EntityType.Builder.<LilyEntity>of(LilyEntity::new, MobCategory.MONSTER)
                    .sized(0.6F * BrawlerEntity.SCALE, 1.8F * BrawlerEntity.SCALE)
                    .clientTrackingRange(10)
                    .build("lily"));

    public static final RegistryObject<EntityType<RoxyEntity>> ROXY = ENTITIES.register("roxy",
            () -> EntityType.Builder.<RoxyEntity>of(RoxyEntity::new, MobCategory.MONSTER)
                    .sized(0.6F * BrawlerEntity.SCALE, 1.8F * BrawlerEntity.SCALE)
                    .clientTrackingRange(10)
                    .build("roxy"));
}
