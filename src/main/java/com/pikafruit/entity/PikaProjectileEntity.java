package com.pikafruit.entity;

import com.magufruit.network.MaguNetwork;
import com.magufruit.skill.MaguSkillManager;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.combat.PhotonDamageResolver;
import com.pikafruit.network.PikaEffectS2C;
import com.pikafruit.registry.PikaEntities;
import com.pikafruit.skill.PikaAudio;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Thuc the Thuong Anh Sang (Ama no Murakumo Chuot Phai) — nhe, toc do cao, xuyen muc tieu co kiem soat castId!
 */
public class PikaProjectileEntity extends Entity {
    private static final EntityDataAccessor<Float> SCALE = SynchedEntityData.defineId(PikaProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_X = SynchedEntityData.defineId(PikaProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Y = SynchedEntityData.defineId(PikaProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DIR_Z = SynchedEntityData.defineId(PikaProjectileEntity.class, EntityDataSerializers.FLOAT);

    private UUID ownerUuid;
    private int castId;
    private float damage = 14.0F;
    private int maxLife = 26;
    private int ageTicks = 0;
    private int maxPierce = 4;
    private final Set<UUID> pierced = new HashSet<>();

    public PikaProjectileEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static PikaProjectileEntity launch(ServerLevel sl, ServerPlayer owner, Vec3 origin, Vec3 dir,
                                              double speed, float scale, float damage, int maxLife, int castId) {
        PikaProjectileEntity e = new PikaProjectileEntity(PikaEntities.PIKA_PROJECTILE.get(), sl);
        Vec3 n = dir.normalize();
        e.setPos(origin.x, origin.y, origin.z);
        e.setDeltaMovement(n.scale(speed));
        e.ownerUuid = owner.getUUID();
        e.castId = castId;
        e.damage = damage;
        e.maxLife = maxLife;
        e.entityData.set(SCALE, scale);
        e.entityData.set(DIR_X, (float) n.x);
        e.entityData.set(DIR_Y, (float) n.y);
        e.entityData.set(DIR_Z, (float) n.z);
        sl.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(SCALE, 1.0F);
        this.entityData.define(DIR_X, 0.0F);
        this.entityData.define(DIR_Y, 0.0F);
        this.entityData.define(DIR_Z, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        Vec3 cur = this.position();
        Vec3 vel = this.getDeltaMovement();
        Vec3 next = cur.add(vel);

        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;
            BlockHitResult bhr = sl.clip(new ClipContext(cur, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            boolean hitBlock = bhr.getType() == HitResult.Type.BLOCK;
            Vec3 endPt = hitBlock ? bhr.getLocation() : next;

            AABB box = new AABB(cur, endPt).inflate(0.95);
            for (LivingEntity target : sl.getEntitiesOfClass(LivingEntity.class, box,
                    en -> en.isAlive() && !pierced.contains(en.getUUID())
                            && (owner != null ? MaguSkillManager.isEnemyTarget(owner, en) : !en.getUUID().equals(ownerUuid)))) {
                pierced.add(target.getUUID());
                if (owner != null) {
                    var opt = owner.getCapability(PikaDataProvider.PIKA_DATA).resolve();
                    PhotonDamageResolver.applyCappedSkillDamage(sl, owner, opt.orElse(null), target, castId,
                            damage, damage * 1.15F, 1, true, true);
                } else {
                    target.hurt(sl.damageSources().magic(), damage);
                }
                Vec3 hitP = target.position().add(0, target.getBbHeight() * 0.5, 0);
                MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE, hitP.x, hitP.y, hitP.z, 3.0F, 10), sl, hitP, 64.0);
                if (pierced.size() >= maxPierce) {
                    explodeAndDiscard(sl, hitP);
                    return;
                }
            }

            if (ageTicks % 2 == 0) {
                sl.sendParticles(ParticleTypes.END_ROD, cur.x, cur.y, cur.z, 2, 0.12, 0.12, 0.12, 0.02);
            }

            if (hitBlock || ageTicks >= maxLife) {
                explodeAndDiscard(sl, endPt);
                return;
            }
        }
        this.setPos(next.x, next.y, next.z);
    }

    private void explodeAndDiscard(ServerLevel sl, Vec3 pos) {
        MaguNetwork.sendNear(new PikaEffectS2C(PikaEffectS2C.FX_SHOCKWAVE, pos.x, pos.y, pos.z, 4.2F, 12), sl, pos, 80.0);
        PikaAudio.playLaserImpact(sl, pos, 2);
        sl.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 12, 0.4, 0.4, 0.4, 0.10);
        this.discard();
    }

    public float getScale() { return this.entityData.get(SCALE); }
    public Vec3 getDir() { return new Vec3(this.entityData.get(DIR_X), this.entityData.get(DIR_Y), this.entityData.get(DIR_Z)); }

    @Override protected void readAdditionalSaveData(CompoundTag tag) { ageTicks = tag.getInt("Age"); maxLife = tag.getInt("MaxLife"); }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { tag.putInt("Age", ageTicks); tag.putInt("MaxLife", maxLife); }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
