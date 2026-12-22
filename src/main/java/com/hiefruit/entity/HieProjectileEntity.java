package com.hiefruit.entity;

import com.hiefruit.network.HieEffectS2C;
import com.hiefruit.network.HieNetwork;
import com.hiefruit.registry.HieEntities;
import com.hiefruit.skill.GlacialTerrainFreezer;
import com.hiefruit.skill.HieSkillManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Thuc the Dan / Khoi Bang 3D cho 3 chieu bieu tuong cua Aokiji:
 *  - TYPE_PARTISAN (0): Thuong Bang 3D ([Z] Ice Partisan)
 *  - TYPE_PHEASANT (1): Tri Bang 3D Khong Lo ([X] Pheasant Beak — canh goc canh, duoi dai, dong bang duong bay!)
 *  - TYPE_ICE_BALL (2): Cau Bang Da Dien ([V] Ice Ball — giam dong bang 1.5s, tieng ran tang cao do -> NO GAI TU PHIA!)
 */
public class HieProjectileEntity extends Entity {
    public static final int TYPE_PARTISAN = 0;
    public static final int TYPE_PHEASANT = 1;
    public static final int TYPE_ICE_BALL = 2;

    private static final EntityDataAccessor<Integer> P_TYPE =
            SynchedEntityData.defineId(HieProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SCALE =
            SynchedEntityData.defineId(HieProjectileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(HieProjectileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SYNC_AGE =
            SynchedEntityData.defineId(HieProjectileEntity.class, EntityDataSerializers.INT);

    private UUID ownerUuid;
    private float damage = 12.0F;
    private int ageTicks = 0;
    private final Set<UUID> pierced = new HashSet<>();

    public HieProjectileEntity(EntityType<? extends HieProjectileEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public static HieProjectileEntity launch(ServerLevel sl, ServerPlayer owner, int pType, Vec3 start, Vec3 dir,
                                             double speed, float scale, float damage, int maxLife) {
        HieProjectileEntity e = new HieProjectileEntity(HieEntities.HIE_PROJECTILE.get(), sl);
        e.ownerUuid = owner != null ? owner.getUUID() : null;
        e.damage = damage;
        e.setPos(start.x, start.y, start.z);
        Vec3 n = dir.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : dir.normalize();
        e.setDeltaMovement(n.scale(speed));
        e.setProjType(pType);
        e.setProjScale(scale);
        e.setMaxLife(maxLife);
        e.setSyncAge(0);
        sl.addFreshEntity(e);
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(P_TYPE, TYPE_PARTISAN);
        this.entityData.define(SCALE, 1.0F);
        this.entityData.define(MAX_LIFE, 40);
        this.entityData.define(SYNC_AGE, 0);
    }

    public int getProjType() { return entityData.get(P_TYPE); }
    public void setProjType(int t) { entityData.set(P_TYPE, t); }
    public float getProjScale() { return entityData.get(SCALE); }
    public void setProjScale(float s) { entityData.set(SCALE, s); }
    public int getMaxLife() { return entityData.get(MAX_LIFE); }
    public void setMaxLife(int m) { entityData.set(MAX_LIFE, m); }
    public int getSyncAge() { return entityData.get(SYNC_AGE); }
    public void setSyncAge(int a) { entityData.set(SYNC_AGE, a); }
    public int getAgeTicks() { return this.level().isClientSide ? getSyncAge() : ageTicks; }

    @Override
    public void tick() {
        super.tick();
        ageTicks++;
        int pType = getProjType();
        Vec3 vel = this.getDeltaMovement();
        Vec3 next = this.position().add(vel);
        this.setPos(next.x, next.y, next.z);

        if (!(this.level() instanceof ServerLevel sl)) return;
        setSyncAge(ageTicks);

        ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;

        if (pType == TYPE_ICE_BALL) {
            // Cau bang dung yen o muc tieu, ran nut dan trong 1.5s (30 ticks) -> NO GAI TU PHIA!
            float prog = ageTicks / (float) Math.max(1, getMaxLife());
            if (ageTicks % 6 == 0) {
                sl.playSound(null, next.x, next.y, next.z, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.4F, 0.60F + prog * 0.70F);
                sl.playSound(null, next.x, next.y, next.z, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.3F, 0.65F + prog * 0.60F);
                sl.sendParticles(ParticleTypes.SNOWFLAKE, next.x, next.y, next.z, 12, 2.2, 2.2, 2.2, 0.04);
            }
            if (ageTicks >= getMaxLife()) {
                explodeIceBall(sl, owner, next);
                this.discard();
            }
            return;
        }

        // Partisan & Pheasant Beak flight trails
        if (pType == TYPE_PARTISAN) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, next.x, next.y, next.z, 3, 0.15, 0.15, 0.15, 0.02);
        } else if (pType == TYPE_PHEASANT) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, next.x, next.y, next.z, 14, 1.5, 0.8, 1.5, 0.06);
            sl.sendParticles(ParticleTypes.CLOUD, next.x, next.y - 0.5, next.z, 6, 1.3, 0.4, 1.3, 0.05);
            if (ageTicks % 3 == 0) {
                BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(next.x, next.y + 3.0, next.z));
                if (Math.abs(next.y - g.getY()) < 9) {
                    GlacialTerrainFreezer.freezeArea(sl, new Vec3(next.x, g.getY() + 1.0, next.z), 3.6, false);
                }
                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, next.x, next.y, next.z, 3.2F, 14), sl, next, 112.0);
            }
        }

        // Hit entities
        double hitRad = (pType == TYPE_PHEASANT) ? 3.2 : 1.05;
        AABB box = new AABB(next, next).inflate(hitRad);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                en -> en.isAlive() && !en.getUUID().equals(ownerUuid) && !pierced.contains(en.getUUID()))) {
            if (owner != null && !HieSkillManager.isEnemyTarget(owner, e)) continue;
            pierced.add(e.getUUID());
            if (owner != null) {
                HieSkillManager.hitWithShatterCheck(sl, owner, e, damage, pType == TYPE_PHEASANT);
            } else {
                e.hurt(sl.damageSources().freeze(), damage);
            }
            e.setTicksFrozen(Math.max(e.getTicksFrozen(), 140));
            Vec3 push = vel.lengthSqr() > 1e-4 ? vel.normalize() : new Vec3(0, 0, 1);
            e.setDeltaMovement(push.scale(pType == TYPE_PHEASANT ? 1.55 : 0.72).add(0, 0.35, 0));
            e.hurtMarked = true;

            if (pType == TYPE_PARTISAN) {
                shatterPartisan(sl, next);
                this.discard();
                return;
            }
        }

        // Hit solid block
        BlockState hitSt = sl.getBlockState(BlockPos.containing(next.x, next.y, next.z));
        if (hitSt.blocksMotion() || ageTicks >= getMaxLife()) {
            if (pType == TYPE_PARTISAN) {
                shatterPartisan(sl, next);
            } else {
                explodePheasant(sl, owner, next);
            }
            this.discard();
        }
    }

    private void shatterPartisan(ServerLevel sl, Vec3 pos) {
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, pos.x, pos.y, pos.z, 2.2F, 14), sl, pos, 72.0);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.3F, 1.15F);
        for (int i = 0; i < 4; i++) {
            double a = (Math.PI * 2.0 * i) / 4.0 + sl.random.nextDouble() * 0.5;
            HieIceDebrisEntity.spawn(sl, pos, new Vec3(Math.cos(a) * 0.32, 0.36, Math.sin(a) * 0.32), 0.42F, 26);
        }
    }

    private void explodePheasant(ServerLevel sl, ServerPlayer owner, Vec3 pos) {
        BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 3.0, pos.z));
        Vec3 ground = new Vec3(pos.x, g.getY() + 1.0, pos.z);
        GlacialTerrainFreezer.freezeArea(sl, ground, 7.5, false);

        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_SHATTER_BURST, pos.x, pos.y, pos.z, 7.5F, 24), sl, pos, 128.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, ground.x, ground.y + 0.08, ground.z, 8.5F, 22, this.getYRot()), sl, ground, 112.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, pos.x, pos.y + 0.6, pos.z, 7.0F, 28), sl, pos, 128.0);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.6F, 0.54F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 0.62F);

        for (int i = 0; i < 5; i++) {
            double a = (Math.PI * 2.0 * i) / 5.0 + sl.random.nextDouble() * 0.35;
            Vec3 sp = ground.add(Math.cos(a) * 3.4, -0.3, Math.sin(a) * 3.4);
            HieSpireEntity.spawn(sl, sp, 5.2F + sl.random.nextFloat() * 3.2F, 1.05F, (float) Math.toDegrees(a), 18.0F + sl.random.nextFloat() * 16.0F, 64);
        }

        AABB aoe = new AABB(pos, pos).inflate(7.5);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                en -> en.isAlive() && (owner == null || HieSkillManager.isEnemyTarget(owner, en)))) {
            if (owner != null) HieSkillManager.hitWithShatterCheck(sl, owner, e, 14.0F, true);
            else e.hurt(sl.damageSources().freeze(), 14.0F);
            e.setTicksFrozen(200);
        }
    }

    private void explodeIceBall(ServerLevel sl, ServerPlayer owner, Vec3 pos) {
        BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 2.0, pos.z));
        Vec3 ground = new Vec3(pos.x, g.getY() + 1.0, pos.z);
        GlacialTerrainFreezer.freezeArea(sl, ground, 9.0, false);

        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_SHATTER_BURST, pos.x, pos.y, pos.z, 9.5F, 26), sl, pos, 144.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, ground.x, ground.y + 0.08, ground.z, 10.5F, 26, 0.0F), sl, ground, 128.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, pos.x, pos.y + 0.8, pos.z, 8.5F, 30), sl, pos, 144.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, pos.x, pos.y, pos.z, 2.1F, 16), sl, pos, 96.0);

        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 2.8F, 0.48F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 2.8F, 0.50F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.6F, 0.62F);

        for (int i = 0; i < 8; i++) {
            double a = (Math.PI * 2.0 * i) / 8.0 + sl.random.nextDouble() * 0.25;
            double r = 3.2 + sl.random.nextDouble() * 2.4;
            HieSpireEntity.spawn(sl, ground.add(Math.cos(a) * r, -0.4, Math.sin(a) * r),
                    6.0F + sl.random.nextFloat() * 3.8F, 1.15F, (float) Math.toDegrees(a), 20.0F + sl.random.nextFloat() * 18.0F, 72);
            HieIceDebrisEntity.spawn(sl, pos, new Vec3(Math.cos(a) * 0.62, 0.65 + sl.random.nextDouble() * 0.4, Math.sin(a) * 0.62), 0.72F, 44);
        }

        AABB aoe = new AABB(pos, pos).inflate(9.5);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                en -> en.isAlive() && (owner == null || HieSkillManager.isEnemyTarget(owner, en)))) {
            if (owner != null) HieSkillManager.hitWithShatterCheck(sl, owner, e, 24.0F, true);
            else e.hurt(sl.damageSources().freeze(), 24.0F);
            Vec3 out = e.position().subtract(pos);
            if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
            e.setDeltaMovement(out.normalize().scale(1.65).add(0, 1.15, 0));
            e.hurtMarked = true;
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(3.5, getProjScale() * 3.0 + 2.0);
        return new AABB(getX() - r, getY() - r, getZ() - r, getX() + r, getY() + r, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) { return distSqr < 40000.0; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) ownerUuid = tag.getUUID("Owner");
        damage = tag.getFloat("Dmg"); ageTicks = tag.getInt("Age"); setSyncAge(ageTicks);
        setProjType(tag.getInt("PT")); setProjScale(tag.getFloat("Sc")); setMaxLife(tag.getInt("ML"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) tag.putUUID("Owner", ownerUuid);
        tag.putFloat("Dmg", damage); tag.putInt("Age", ageTicks);
        tag.putInt("PT", getProjType()); tag.putFloat("Sc", getProjScale()); tag.putInt("ML", getMaxLife());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
