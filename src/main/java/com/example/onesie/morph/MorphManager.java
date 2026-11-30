package com.example.onesie.morph;

import com.example.onesie.network.ModNetwork;
import com.example.onesie.network.MorphSyncPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

/**
 * Estado do morph no servidor. Fica nos dados persistentes do jogador (tag "PlayerPersisted", a que o Forge mantém
 * entre mortes), então sobrevive a morrer, relogar e reiniciar o servidor.
 */
public final class MorphManager {
    private static final String PERSISTED = "PlayerPersisted";
    private static final String KEY = "onesie_morph";

    private MorphManager() {}

    /** @return ID do morph atual, ou "" se não houver. */
    public static String get(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(PERSISTED, 10)) return "";
        return root.getCompound(PERSISTED).getString(KEY);
    }

    /** Só grava (sem avisar os clientes); usado ao copiar dados na morte. */
    public static void store(Player player, String id) {
        CompoundTag root = player.getPersistentData();
        CompoundTag persisted = root.getCompound(PERSISTED);
        if (id.isEmpty()) persisted.remove(KEY);
        else persisted.putString(KEY, id);
        root.put(PERSISTED, persisted);
    }

    /** Define o morph ("" remove) e avisa todos os clientes. */
    public static void set(ServerPlayer player, String id) {
        store(player, id);
        broadcast(player);
    }

    public static void broadcast(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(), new MorphSyncPacket(player.getUUID(), get(player)));
    }

    /** Manda a quem acabou de entrar o morph de todos os jogadores online. */
    public static void syncAllTo(ServerPlayer target) {
        for (ServerPlayer other : target.server.getPlayerList().getPlayers()) {
            String id = get(other);
            if (!id.isEmpty()) {
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> target),
                        new MorphSyncPacket(other.getUUID(), id));
            }
        }
    }
}
