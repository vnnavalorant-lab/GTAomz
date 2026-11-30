package com.example.onesie.client;

import com.example.onesie.OnesieMod;
import com.example.onesie.entity.CrystalEntity;
import com.example.onesie.entity.LilyEntity;
import com.example.onesie.entity.OmzEntity;
import com.example.onesie.entity.RoxyEntity;
import com.example.onesie.registry.ModEntities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.InputStream;

@Mod.EventBusSubscriber(modid = OnesieMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class OnesieClient {
    private static final ResourceLocation OMZ_MODEL_FILE =
            new ResourceLocation(OnesieMod.MODID, "models/entity/omz.bin");
    private static final ResourceLocation OMZ_TEXTURE =
            new ResourceLocation(OnesieMod.MODID, "textures/entity/omz.png");
    private static final ResourceLocation CRYSTAL_MODEL_FILE =
            new ResourceLocation(OnesieMod.MODID, "models/entity/crystal.bin");
    private static final ResourceLocation CRYSTAL_TEXTURE =
            new ResourceLocation(OnesieMod.MODID, "textures/entity/crystal.png");
    private static final ResourceLocation LILY_MODEL_FILE =
            new ResourceLocation(OnesieMod.MODID, "models/entity/lily.bin");
    private static final ResourceLocation LILY_TEXTURE =
            new ResourceLocation(OnesieMod.MODID, "textures/entity/lily.png");
    private static final ResourceLocation ROXY_MODEL_FILE =
            new ResourceLocation(OnesieMod.MODID, "models/entity/roxy.bin");
    private static final ResourceLocation ROXY_TEXTURE =
            new ResourceLocation(OnesieMod.MODID, "textures/entity/roxy.png");
    private static volatile SkinnedModelData omzModel;
    private static volatile SkinnedModelData crystalModel;
    private static volatile SkinnedModelData lilyModel;
    private static volatile SkinnedModelData roxyModel;

    private OnesieClient() {}

    /** Modelo e textura pelo ID do morph (omz, crystal, lily, roxy); {@code null} se desconhecido. */
    public static SkinnedModelData getModel(String id) {
        return switch (id) {
            case "omz" -> omzModel;
            case "crystal" -> crystalModel;
            case "lily" -> lilyModel;
            case "roxy" -> roxyModel;
            default -> null;
        };
    }

    public static ResourceLocation getTexture(String id) {
        return switch (id) {
            case "omz" -> OMZ_TEXTURE;
            case "crystal" -> CRYSTAL_TEXTURE;
            case "lily" -> LILY_TEXTURE;
            case "roxy" -> ROXY_TEXTURE;
            default -> null;
        };
    }

    public static SkinnedModelData getOmzModel() { return omzModel; }
    public static SkinnedModelData getCrystalModel() { return crystalModel; }
    public static SkinnedModelData getLilyModel() { return lilyModel; }
    public static SkinnedModelData getRoxyModel() { return roxyModel; }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.OMZ.get(),
                ctx -> new BrawlerRenderer<OmzEntity>(ctx, OMZ_TEXTURE, OnesieClient::getOmzModel));
        event.registerEntityRenderer(ModEntities.CRYSTAL.get(),
                ctx -> new BrawlerRenderer<CrystalEntity>(ctx, CRYSTAL_TEXTURE, OnesieClient::getCrystalModel));
        event.registerEntityRenderer(ModEntities.LILY.get(),
                ctx -> new BrawlerRenderer<LilyEntity>(ctx, LILY_TEXTURE, OnesieClient::getLilyModel));
        event.registerEntityRenderer(ModEntities.ROXY.get(),
                ctx -> new BrawlerRenderer<RoxyEntity>(ctx, ROXY_TEXTURE, OnesieClient::getRoxyModel));
    }

    /** Carrega (e recarrega com F3+T) os modelos a partir do resource pack. */
    @SubscribeEvent
    public static void registerReloadListener(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener)
                OnesieClient::reload);
    }

    private static void reload(ResourceManager manager) {
        omzModel = loadModel(manager, OMZ_MODEL_FILE);
        crystalModel = loadModel(manager, CRYSTAL_MODEL_FILE);
        lilyModel = loadModel(manager, LILY_MODEL_FILE);
        roxyModel = loadModel(manager, ROXY_MODEL_FILE);
    }

    private static SkinnedModelData loadModel(ResourceManager manager, ResourceLocation file) {
        try (InputStream in = manager.getResourceOrThrow(file).open()) {
            return SkinnedModelData.load(in);
        } catch (Exception ex) {
            throw new RuntimeException("Falha ao carregar " + file, ex);
        }
    }
}
