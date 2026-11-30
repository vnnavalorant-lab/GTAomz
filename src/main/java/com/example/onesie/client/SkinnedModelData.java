package com.example.onesie.client;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * Malha com skinning por CPU + clipes de animação já "assados" (uma matriz 3x4 de pele por osso por quadro).
 * Java puro, sem dependência do Minecraft. Gerado por tools/export_model.py.
 */
public final class SkinnedModelData {
    public static final class Anim {
        public String name;
        public boolean loop;
        public float fps;
        /** Blocos percorridos por ciclo (só walk/run); usado para casar a passada com a distância andada. */
        public float stride;
        public int frames;
        float[] data; // frames * boneCount * 12 (matriz 3x4 em linhas)

        public float duration() { return (frames - 1) / fps; }
    }

    public final int boneCount, vertexCount, indexCount;
    public final float[] pos, nrm, uv;
    final byte[] boneIdx;
    final float[] weight;
    public final int[] index;
    private final Map<String, Anim> anims = new HashMap<>();

    // buffers de saída do skinning (reutilizados; o render roda em uma única thread)
    public final float[] outPos, outNrm;

    private SkinnedModelData(DataInputStream in) throws IOException {
        if (in.readInt() != 0x4F4E5331) throw new IOException("arquivo .bin de modelo invalido (magic)");
        boneCount = in.readInt();
        vertexCount = in.readInt();
        indexCount = in.readInt();
        pos = new float[vertexCount * 3];
        nrm = new float[vertexCount * 3];
        uv = new float[vertexCount * 2];
        boneIdx = new byte[vertexCount * 4];
        weight = new float[vertexCount * 4];
        for (int i = 0; i < vertexCount; i++) {
            for (int k = 0; k < 3; k++) pos[i * 3 + k] = in.readFloat();
            for (int k = 0; k < 3; k++) nrm[i * 3 + k] = in.readFloat();
            uv[i * 2] = in.readFloat();
            uv[i * 2 + 1] = in.readFloat();
            in.readFully(boneIdx, i * 4, 4);
            for (int k = 0; k < 4; k++) weight[i * 4 + k] = in.readFloat();
        }
        index = new int[indexCount];
        for (int i = 0; i < indexCount; i++) index[i] = in.readInt();
        int n = in.readInt();
        for (int a = 0; a < n; a++) {
            Anim an = new Anim();
            byte[] nb = new byte[in.readUnsignedShort()];
            in.readFully(nb);
            an.name = new String(nb, java.nio.charset.StandardCharsets.UTF_8);
            an.loop = in.readBoolean();
            an.fps = in.readFloat();
            an.stride = in.readFloat();
            an.frames = in.readInt();
            int count = an.frames * boneCount * 12;
            byte[] raw = new byte[count * 4];
            in.readFully(raw);
            an.data = new float[count];
            ByteBuffer.wrap(raw).asFloatBuffer().get(an.data);
            anims.put(an.name, an);
        }
        outPos = new float[vertexCount * 3];
        outNrm = new float[vertexCount * 3];
    }

    public static SkinnedModelData load(InputStream raw) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(raw, 1 << 16))) {
            return new SkinnedModelData(in);
        }
    }

    public Anim anim(String name) { return anims.get(name); }

    /** Pose interpolada no quadro fracionário {@code frame}; {@code out} tem boneCount*12 floats. */
    public void sample(Anim a, float frame, float[] out) {
        int nb = boneCount * 12;
        int i0, i1;
        float f;
        if (a.loop) {
            int cycle = a.frames - 1; // o último quadro repete o primeiro
            frame = ((frame % cycle) + cycle) % cycle;
            i0 = Math.min((int) frame, cycle - 1);
            f = frame - i0;
            i1 = (i0 + 1) % cycle;
        } else {
            frame = Math.max(0f, Math.min(frame, a.frames - 1));
            i0 = Math.min((int) frame, a.frames - 1);
            f = frame - i0;
            i1 = Math.min(i0 + 1, a.frames - 1);
        }
        int o0 = i0 * nb, o1 = i1 * nb;
        for (int k = 0; k < nb; k++) out[k] = a.data[o0 + k] * (1f - f) + a.data[o1 + k] * f;
    }

    /** Skinning linear (LBS) em CPU: preenche outPos/outNrm. */
    public void skin(float[] pose) {
        for (int i = 0; i < vertexCount; i++) {
            float x = pos[i * 3], y = pos[i * 3 + 1], z = pos[i * 3 + 2];
            float nx0 = nrm[i * 3], ny0 = nrm[i * 3 + 1], nz0 = nrm[i * 3 + 2];
            float px = 0, py = 0, pz = 0, nx = 0, ny = 0, nz = 0;
            for (int j = 0; j < 4; j++) {
                float w = weight[i * 4 + j];
                if (w == 0f) continue;
                int b = (boneIdx[i * 4 + j] & 0xFF) * 12;
                px += w * (pose[b] * x + pose[b + 1] * y + pose[b + 2] * z + pose[b + 3]);
                py += w * (pose[b + 4] * x + pose[b + 5] * y + pose[b + 6] * z + pose[b + 7]);
                pz += w * (pose[b + 8] * x + pose[b + 9] * y + pose[b + 10] * z + pose[b + 11]);
                nx += w * (pose[b] * nx0 + pose[b + 1] * ny0 + pose[b + 2] * nz0);
                ny += w * (pose[b + 4] * nx0 + pose[b + 5] * ny0 + pose[b + 6] * nz0);
                nz += w * (pose[b + 8] * nx0 + pose[b + 9] * ny0 + pose[b + 10] * nz0);
            }
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 1e-6f) { nx /= len; ny /= len; nz /= len; }
            outPos[i * 3] = px; outPos[i * 3 + 1] = py; outPos[i * 3 + 2] = pz;
            outNrm[i * 3] = nx; outNrm[i * 3 + 1] = ny; outNrm[i * 3 + 2] = nz;
        }
    }
}
