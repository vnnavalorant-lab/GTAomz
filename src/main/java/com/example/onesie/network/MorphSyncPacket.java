package com.example.onesie.network;

import com.example.onesie.morph.ClientMorphState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Servidor -> clientes: "o jogador X agora é Y" (Y vazio = sem morph). */
public record MorphSyncPacket(UUID player, String morph) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeUUID(player);
        buf.writeUtf(morph);
    }

    public static MorphSyncPacket decode(FriendlyByteBuf buf) {
        return new MorphSyncPacket(buf.readUUID(), buf.readUtf());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientMorphState.set(player, morph));
        ctx.get().setPacketHandled(true);
    }
}
