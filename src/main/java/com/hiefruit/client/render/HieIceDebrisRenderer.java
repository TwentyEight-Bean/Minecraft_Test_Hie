package com.hiefruit.client.render;

import com.hiefruit.entity.HieIceDebrisEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class HieIceDebrisRenderer extends EntityRenderer<HieIceDebrisEntity> {
    public HieIceDebrisRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public void render(HieIceDebrisEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float time = e.getAgeTicks() + pt;
        int sd = e.getShardSeed();

        if (e.isTerrainBlock()) {
            // Render khoi Block dia hinh / bang THAT bay xoay lon nhao len troi (giong trai Mochi!)
            float prog = Mth.clamp(time / Math.max(1.0F, e.getMaxLife()), 0.0F, 1.0F);
            float shrink = prog > 0.78F ? Mth.clamp((1.0F - prog) / 0.22F, 0.05F, 1.0F) : 1.0F;
            float sc = e.getShardScale() * shrink;

            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(time * (14.0F + (sd % 10)) + (sd % 360)));
            ps.mulPose(Axis.XP.rotationDegrees(time * (12.0F + ((sd / 5) % 10)) + ((sd / 7) % 360)));
            ps.mulPose(Axis.ZP.rotationDegrees(time * 9.0F));
            ps.scale(sc, sc, sc);
            ps.translate(-0.5, -0.5, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                    e.getRenderedBlockState(), ps, buffers, light, OverlayTexture.NO_OVERLAY);
            ps.popPose();
            return;
        }

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(time * 22.0F + (sd % 360)));
        ps.mulPose(Axis.XP.rotationDegrees(time * 18.0F + ((sd / 7) % 360)));
        HieProceduralMeshes.renderGlacierSpireCluster(ps, buffers, e.getShardScale() * 2.2F, e.getShardScale() * 0.52F, 0, 0, sd, 0.5F);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(HieIceDebrisEntity e) {
        return e.isTerrainBlock() ? TextureAtlas.LOCATION_BLOCKS : HieProceduralMeshes.TEX_ICE_CRYSTAL;
    }
}
