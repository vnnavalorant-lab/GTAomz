package com.example.onesie.client;

import com.example.onesie.entity.BrawlerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.function.Supplier;

/** Renderer genérico para mobs com malha esqueletal (Omz, Crystal, Lily, Roxy): cada um passa sua textura e seu modelo. */
public class BrawlerRenderer<T extends BrawlerEntity> extends EntityRenderer<T> {
    /** Abaixo disto (blocos/s) fica em idle; acima de WALK_RUN_SPLIT usa o clipe de corrida. */
    private static final float MOVE_THRESHOLD = 0.25F;
    private static final float WALK_RUN_SPLIT = 2.5F;

    private final ResourceLocation texture;
    private final Supplier<SkinnedModelData> modelSupplier;
    private float[] pose = new float[0];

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
            if (pose.length != model.boneCount * 12) pose = new float[model.boneCount * 12];
            if (selectPose(model, entity, partialTick)) {
                poseStack.pushPose();
                // o modelo olha para +Z (sul) com yaw 0, igual às entidades do jogo
                float bodyYaw = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
                poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
                poseStack.scale(BrawlerEntity.SCALE, BrawlerEntity.SCALE, BrawlerEntity.SCALE);
                if (entity.deathTime > 0) {
                    float fall = (entity.deathTime + partialTick - 1.0F) / 20.0F * 1.6F;
                    fall = Mth.sqrt(Math.min(fall, 1.0F));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(fall * 90.0F));
                }
                model.skin(pose);
                VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
                emit(model, poseStack.last().pose(), poseStack.last().normal(), vc, packedLight,
                        LivingEntityRenderer.getOverlayCoords(entity, 0.0F));
                poseStack.popPose();
            }
        }
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight); // nome/etiqueta
    }

    /** Escolhe idle / walk / run / attack e preenche {@link #pose}. */
    private boolean selectPose(SkinnedModelData m, BrawlerEntity e, float pt) {
        int attackTicks = e.getAttackTicks();
        if (attackTicks > 0) {
            SkinnedModelData.Anim a = m.anim("attack");
            if (a == null) return false;
            float seconds = (BrawlerEntity.ATTACK_LENGTH - attackTicks + pt) / 20.0F;
            m.sample(a, seconds * a.fps, pose);
            return true;
        }
        float speed = Mth.lerp(pt, e.animSpeedO, e.animSpeed) * 20.0F; // blocos/s
        if (speed > MOVE_THRESHOLD) {
            SkinnedModelData.Anim a = m.anim(speed > WALK_RUN_SPLIT ? "run" : "walk");
            if (a != null && a.stride > 0.0F) {
                float dist = Mth.lerp(pt, e.animDistO, e.animDist);
                float cycles = dist / (a.stride * BrawlerEntity.SCALE); // fase do ciclo pela distância andada => pés não deslizam
                m.sample(a, (cycles - (float) Math.floor(cycles)) * (a.frames - 1), pose);
                return true;
            }
        }
        SkinnedModelData.Anim idle = m.anim("idle");
        if (idle == null) return false;
        m.sample(idle, ((e.tickCount + pt) / 20.0F) * idle.fps, pose);
        return true;
    }

    /** Os RenderTypes de entidade usam QUADS: cada triângulo vira um quad degenerado (último vértice repetido). */
    private static void emit(SkinnedModelData m, Matrix4f mat, Matrix3f nmat, VertexConsumer vc, int light, int overlay) {
        final float[] p = m.outPos, n = m.outNrm, uv = m.uv;
        final int[] idx = m.index;
        for (int t = 0; t < idx.length; t += 3) {
            int a = idx[t], b = idx[t + 1], c = idx[t + 2];
            put(vc, mat, nmat, p, n, uv, a, light, overlay);
            put(vc, mat, nmat, p, n, uv, b, light, overlay);
            put(vc, mat, nmat, p, n, uv, c, light, overlay);
            put(vc, mat, nmat, p, n, uv, c, light, overlay);
        }
    }

    private static void put(VertexConsumer vc, Matrix4f mat, Matrix3f nmat, float[] p, float[] n, float[] uv,
                            int i, int light, int overlay) {
        vc.vertex(mat, p[i * 3], p[i * 3 + 1], p[i * 3 + 2])
                .color(255, 255, 255, 255)
                .uv(uv[i * 2], uv[i * 2 + 1])
                .overlayCoords(overlay)
                .uv2(light)
                .normal(nmat, n[i * 3], n[i * 3 + 1], n[i * 3 + 2])
                .endVertex();
    }
}
