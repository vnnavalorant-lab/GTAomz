package com.example.onesie.client;

import com.example.onesie.OnesieMod;
import com.example.onesie.entity.BrawlerEntity;
import com.example.onesie.morph.ClientMorphState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderArmEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Desenha jogadores morphados com o modelo da entidade (visual apenas: a hitbox continua a do jogador). */
@Mod.EventBusSubscriber(modid = OnesieMod.MODID, value = Dist.CLIENT)
public final class MorphClientEvents {
    /** Escala do morph em jogadores: 1.0 = 1,8 blocos, igual à altura do jogador. */
    private static final float MORPH_SCALE = 1.0F;

    private static final SkinnedModelPainter PAINTER = new SkinnedModelPainter();
    private static final Map<UUID, MorphAnim> ANIMS = new HashMap<>();

    private MorphClientEvents() {}

    /** Estado de animação de um jogador morphado (equivalente aos campos anim* do BrawlerEntity). */
    private static final class MorphAnim {
        float animSpeed, animSpeedO, animDist, animDistO;
        int attackTicks;
        boolean wasSwinging;

        void tick(AbstractClientPlayer p) {
            animSpeedO = animSpeed;
            animDistO = animDist;
            double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
            float moved = (float) Math.sqrt(dx * dx + dz * dz);
            animSpeed += (moved - animSpeed) * 0.4F;
            animDist += animSpeed;
            if (attackTicks > 0) attackTicks--;
            boolean swinging = p.swinging;
            if (swinging && !wasSwinging && attackTicks == 0) attackTicks = BrawlerEntity.ATTACK_LENGTH;
            wasSwinging = swinging;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        for (AbstractClientPlayer p : mc.level.players()) {
            if (ClientMorphState.get(p.getUUID()) != null) {
                ANIMS.computeIfAbsent(p.getUUID(), k -> new MorphAnim()).tick(p);
            }
        }
        ANIMS.keySet().removeIf(id -> ClientMorphState.get(id) == null);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        String id = ClientMorphState.get(player.getUUID());
        if (id == null || player.isSpectator()) return;
        event.setCanceled(true); // some o corpo normal do jogador (inclui sombra e etiqueta de nome)
        if (player.isInvisible()) return;

        SkinnedModelData model = OnesieClient.getModel(id);
        ResourceLocation texture = OnesieClient.getTexture(id);
        if (model == null || texture == null) return;
        MorphAnim a = ANIMS.computeIfAbsent(player.getUUID(), k -> new MorphAnim());
        float pt = event.getPartialTick();
        PAINTER.render(model, texture, MORPH_SCALE,
                Mth.rotLerp(pt, player.yBodyRotO, player.yBodyRot),
                player.deathTime, pt,
                a.attackTicks, BrawlerEntity.ATTACK_LENGTH,
                Mth.lerp(pt, a.animSpeedO, a.animSpeed) * 20.0F,
                Mth.lerp(pt, a.animDistO, a.animDist),
                player.tickCount + pt,
                event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(),
                LivingEntityRenderer.getOverlayCoords(player, 0.0F));
    }

    /** Em primeira pessoa não mostra o braço do jogador quando morphado. */
    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        if (ClientMorphState.get(event.getPlayer().getUUID()) != null) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientMorphState.clear();
        ANIMS.clear();
    }
}
