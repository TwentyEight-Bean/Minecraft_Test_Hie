package com.hiefruit.client.render;

import com.hiefruit.entity.HieProjectileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class HieProjectileRenderer extends EntityRenderer<HieProjectileEntity> {
    public HieProjectileRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public void render(HieProjectileEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float time = e.getAgeTicks() + pt;
        float prog = Mth.clamp(time / Math.max(1.0F, e.getMaxLife()), 0.0F, 1.0F);
        int ptType = e.getProjType();

        ps.pushPose();
        if (ptType == HieProjectileEntity.TYPE_ICE_BALL) {
            HieProceduralMeshes.renderIceBallSupernova(ps, buffers, e.getProjScale(), prog, time);
        } else {
            Vec3 vel = e.getDeltaMovement();
            if (vel.lengthSqr() > 1e-5) HieProceduralMeshes.orientPoseAlong(ps, vel);
            if (ptType == HieProjectileEntity.TYPE_PARTISAN) {
                HieProceduralMeshes.renderIcePartisanSpear(ps, buffers, e.getProjScale(), false);
            } else if (ptType == HieProjectileEntity.TYPE_HEAVY_LANCE) {
                HieProceduralMeshes.renderIcePartisanSpear(ps, buffers, e.getProjScale(), true);
            } else {
                HieProceduralMeshes.renderColossalPheasantBird(ps, buffers, e.getProjScale(), time);
            }
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(HieProjectileEntity e) { return HieProceduralMeshes.TEX_ICE_CRYSTAL; }
}
