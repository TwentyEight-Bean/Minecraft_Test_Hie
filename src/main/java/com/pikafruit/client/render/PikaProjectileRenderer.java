package com.pikafruit.client.render;

import com.pikafruit.entity.PikaProjectileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class PikaProjectileRenderer extends EntityRenderer<PikaProjectileEntity> {
    public PikaProjectileRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(PikaProjectileEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buffers, int light) {
        Vec3 dir = e.getDir().normalize();
        float sc = e.getScale();
        Vec3 tail = dir.scale(-2.6 * sc);
        Vec3 tip  = dir.scale(2.2 * sc);
        PikaProceduralMeshes.renderLayeredBeam(ps, buffers, tail, tip, 0.24F * sc, 0.25F, e.tickCount + pt, 16.0);
    }

    @Override
    public ResourceLocation getTextureLocation(PikaProjectileEntity e) {
        return PikaProceduralMeshes.TEX_BEAM_BODY;
    }
}
