package com.kaneki.mod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kaneki.mod.KanekiMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Loads the sculpted Rinkaku 3D mesh (3,432 vertices / 6,272 triangles) with smooth
 * multi-bone skinning weights and executes zero-allocation Linear Blend Skinning (LBS).
 */
public final class KaguneMeshLoader {
    private static final ResourceLocation MESH_LOC =
            new ResourceLocation(KanekiMod.MODID, "models/kagune/rinkaku_mesh.json");

    private static KaguneMeshLoader INSTANCE;
    private static boolean loadFailed = false;

    public final String[] boneNames;
    public final Map<String, Integer> boneIndexMap = new HashMap<>();
    public final int vertexCount;
    public final int triCount;

    private final float[] basePos;
    private final float[] baseNorm;
    private final float[] uvs;
    private final int[] b0, b1, b2;
    private final float[] w0, w1, w2;
    private final int[] indices;

    // Reusable per-frame scratch buffers (render thread only)
    private final float[] skinnedPos;
    private final float[] skinnedNorm;
    private final Matrix4f[] boneMats;
    private final Matrix3f[] boneNormMats;

    private KaguneMeshLoader(String[] boneNames, float[] basePos, float[] baseNorm, float[] uvs,
                             int[] b0, int[] b1, int[] b2, float[] w0, float[] w1, float[] w2, int[] indices) {
        this.boneNames = boneNames;
        for (int i = 0; i < boneNames.length; i++) {
            this.boneIndexMap.put(boneNames[i], i);
        }
        this.vertexCount = basePos.length / 3;
        this.triCount = indices.length / 3;
        this.basePos = basePos;
        this.baseNorm = baseNorm;
        this.uvs = uvs;
        this.b0 = b0;
        this.b1 = b1;
        this.b2 = b2;
        this.w0 = w0;
        this.w1 = w1;
        this.w2 = w2;
        this.indices = indices;
        this.skinnedPos = new float[basePos.length];
        this.skinnedNorm = new float[baseNorm.length];
        this.boneMats = new Matrix4f[boneNames.length];
        this.boneNormMats = new Matrix3f[boneNames.length];
        for (int i = 0; i < boneNames.length; i++) {
            this.boneMats[i] = new Matrix4f();
            this.boneNormMats[i] = new Matrix3f();
        }
    }

