package com.hiefruit.entity;

import com.hiefruit.network.HieEffectS2C;
import com.magufruit.network.MaguNetwork;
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
import net.minecraft.util.Mth;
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
    public static final int TYPE_PARTISAN = 0;       // Thuong bang [Z]
    public static final int TYPE_PHEASANT = 1;       // Tri Bang 3D [X]
    public static final int TYPE_GLACIAL_METEOR = 2; // Thien Thach Bang nem tu [V]
    public static final int TYPE_HEAVY_LANCE = 3;    // Dai Thuong ket lieu [Z]
    public static final int TYPE_FROST_WAVE = 4;     // Song Bang chay doc mat dat ve phia truoc cho [C] Ice Time Capsule!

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

        if (!(this.level() instanceof ServerLevel sl)) {
            this.setPos(next.x, next.y, next.z);
            return;
        }
        setSyncAge(ageTicks);
        ServerPlayer owner = ownerUuid != null ? sl.getServer().getPlayerList().getPlayer(ownerUuid) : null;

        // =====================================================================
        // [C] TRAVELING GROUND FROST WAVE (Chay dan ve phia truoc -> Cham muc tieu moi dung Dai Mo Bang!)
        // =====================================================================
        if (pType == TYPE_FROST_WAVE) {
            BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(next.x, next.y + 4.0, next.z));
            double ny = (Math.abs(g.getY() + 1.0 - next.y) <= 6.0) ? Mth.lerp(0.55, next.y, g.getY() + 1.0) : next.y;
            this.setPos(next.x, ny, next.z);
            Vec3 cur = new Vec3(next.x, ny, next.z);

            // Dong bang tung doan ngan ngay tai dau mui song chay qua!
            GlacialTerrainFreezer.freezeArea(sl, cur, 2.6, false);
            sl.sendParticles(ParticleTypes.SNOWFLAKE, cur.x, cur.y + 0.45, cur.z, 12, 1.3, 0.35, 1.3, 0.04);
            sl.sendParticles(ParticleTypes.CLOUD, cur.x, cur.y + 0.25, cur.z, 4, 0.9, 0.15, 0.9, 0.03);

            if (ageTicks % 3 == 0) {
                sl.playSound(null, cur.x, cur.y, cur.z, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.25F, 0.72F + ageTicks * 0.025F);
                sl.playSound(null, cur.x, cur.y, cur.z, SoundEvents.AMETHYST_CLUSTER_HIT, SoundSource.PLAYERS, 1.1F, 0.85F);
                Vec3 dir = vel.lengthSqr() > 1e-4 ? vel.normalize() : new Vec3(0, 0, 1);
                float yawDeg = (float) Math.toDegrees(Math.atan2(dir.x, dir.z));
                // Gai bang nho moc nghieng ra ngoai 2 ben mep song chay qua
                Vec3 side = new Vec3(-dir.z, 0, dir.x).normalize();
                for (int lr = -1; lr <= 1; lr += 2) {
                    Vec3 sp = cur.add(side.scale(lr * 1.9));
                    HieSpireEntity.spawn(sl, sp.add(0, -0.3, 0), 2.4F + sl.random.nextFloat() * 1.2F, 0.65F, yawDeg + lr * 40F, 34F, 26);
                }
            }

            // Quet muc tieu ngay truoc dau song -> DUNG DAI MO BANG CHUM TAM KHOA CUNG!
            AABB hitBox = new AABB(cur.x - 2.9, cur.y - 1.5, cur.z - 2.9, cur.x + 2.9, cur.y + 3.5, cur.z + 2.9);
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, hitBox,
                    en -> en.isAlive() && !en.getUUID().equals(ownerUuid) && !pierced.contains(en.getUUID()))) {
                if (owner != null && !HieSkillManager.isEnemyTarget(owner, e)) continue;
                pierced.add(e.getUUID());
                if (owner != null) {
                    HieSkillManager.applyHieDamage(sl, owner, e, damage, false, false);
                    HieSkillManager.addAbsoluteZero(owner, 8.0F);
                } else {
                    e.hurt(sl.damageSources().freeze(), damage);
                }
                HiePrisonEntity.encase(sl, owner, e, 95); // 4.75s trong Dai Mo Bang chong cheo!
                MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_LAYERED_EXPLOSION, e.getX(), e.getY() + 0.2, e.getZ(), 5.5F, 26), sl, e.position(), 112.0);
                // Dung lai khi da troi du 3 muc tieu!
                if (pierced.size() >= 3) {
                    this.discard();
                    return;
                }
            }

            if (ageTicks >= getMaxLife()) {
                // Neu het tam van chua trung ai -> Bung 1 vu no bang 6 lop nho & 3 gai bang o diem cuoi!
                if (pierced.isEmpty()) {
                    MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_LAYERED_EXPLOSION, cur.x, cur.y + 0.15, cur.z, 6.2F, 28), sl, cur, 112.0);
                    sl.playSound(null, cur.x, cur.y, cur.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.9F, 0.65F);
                }
                this.discard();
            }
            return;
        }

        // Default movement for flying projectiles
        this.setPos(next.x, next.y, next.z);

        // =====================================================================
        // [V] GLACIAL METEOR
        // =====================================================================
        if (pType == TYPE_GLACIAL_METEOR) {
            float sc = getProjScale();
            sl.sendParticles(ParticleTypes.SNOWFLAKE, next.x, next.y, next.z, 26, sc * 0.65, sc * 0.65, sc * 0.65, 0.08);
            sl.sendParticles(ParticleTypes.CLOUD, next.x, next.y, next.z, 8, sc * 0.5, sc * 0.5, sc * 0.5, 0.05);
            BlockState hitStM = sl.getBlockState(BlockPos.containing(next.x, next.y - sc * 0.45, next.z));
            boolean hitMob = !sl.getEntitiesOfClass(LivingEntity.class, new AABB(next, next).inflate(sc * 0.85),
                    en -> en.isAlive() && (owner == null || HieSkillManager.isEnemyTarget(owner, en))).isEmpty();
            if (hitStM.blocksMotion() || hitMob || ageTicks >= getMaxLife()) {
                explodeGlacialMeteor(sl, owner, next, sc);
                this.discard();
            }
            return;
        }

        // =====================================================================
        // [Z] PARTISAN / HEAVY LANCE & [X] PHEASANT BEAK
        // =====================================================================
        if (pType == TYPE_PARTISAN || pType == TYPE_HEAVY_LANCE) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, next.x, next.y, next.z, pType == TYPE_HEAVY_LANCE ? 7 : 3, 0.25, 0.25, 0.25, 0.02);
        } else if (pType == TYPE_PHEASANT) {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, next.x, next.y, next.z, 18, 2.2, 1.0, 2.2, 0.06);
            sl.sendParticles(ParticleTypes.CLOUD, next.x, next.y - 0.5, next.z, 6, 1.8, 0.5, 1.8, 0.04);
            if (ageTicks % 4 == 0) {
                BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(next.x, next.y + 4.0, next.z));
                if (Math.abs(next.y - g.getY()) < 11) {
                    GlacialTerrainFreezer.freezeArea(sl, new Vec3(next.x, g.getY() + 1.0, next.z), 4.6, false);
                }
            }
        }

        double hitRad = (pType == TYPE_PHEASANT) ? 4.4 : (pType == TYPE_HEAVY_LANCE ? 1.8 : 1.15);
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

            if (pType == TYPE_PARTISAN || pType == TYPE_HEAVY_LANCE) {
                shatterPartisan(sl, next, pType == TYPE_HEAVY_LANCE);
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
        if (heavy) {
            BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 2.0, pos.z));
            Vec3 ground = new Vec3(pos.x, g.getY() + 1.0, pos.z);
            GlacialTerrainFreezer.freezeArea(sl, ground, 4.5, false);
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_LAYERED_EXPLOSION, ground.x, ground.y + 0.15, ground.z, 6.0F, 28), sl, ground, 112.0);
        } else {
            MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_EROSION_CLOUD, pos.x, pos.y, pos.z, 2.2F, 14), sl, pos, 72.0);
        }
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, heavy ? 2.0F : 1.2F, heavy ? 0.68F : 1.15F);
        int shards = heavy ? 8 : 3;
        for (int i = 0; i < shards; i++) {
            double a = (Math.PI * 2.0 * i) / shards + sl.random.nextDouble() * 0.5;
            HieIceDebrisEntity.spawn(sl, pos, new Vec3(Math.cos(a) * (heavy ? 0.48 : 0.30), heavy ? 0.50 : 0.34, Math.sin(a) * (heavy ? 0.48 : 0.30)), heavy ? 0.58F : 0.38F, 28);
        }
    }

    /**
     * [X] PHEASANT BEAK — 6-Layer Stylized Explosion (KHONG con cylinder nhua!)
     */
    private void explodePheasant(ServerLevel sl, ServerPlayer owner, Vec3 pos) {
        BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 3.0, pos.z));
        Vec3 ground = new Vec3(pos.x, g.getY() + 1.0, pos.z);
        GlacialTerrainFreezer.freezeArea(sl, ground, 11.5, false);

        // 1 Goi FX_LAYERED_EXPLOSION tron ven 6 lop tach thoi gian (Core Flash -> Inner Ring -> Shards -> Outward Ice Blocks -> Outer Ring -> Frost Mist & Snowflakes!)
        MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_LAYERED_EXPLOSION, ground.x, ground.y + 0.2, ground.z, 12.0F, 40), sl, ground, 160.0);
        HieSkillManager.launchFlyingTerrainBlocks(sl, ground, 6.5, 16, 0.72, 1.32);
        MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, ground.x, ground.y, ground.z, 2.1F, 16), sl, ground, 112.0);

        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.0F, 0.48F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.9F, 0.58F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.2F, 0.56F);

        for (int i = 0; i < 8; i++) {
            double a = (Math.PI * 2.0 * i) / 8.0 + sl.random.nextDouble() * 0.25;
            double dx = Math.cos(a), dz = Math.sin(a);
            float outYaw = (float) Math.toDegrees(Math.atan2(dx, dz));
            HieSpireEntity.spawn(sl, ground.add(dx * 4.8, -0.25, dz * 4.8),
                    5.5F + sl.random.nextFloat() * 3.2F, 1.15F, outYaw, 28.0F + sl.random.nextFloat() * 12.0F, 64);
        }

        AABB aoe = new AABB(pos, pos).inflate(11.5);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                en -> en.isAlive() && (owner == null || HieSkillManager.isEnemyTarget(owner, en)))) {
            if (owner != null) HieSkillManager.hitWithShatterCheck(sl, owner, e, 20.0F, true);
            else e.hurt(sl.damageSources().freeze(), 20.0F);
            e.setTicksFrozen(220);
        }
    }

    /**
     * [V] GLACIAL METEOR — 6-Layer Supernova Ice Explosion!
     */
    private void explodeGlacialMeteor(ServerLevel sl, ServerPlayer owner, Vec3 pos, float meteorScale) {
        BlockPos g = HieSkillManager.findGround(sl, BlockPos.containing(pos.x, pos.y + 3.0, pos.z));
        Vec3 ground = new Vec3(pos.x, g.getY() + 1.0, pos.z);
        double rad = 9.5 + meteorScale * 1.4;
        GlacialTerrainFreezer.freezeArea(sl, ground, rad, false);

        MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_LAYERED_EXPLOSION, ground.x, ground.y + 0.2, ground.z, (float) rad, 44), sl, ground, 176.0);
        HieSkillManager.launchFlyingTerrainBlocks(sl, ground, rad * 0.65, 22, 0.85, 1.55);
        MaguNetwork.sendNear(new HieEffectS2C(HieEffectS2C.FX_CAMERA_SHAKE, ground.x, ground.y, ground.z, 2.5F, 18), sl, ground, 128.0);

        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 3.2F, 0.44F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 3.0F, 0.46F);
        sl.playSound(null, pos.x, pos.y, pos.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 2.2F, 0.54F);

        for (int i = 0; i < 10; i++) {
            double a = (Math.PI * 2.0 * i) / 10.0 + sl.random.nextDouble() * 0.22;
            double dx = Math.cos(a), dz = Math.sin(a);
            float outYaw = (float) Math.toDegrees(Math.atan2(dx, dz));
            HieSpireEntity.spawn(sl, ground.add(dx * (4.2 + (i % 2) * 3.0), -0.3, dz * (4.2 + (i % 2) * 3.0)),
                    6.5F + sl.random.nextFloat() * 4.0F, 1.35F, outYaw, 26.0F + sl.random.nextFloat() * 14.0F, 76);
            HieIceDebrisEntity.spawn(sl, pos, new Vec3(dx * 0.72, 0.72 + sl.random.nextDouble() * 0.45, dz * 0.72), 0.75F, 44);
        }

        AABB aoe = new AABB(pos, pos).inflate(rad + 1.5);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, aoe,
                en -> en.isAlive() && (owner == null || HieSkillManager.isEnemyTarget(owner, en)))) {
            if (owner != null) HieSkillManager.hitWithShatterCheck(sl, owner, e, damage, true);
            else e.hurt(sl.damageSources().freeze(), damage);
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
