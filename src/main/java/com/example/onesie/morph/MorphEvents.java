package com.example.onesie.morph;

import com.example.onesie.OnesieMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Eventos do servidor: comandos e manter morph/clientes em dia. */
@Mod.EventBusSubscriber(modid = OnesieMod.MODID)
public final class MorphEvents {
    private MorphEvents() {}

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        MorphCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            MorphManager.syncAllTo(player);   // o que os outros são, para quem entrou
            MorphManager.broadcast(player);   // o que quem entrou é, para todos
        }
    }

    /** Garante que o morph passa para o corpo novo após morrer / voltar do End. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        String id = MorphManager.get(event.getOriginal());
        if (!id.isEmpty()) MorphManager.store(event.getEntity(), id);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) MorphManager.broadcast(player);
    }
}
