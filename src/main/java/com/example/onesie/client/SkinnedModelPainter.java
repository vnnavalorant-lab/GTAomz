package com.example.onesie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Escolhe idle / walk / run / attack, faz o skinning e desenha a malha. Usado tanto pelos mobs
 * ({@link BrawlerRenderer}) quanto pelo morph de jogadores; cada chamador mantém a sua instância (buffer de pose).
 */
public final class SkinnedModelPainter {
    /** Abaixo disto (blocos/s) fica em idle; acima de WALK_RUN_SPLIT usa o clipe de corrida. */
    private static final float MOVE_THRESHOLD = 0.25F;
    private static final float WALK_RUN_SPLIT = 2.5F;

    private float[] pose = new float[0];

    /**
     * @param scale          escala em relação ao modelo base (1,8 blocos)
     * @param attackTicks    ticks restantes do ataque (0 = sem ataque)
     * @param attackLength   duração total do ataque em ticks
     * @param speedBps       velocidade em blocos/s
     * @param distWalked     distância acumulada (interpolada) para casar a passada com o chão
     * @param ageTicks       tempo de vida em ticks (+ partialTick), para o idle
     */
    public void render(SkinnedModelData model, ResourceLocation texture, float scale, float bodyYawDeg, int deathTime,
                       float partialTick, int attackTicks, int attackLength, float speedBps, float distWalked,
                       float ageTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int overlay) {
        if (pose.length != model.boneCount * 12) pose = new float[model.boneCount * 12];
        if (!selectPose(model, scale, attackTicks, attackLength, speedBps, distWalked, ageTicks, partialTick)) return;

        poseStack.pushPose();
        // o modelo olha para +Z (sul) com yaw 0, igual às entidades do jogo
        poseStack.mulPose(Axis.YP.rotationDegrees(-bodyYawDeg));
        poseStack.scale(scale, scale, scale);
        if (deathTime > 0) {
            float fall = (deathTime + partialTick - 1.0F) / 20.0F * 1.6F;
            fall = Mth.sqrt(Math.min(fall, 1.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(fall * 90.0F));
        }
        model.skin(pose);
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        emit(model, poseStack.last().pose(), poseStack.last().normal(), vc, packedLight, overlay);
        poseStack.popPose();
    }

    private boolean selectPose(SkinnedModelData m, float scale, int attackTicks, int attackLength, float speedBps,
                               float distWalked, float ageTicks, float pt) {
        if (attackTicks > 0) {
            SkinnedModelData.Anim a = m.anim("attack");
            if (a == null) return false;
            float seconds = (attackLength - attackTicks + pt) / 20.0F;
            m.sample(a, seconds * a.fps, pose);
            return true;
        }
        if (speedBps > MOVE_THRESHOLD) {
            SkinnedModelData.Anim a = m.anim(speedBps > WALK_RUN_SPLIT ? "run" : "walk");
            if (a != null && a.stride > 0.0F) {
                float cycles = distWalked / (a.stride * scale); // fase do ciclo pela distância andada => pés não deslizam
                m.sample(a, (cycles - (float) Math.floor(cycles)) * (a.frames - 1), pose);
                return true;
            }
        }
        SkinnedModelData.Anim idle = m.anim("idle");
        if (idle == null) return false;
        m.sample(idle, (ageTicks / 20.0F) * idle.fps, pose);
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
