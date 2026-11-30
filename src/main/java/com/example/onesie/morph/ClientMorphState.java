package com.example.onesie.morph;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Quem está morphado em quê, do ponto de vista do cliente (preenchido pelo pacote de sincronização). Sem classes de cliente. */
public final class ClientMorphState {
    private static final Map<UUID, String> MORPHS = new ConcurrentHashMap<>();

    private ClientMorphState() {}

    public static void set(UUID player, String morph) {
        if (morph == null || morph.isEmpty()) MORPHS.remove(player);
        else MORPHS.put(player, morph);
    }

    /** @return o ID do morph ou {@code null} se o jogador não está morphado. */
    public static String get(UUID player) { return MORPHS.get(player); }

    public static void clear() { MORPHS.clear(); }
}
