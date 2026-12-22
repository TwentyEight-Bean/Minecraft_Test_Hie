package com.hiefruit.client.render;

import com.hiefruit.entity.HieProjectileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class HieProjectileRenderer extends EntityRenderer<HieProjectileEntity> {
    public HieProjectileRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public void render(HieProjectileEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        float time = e.getAgeTicks() + pt;
        int ptType = e.getProjType();

        ps.pushPose();
        if (ptType == HieProjectileEntity.TYPE_GLACIAL_METEOR) {
            HieProceduralMeshes.renderGlacialMeteorSphere(ps, buffers, e.getProjScale(), time * 2.5F);
        } else {
            Vec3 vel = e.getDeltaMovement();
            if (vel.lengthSqr() > 1e-5) HieProceduralMeshes.orientPoseAlong(ps, vel);
            if (ptType == HieProjectileEntity.TYPE_PARTISAN) {
                HieProceduralMeshes.renderSleekIceLance(ps, buffers, e.getProjScale(), false, time);
            } else if (ptType == HieProjectileEntity.TYPE_HEAVY_LANCE) {
                HieProceduralMeshes.renderSleekIceLance(ps, buffers, e.getProjScale(), true, time);
            } else if (ptType == HieProjectileEntity.TYPE_FROST_WAVE) {
                HieProceduralMeshes.renderTravelingFrostWaveFront(ps, buffers, e.getProjScale(), time);
            } else {
                HieProceduralMeshes.renderMajesticIcePheasant(ps, buffers, e.getProjScale(), time);
            }
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(HieProjectileEntity e) { return HieProceduralMeshes.TEX_ICE_CRYSTAL; }
}
