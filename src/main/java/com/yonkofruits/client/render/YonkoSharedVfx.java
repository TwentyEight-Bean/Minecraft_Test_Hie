package com.yonkofruits.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Thu vien primitive VFX tai su dung chung cho Magu · Gura · Hie (giam lap code & dong bo chat luong!).
 */
public final class YonkoSharedVfx {
    private YonkoSharedVfx() {}

    public static float[] flipbookUV(int frameIdx, int cols, int rows, float sheetW, float sheetH) {
        int col = frameIdx % cols;
        int row = frameIdx / cols;
        float iu = 0.5F / sheetW;
        float iv = 0.5F / sheetH;
        return new float[]{
                (col / (float) cols) + iu,
                ((col + 1) / (float) cols) - iu,
                (row / (float) rows) + iv,
                ((row + 1) / (float) rows) - iv
        };
    }

    public static void emitDoubleQuad(VertexConsumer vc, Matrix4f m, Matrix3f nMat,
                                      float x0, float y0, float z0, float x1, float y1, float z1,
                                      float x2, float y2, float z2, float x3, float y3, float z3,
                                      float u0, float v0, float u1, float v1,
                                      float r, float g, float b, float a) {
        int l = LightTexture.FULL_BRIGHT;
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, 1, 0).endVertex();

        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(u1, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, x0, y0, z0).color(r, g, b, a).uv(u0, v0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(u0, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(u1, v1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(l).normal(nMat, 0, -1, 0).endVertex();
    }

    public static void emitCenteredQuad(VertexConsumer vc, PoseStack ps, float r,
                                        float cr, float cg, float cb, float a) {
        emitDoubleQuad(vc, ps.last().pose(), ps.last().normal(),
                -r, -r, 0, r, -r, 0, r, r, 0, -r, r, 0,
                0, 0, 1, 1, cr, cg, cb, a);
    }
}
