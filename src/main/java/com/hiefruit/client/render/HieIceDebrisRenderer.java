package com.hiefruit.client.render;

import com.hiefruit.entity.HieIceDebrisEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class HieIceDebrisRenderer extends EntityRenderer<HieIceDebrisEntity> {
    public HieIceDebrisRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public void render(HieIceDebrisEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float time = e.getAgeTicks() + pt;
        int sd = e.getShardSeed();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(time * 22.0F + (sd % 360)));
        ps.mulPose(Axis.XP.rotationDegrees(time * 18.0F + ((sd / 7) % 360)));
        HieProceduralMeshes.renderGlacierSpireCluster(ps, buffers, e.getShardScale() * 2.2F, e.getShardScale() * 0.52F, 0, 0, sd, 0.5F);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(HieIceDebrisEntity e) { return HieProceduralMeshes.TEX_ICE_CRYSTAL; }
}