    public static KaguneMeshLoader getOrLoad() {
        if (INSTANCE != null || loadFailed) {
            return INSTANCE;
        }
        try {
            Optional<Resource> resOpt = Minecraft.getInstance().getResourceManager().getResource(MESH_LOC);
            if (resOpt.isEmpty()) {
                loadFailed = true;
                return null;
            }
            try (InputStreamReader reader = new InputStreamReader(resOpt.get().open(), StandardCharsets.UTF_8)) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                JsonArray bonesArr = root.getAsJsonArray("bones");
                String[] boneNames = new String[bonesArr.size()];
                for (int i = 0; i < bonesArr.size(); i++) {
                    boneNames[i] = bonesArr.get(i).getAsJsonObject().get("name").getAsString();
                }

                JsonArray posArr = root.getAsJsonArray("positions");
                int nv = posArr.size();
                float[] basePos = new float[nv * 3];
                for (int i = 0; i < nv; i++) {
                    JsonArray p = posArr.get(i).getAsJsonArray();
                    basePos[i * 3] = p.get(0).getAsFloat();
                    basePos[i * 3 + 1] = p.get(1).getAsFloat();
                    basePos[i * 3 + 2] = p.get(2).getAsFloat();
                }

                JsonArray normArr = root.getAsJsonArray("normals");
                float[] baseNorm = new float[nv * 3];
                for (int i = 0; i < nv; i++) {
                    JsonArray n = normArr.get(i).getAsJsonArray();
                    baseNorm[i * 3] = n.get(0).getAsFloat();
                    baseNorm[i * 3 + 1] = n.get(1).getAsFloat();
                    baseNorm[i * 3 + 2] = n.get(2).getAsFloat();
                }

                JsonArray uvArr = root.getAsJsonArray("uvs");
                float[] uvs = new float[nv * 2];
                for (int i = 0; i < nv; i++) {
                    JsonArray uv = uvArr.get(i).getAsJsonArray();
                    uvs[i * 2] = uv.get(0).getAsFloat();
                    uvs[i * 2 + 1] = uv.get(1).getAsFloat();
                }

                JsonArray wArr = root.getAsJsonArray("weights");
                int[] b0 = new int[nv];
                int[] b1 = new int[nv];
                int[] b2 = new int[nv];
                float[] w0 = new float[nv];
                float[] w1 = new float[nv];
                float[] w2 = new float[nv];
                for (int i = 0; i < nv; i++) {
                    JsonArray vw = wArr.get(i).getAsJsonArray();
                    if (vw.size() > 0) {
                        JsonArray e = vw.get(0).getAsJsonArray();
                        b0[i] = e.get(0).getAsInt();
                        w0[i] = e.get(1).getAsFloat();
                    }
                    if (vw.size() > 1) {
                        JsonArray e = vw.get(1).getAsJsonArray();
                        b1[i] = e.get(0).getAsInt();
                        w1[i] = e.get(1).getAsFloat();
                    }
                    if (vw.size() > 2) {
                        JsonArray e = vw.get(2).getAsJsonArray();
                        b2[i] = e.get(0).getAsInt();
                        w2[i] = e.get(1).getAsFloat();
                    }
                }

                JsonArray idxArr = root.getAsJsonArray("indices");
                int[] indices = new int[idxArr.size()];
                for (int i = 0; i < idxArr.size(); i++) {
                    indices[i] = idxArr.get(i).getAsInt();
                }

                INSTANCE = new KaguneMeshLoader(boneNames, basePos, baseNorm, uvs, b0, b1, b2, w0, w1, w2, indices);
                return INSTANCE;
            }
        } catch (Exception ex) {
            loadFailed = true;
            return null;
        }
    }

    public Matrix4f[] getBoneMatrixScratch() {
        for (Matrix4f m : this.boneMats) {
            m.identity();
        }
        return this.boneMats;
    }

    public void renderSkinned(PoseStack poseStack, VertexConsumer vc, int packedLight,
                              int r, int g, int b, int a) {
        for (int i = 0; i < this.boneMats.length; i++) {
            this.boneMats[i].normal(this.boneNormMats[i]);
        }

        // Fast scalar Linear Blend Skinning across all 3,432 vertices
        for (int i = 0; i < this.vertexCount; i++) {
            float px = this.basePos[i * 3];
            float py = this.basePos[i * 3 + 1];
            float pz = this.basePos[i * 3 + 2];
            float nx = this.baseNorm[i * 3];
            float ny = this.baseNorm[i * 3 + 1];
            float nz = this.baseNorm[i * 3 + 2];

            int i0 = this.b0[i];
            float f0 = this.w0[i];
            Matrix4f m0 = this.boneMats[i0];
            Matrix3f nm0 = this.boneNormMats[i0];

            float sx = (m0.m00() * px + m0.m10() * py + m0.m20() * pz + m0.m30()) * f0;
            float sy = (m0.m01() * px + m0.m11() * py + m0.m21() * pz + m0.m31()) * f0;
            float sz = (m0.m02() * px + m0.m12() * py + m0.m22() * pz + m0.m32()) * f0;
            float snx = (nm0.m00() * nx + nm0.m10() * ny + nm0.m20() * nz) * f0;
            float sny = (nm0.m01() * nx + nm0.m11() * ny + nm0.m21() * nz) * f0;
            float snz = (nm0.m02() * nx + nm0.m12() * ny + nm0.m22() * nz) * f0;

            float f1 = this.w1[i];
            if (f1 > 0.0001F) {
                int i1 = this.b1[i];
                Matrix4f m1 = this.boneMats[i1];
                Matrix3f nm1 = this.boneNormMats[i1];
                sx += (m1.m00() * px + m1.m10() * py + m1.m20() * pz + m1.m30()) * f1;
                sy += (m1.m01() * px + m1.m11() * py + m1.m21() * pz + m1.m31()) * f1;
                sz += (m1.m02() * px + m1.m12() * py + m1.m22() * pz + m1.m32()) * f1;
                snx += (nm1.m00() * nx + nm1.m10() * ny + nm1.m20() * nz) * f1;
                sny += (nm1.m01() * nx + nm1.m11() * ny + nm1.m21() * nz) * f1;
                snz += (nm1.m02() * nx + nm1.m12() * ny + nm1.m22() * nz) * f1;

                float f2 = this.w2[i];
                if (f2 > 0.0001F) {
                    int i2 = this.b2[i];
                    Matrix4f m2 = this.boneMats[i2];
                    Matrix3f nm2 = this.boneNormMats[i2];
                    sx += (m2.m00() * px + m2.m10() * py + m2.m20() * pz + m2.m30()) * f2;
                    sy += (m2.m01() * px + m2.m11() * py + m2.m21() * pz + m2.m31()) * f2;
                    sz += (m2.m02() * px + m2.m12() * py + m2.m22() * pz + m2.m32()) * f2;
                    snx += (nm2.m00() * nx + nm2.m10() * ny + nm2.m20() * nz) * f2;
                    sny += (nm2.m01() * nx + nm2.m11() * ny + nm2.m21() * nz) * f2;
                    snz += (nm2.m02() * nx + nm2.m12() * ny + nm2.m22() * nz) * f2;
                }
            }

            float nLen = (float) Math.sqrt(snx * snx + sny * sny + snz * snz);
            if (nLen > 1e-5F) {
                snx /= nLen;
                sny /= nLen;
                snz /= nLen;
            }
            this.skinnedPos[i * 3] = sx;
            this.skinnedPos[i * 3 + 1] = sy;
            this.skinnedPos[i * 3 + 2] = sz;
            this.skinnedNorm[i * 3] = snx;
            this.skinnedNorm[i * 3 + 1] = sny;
            this.skinnedNorm[i * 3 + 2] = snz;
        }

        Matrix4f viewPose = poseStack.last().pose();
        Matrix3f viewNorm = poseStack.last().normal();

        // VertexConsumer uses quads in entity render types if Quads mode, OR convert triangles by repeating 3rd vertex as 4th (degenerate quad = exact single triangle!)
        // Wait: DefaultVertexFormat.NEW_ENTITY with RenderType.entityCutoutNoCull uses VertexFormat.Mode.QUADS!
        // Emitting (v0, v1, v2, v2) draws exact triangles without tearing or missing faces!
        for (int t = 0; t < this.triCount; t++) {
            int i0 = this.indices[t * 3];
            int i1 = this.indices[t * 3 + 1];
            int i2 = this.indices[t * 3 + 2];
            emitVert(vc, viewPose, viewNorm, i0, packedLight, r, g, b, a);
            emitVert(vc, viewPose, viewNorm, i1, packedLight, r, g, b, a);
            emitVert(vc, viewPose, viewNorm, i2, packedLight, r, g, b, a);
            emitVert(vc, viewPose, viewNorm, i2, packedLight, r, g, b, a);
        }
    }

    private void emitVert(VertexConsumer vc, Matrix4f viewPose, Matrix3f viewNorm, int vi,
                          int packedLight, int r, int g, int b, int a) {
        vc.vertex(viewPose, this.skinnedPos[vi * 3], this.skinnedPos[vi * 3 + 1], this.skinnedPos[vi * 3 + 2])
                .color(r, g, b, a)
                .uv(this.uvs[vi * 2], this.uvs[vi * 2 + 1])
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(packedLight)
                .normal(viewNorm, this.skinnedNorm[vi * 3], this.skinnedNorm[vi * 3 + 1], this.skinnedNorm[vi * 3 + 2])
                .endVertex();
    }
}
