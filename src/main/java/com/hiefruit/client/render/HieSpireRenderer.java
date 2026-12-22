package com.hiefruit.client.render;

import com.hiefruit.entity.HieSpireEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class HieSpireRenderer extends EntityRenderer<HieSpireEntity> {
    public HieSpireRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public void render(HieSpireEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float prog = Mth.clamp((e.getAgeTicks() + pt) / Math.max(1.0F, e.getMaxLife()), 0.0F, 1.0F);
        ps.pushPose();
        HieProceduralMeshes.renderGlacierSpireCluster(ps, buffers, e.getSpireHeight(), e.getBaseRadius(), e.getTiltYaw(), e.getTiltPitch(), e.getClusterSeed(), prog);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(HieSpireEntity e) { return HieProceduralMeshes.TEX_ICE_CRYSTAL; }
}
