package com.hiefruit.client.render;

import com.hiefruit.entity.HiePrisonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class HiePrisonRenderer extends EntityRenderer<HiePrisonEntity> {
    public HiePrisonRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public void render(HiePrisonEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float time = e.getAgeTicks() + pt;
        float prog = Mth.clamp(time / Math.max(1.0F, e.getMaxLife()), 0.0F, 1.0F);
        ps.pushPose();
        HieProceduralMeshes.renderConvergingGlacierTomb(ps, buffers, e.getPrisonWidth(), e.getPrisonHeight(), e.getPrisonSeed(), prog, time);
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(HiePrisonEntity e) { return HieProceduralMeshes.TEX_ICE_CRYSTAL; }
}
