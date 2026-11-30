package com.example.onesie.client;

import com.example.onesie.entity.BrawlerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.function.Supplier;

/** Renderer genérico para mobs com malha esqueletal (Omz, Crystal, Lily, Roxy): cada um passa sua textura e seu modelo. */
public class BrawlerRenderer<T extends BrawlerEntity> extends EntityRenderer<T> {
    private final ResourceLocation texture;
    private final Supplier<SkinnedModelData> modelSupplier;
    private final SkinnedModelPainter painter = new SkinnedModelPainter();

    public BrawlerRenderer(EntityRendererProvider.Context context, ResourceLocation texture,
                           Supplier<SkinnedModelData> modelSupplier) {
        super(context);
        this.texture = texture;
        this.modelSupplier = modelSupplier;
        this.shadowRadius = 0.45F * BrawlerEntity.SCALE;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        SkinnedModelData model = modelSupplier.get();
        if (model != null) {
            painter.render(model, texture, BrawlerEntity.SCALE,
                    Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot),
                    entity.deathTime, partialTick,
                    entity.getAttackTicks(), BrawlerEntity.ATTACK_LENGTH,
                    Mth.lerp(partialTick, entity.animSpeedO, entity.animSpeed) * 20.0F, // blocos/s
                    Mth.lerp(partialTick, entity.animDistO, entity.animDist),
                    entity.tickCount + partialTick,
                    poseStack, buffer, packedLight, LivingEntityRenderer.getOverlayCoords(entity, 0.0F));
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight); // nome/etiqueta
    }
}
