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

public class HieProjectileEntity extends Entity {
    public static final int TYPE_PARTISAN = 0;     // Thuong bang [Z]
    public static final int TYPE_PHEASANT = 1;     // Tri Bang 3D khong lo 3.8F [X]
    public static final int TYPE_GLACIAL_METEOR = 2; // Thien Thach Bang Khong Lo nem xuong tu [V]!
    public static final int TYPE_HEAVY_LANCE = 3;  // Dai Thuong Bang Ket Lieu o cuoi loat [Z] Overcharge!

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

        if (pType == TYPE_GLACIAL_METEOR) {
            // Thien thach bang khong lo bay nhanh xuong muc tieu kem bao tuyet & manh bang!
            float sc = getProjScale();
            sl.sendParticles(ParticleTypes.SNOWFLAKE, next.x, next.y, next.z, 26, sc * 0.65, sc * 0.65, sc * 0.65, 0.08);
            sl.sendParticles(ParticleTypes.CLOUD, next.x, next.y, next.z, 10, sc * 0.5, sc * 0.5, sc * 0.5, 0.06);
            if (ageTicks % 4 == 0) {
                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, next.x, next.y, next.z, sc * 1.4F, 14), sl, next, 160.0);
            }
            // Va cham truc tiep voi block ran, muc tieu hoac het gio -> NO THIEN THACH BANG!
            BlockState hitStM = sl.getBlockState(BlockPos.containing(next.x, next.y - sc * 0.45, next.z));
            boolean hitMob = !sl.getEntitiesOfClass(LivingEntity.class, new AABB(next, next).inflate(sc * 0.85),
                    en -> en.isAlive() && (owner == null || HieSkillManager.isEnemyTarget(owner, en))).isEmpty();
            if (hitStM.blocksMotion() || hitMob || ageTicks >= getMaxLife()) {
                explodeGlacialMeteor(sl, owner, next, sc);
                this.discard();
            }
            return;
        }

        if (pType == TYPE_PARTISAN || pType == TYPE_HEAVY_LANCE) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, next.x, next.y, next.z, pType == TYPE_HEAVY_LANCE ? 7 : 3, 0.25, 0.25, 0.25, 0.02);
        } else if (pType == TYPE_PHEASANT) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, next.x, next.y, next.z, 22, 2.6, 1.2, 2.6, 0.08);
            sl.sendParticles(ParticleTypes.CLOUD, next.x, next.y - 0.6, next.z, 10, 2.2, 0.6, 2.2, 0.06);
            if (ageTicks % 3 == 0) {
                BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(next.x, next.y + 4.0, next.z));
                if (Math.abs(next.y - g.getY()) < 11) {
                    Vec3 gp = new Vec3(next.x, g.getY() + 1.0, next.z);
                    GlacialTerrainFreezer.freezeArea(sl, gp, 5.2, false);
                    // Moc cac cum gai bang dọc theo duong bay cua Tri Bang!
                    if (ageTicks % 6 == 0) {
                        HieSpireEntity.spawn(sl, gp.add((sl.random.nextDouble() - 0.5) * 3.5, -0.3, (sl.random.nextDouble() - 0.5) * 3.5),
                                4.5F + sl.random.nextFloat() * 3.0F, 1.0F, sl.random.nextFloat() * 360F, 22F, 44);
                    }
                }
                HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, next.x, next.y, next.z, 5.2F, 16), sl, next, 144.0);
            }
        }

        double hitRad = (pType == TYPE_PHEASANT) ? 4.8 : (pType == TYPE_HEAVY_LANCE ? 1.85 : 1.15);
        AABB box = new AABB(next, next).inflate(hitRad);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, box,
                en -> en.isAlive() && !en.getUUID().equals(ownerUuid) && !pierced.contains(en.getUUID()))) {
            if (owner != null && !HieSkillManager.isEnemyTarget(owner, e)) continue;
            pierced.add(e.getUUID());
            if (owner != null) {
                HieSkillManager.hitWithShatterCheck(sl, owner, e, damage, pType != TYPE_PARTISAN);
                HieSkillManager.addAbsoluteZero(owner, pType == TYPE_PHEASANT ? 10.0F : (pType == TYPE_HEAVY_LANCE ? 4.5F : 1.8F));
                if (pType == TYPE_HEAVY_LANCE && e.isAlive()) {
                    HiePrisonEntity.encase(sl, owner, e, 50);
                }
            } else {
                e.hurt(sl.damageSources().freeze(), damage);
            }
            e.setTicksFrozen(Math.max(e.getTicksFrozen(), 160));
            Vec3 push = vel.lengthSqr() > 1e-4 ? vel.normalize() : new Vec3(0, 0, 1);
            e.setDeltaMovement(push.scale(pType == TYPE_PHEASANT ? 2.0 : (pType == TYPE_HEAVY_LANCE ? 1.2 : 0.65)).add(0, 0.35, 0));
            e.hurtMarked = true;

            if (pType == TYPE_PARTISAN) {
                shatterPartisan(sl, next, false);
                this.discard();
                return;
            } else if (pType == TYPE_HEAVY_LANCE) {
                shatterPartisan(sl, next, true);
                this.discard();
                return;
            }
        }

        BlockState hitSt = sl.getBlockState(BlockPos.containing(next.x, next.y, next.z));
        if (hitSt.blocksMotion() || ageTicks >= getMaxLife()) {
            if (pType == TYPE_PARTISAN || pType == TYPE_HEAVY_LANCE) {
                shatterPartisan(sl, next, pType == TYPE_HEAVY_LANCE);
            } else {
                explodePheasant(sl, owner, next);
            }
            this.discard();
        }
    }

    private void shatterPartisan(ServerLevel sl, Vec3 pos, boolean heavy) {
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, pos.x, pos.y, pos.z, heavy ? 4.5F : 2.5F, heavy ? 20 : 14), sl, pos, 96.0);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, heavy ? 2.0F : 1.3F, heavy ? 0.68F : 1.15F);
        int shards = heavy ? 10 : 4;
        for (int i = 0; i < shards; i++) {
            double a = (Math.PI * 2.0 * i) / shards + sl.random.nextDouble() * 0.5;
            HieIceDebrisEntity.spawn(sl, pos, new Vec3(Math.cos(a) * (heavy ? 0.48 : 0.32), heavy ? 0.52 : 0.36, Math.sin(a) * (heavy ? 0.48 : 0.32)), heavy ? 0.62F : 0.42F, 30);
        }
        if (heavy) {
            BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 2.0, pos.z));
            Vec3 ground = new Vec3(pos.x, g.getY() + 1.0, pos.z);
            GlacialTerrainFreezer.freezeArea(sl, ground, 4.5, false);
            for (int k = 0; k < 3; k++) {
                double a = (Math.PI * 2.0 * k) / 3.0 + sl.random.nextDouble() * 0.4;
                HieSpireEntity.spawn(sl, ground.add(Math.cos(a) * 1.8, -0.3, Math.sin(a) * 1.8), 4.6F + sl.random.nextFloat() * 2.0F, 0.95F, (float) Math.toDegrees(a), 24F, 48);
            }
            HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_SHATTER_BURST, pos.x, pos.y, pos.z, 5.2F, 18), sl, pos, 96.0);
        }
    }

    private void explodePheasant(ServerLevel sl, ServerPlayer owner, Vec3 pos) {
        BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 3.0, pos.z));
        Vec3 ground = new Vec3(pos.x, g.getY() + 1.0, pos.z);
        GlacialTerrainFreezer.freezeArea(sl, ground, 12.0, false);

        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_SHATTER_BURST, pos.x, pos.y, pos.z, 12.0F, 28), sl, pos, 160.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GLACIER_PILLAR, ground.x, ground.y, ground.z, 5.5F, 24), sl, ground, 144.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, ground.x, ground.y + 0.08, ground.z, 13.5F, 26, this.getYRot()), sl, ground, 144.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, pos.x, pos.y + 0.8, pos.z, 10.5F, 30), sl, pos, 144.0);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.0F, 0.48F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.56F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.4F, 0.54F);

        for (int i = 0; i < 9; i++) {
            double a = (Math.PI * 2.0 * i) / 9.0 + sl.random.nextDouble() * 0.30;
            double rad = 3.2 + (i % 2) * 3.4;
            HieSpireEntity.spawn(sl, ground.add(Math.cos(a) * rad, -0.3, Math.sin(a) * rad),
                    6.8F + sl.random.nextFloat() * 4.2F, 1.35F, (float) Math.toDegrees(a), 18.0F + sl.random.nextFloat() * 18.0F, 76);
        }

        AABB aoe = new AABB(pos, pos).inflate(11.5);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                en -> en.isAlive() && (owner == null || HieSkillManager.isEnemyTarget(owner, en)))) {
            if (owner != null) HieSkillManager.hitWithShatterCheck(sl, owner, e, 20.0F, true);
            else e.hurt(sl.damageSources().freeze(), 20.0F);
            e.setTicksFrozen(220);
        }
    }

    private void explodeGlacialMeteor(ServerLevel sl, ServerPlayer owner, Vec3 pos, float meteorScale) {
        BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 2.0, pos.z));
        Vec3 ground = new Vec3(pos.x, g.getY() + 1.0, pos.z);
        double rad = 9.0 + meteorScale * 1.35;
        GlacialTerrainFreezer.freezeArea(sl, ground, rad, false);

        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_SHATTER_BURST, pos.x, pos.y, pos.z, 13.5F, 28), sl, pos, 160.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GLACIER_PILLAR, ground.x, ground.y, ground.z, 6.2F, 26), sl, ground, 160.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_GROUND_CRESCENT, ground.x, ground.y + 0.08, ground.z, 14.0F, 28, 0.0F), sl, ground, 144.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, pos.x, pos.y + 1.0, pos.z, 11.5F, 34), sl, pos, 160.0);
        HieNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, pos.x, pos.y, pos.z, 2.5F, 18), sl, pos, 112.0);

        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.0F, 0.44F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.46F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.0F, 0.56F);

        for (int i = 0; i < 12; i++) {
            double a = (Math.PI * 2.0 * i) / 12.0 + sl.random.nextDouble() * 0.25;
            double r = 3.8 + (i % 2) * 3.2;
            HieSpireEntity.spawn(sl, ground.add(Math.cos(a) * r, -0.4, Math.sin(a) * r),
                    7.5F + sl.random.nextFloat() * 4.8F, 1.45F, (float) Math.toDegrees(a), 20.0F + sl.random.nextFloat() * 20.0F, 84);
            HieIceDebrisEntity.spawn(sl, pos, new Vec3(Math.cos(a) * 0.72, 0.72 + sl.random.nextDouble() * 0.45, Math.sin(a) * 0.72), 0.80F, 48);
        }

        AABB aoe = new AABB(pos, pos).inflate(rad + 1.5);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                en -> en.isAlive() && (owner == null || HieSkillManager.isEnemyTarget(owner, en)))) {
            if (owner != null) HieSkillManager.hitWithShatterCheck(sl, owner, e, damage, true);
            else e.hurt(sl.damageSources().freeze(), 28.0F);
            Vec3 out = e.position().subtract(pos);
            if (out.lengthSqr() < 0.05) out = new Vec3(0.4, 0, 0.4);
            e.setDeltaMovement(out.normalize().scale(1.85).add(0, 1.30, 0));
            e.hurtMarked = true;
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(5.0, getProjScale() * 3.5 + 3.0);
        return new AABB(getX() - r, getY() - r, getZ() - r, getX() + r, getY() + r, getZ() + r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distSqr) { return distSqr < 48400.0; }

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
